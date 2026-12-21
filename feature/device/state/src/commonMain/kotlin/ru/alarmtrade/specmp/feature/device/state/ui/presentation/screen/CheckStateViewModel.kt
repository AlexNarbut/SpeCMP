package ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen

import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.SpecialistSettingsStore
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlocker
import ru.alarmtrade.specmp.core.common.getValueIfSuccess
import ru.alarmtrade.specmp.core.common.onError
import ru.alarmtrade.specmp.core.speech.HandsFreeSettings
import ru.alarmtrade.specmp.core.speech.Speaker
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ServicePin
import ru.alarmtrade.specmp.feature.device.interaction.domain.repository.DisarmRepository
import ru.alarmtrade.specmp.feature.device.interaction.domain.repository.ProgramModeRepository
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ProgramModeEntry
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ProgramModeEntryResult
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ServicePinCooldown
import ru.alarmtrade.specmp.feature.device.presentation.core.pin.ServicePinDialogState
import ru.alarmtrade.specmp.feature.device.presentation.core.programmode.ProgramModeBlockState
import ru.alarmtrade.specmp.feature.device.presentation.core.programmode.disarmFrom
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel
import ru.alarmtrade.specmp.feature.device.state.domain.model.CommandReply
import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState
import ru.alarmtrade.specmp.feature.device.state.domain.model.Zone
import ru.alarmtrade.specmp.feature.device.state.domain.repository.DeviceStateRepository

/** Опрос — в `repeatOnSubscription`: экран в фоне блок не опрашивает; потеря связи отменяет опрос. */
@OptIn(ExperimentalCoroutinesApi::class)
class CheckStateViewModel(
    deviceSession: DeviceSession,
    private val repository: DeviceStateRepository,
    private val programMode: ProgramModeEntry,
    private val programModeRepository: ProgramModeRepository,
    private val pinCooldown: ServicePinCooldown,
    private val disarm: DisarmRepository,
    private val dispatchers: AppDispatchers,
    private val speaker: Speaker,
    private val handsFree: HandsFreeSettings,
    private val specialistSettings: SpecialistSettingsStore,
    private val fastMount: Boolean,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) : BaseDeviceViewModel<CheckStateState, CheckStateEffect>(
    deviceSession,
    CheckStateState(
        fastMount = fastMount,
        commands = commandsFor(null, fastMount),
        holdDuration = specialistSettings.holdDuration(),
        customButtons = parseButtons(specialistSettings.commandButtons()),
    ),
) {

    override suspend fun IntentScope.onStart() {
        onEachDeviceReady(::onDeviceReady)
        onDeviceLost(::onConnectionLost)
        intent { repeatOnSubscription { poll() } }
        if (!fastMount) intent { repeatOnSubscription { collectSimBalances() } }
        select { lastSnapshot }
            .flatMapLatest { mark -> if (mark == null) flowOf(null) else staleSecondsSince(mark) }
            .distinctUntilChanged()
            .collectIntoState { stale ->
                val seconds = stale.takeIf { vehicle != null && currentDevice != null }
                val fresh = seconds == null
                copy(staleSeconds = seconds, dialog = dialog.takeUnless { fresh && it is CheckStateDialog.Stale })
            }
        pinCooldown.lockedFor(select { deviceId.takeIf { dialog is CheckStateDialog.Pin } })
            .collectIntoState { lock -> withPinLock(lock) }
    }

    override fun onCleared() {
        if (!fastMount) speaker.stop()
        super.onCleared()
    }

    private suspend fun poll() = subIntent {
        connectedDevice.flatMapLatest { device ->
            if (device == null) return@flatMapLatest emptyFlow()
            val vehicles = repository.states().flowOn(dispatchers.io)
                .onStart { reduce { copy(lastSnapshot = timeSource.markNow()) } }
                .mapNotNull { it.getValueIfSuccess() }
            // В быстром монтаже чек-лист озвучивает сам мастер.
            if (fastMount) vehicles else vehicles.withVoice(speaker, handsFree.enabled)
        }.collect { onVehicle(it) }
    }

    // Ответ оператора приходит не на команду, а позже отдельным пакетом; новый заменяет показанный.
    private suspend fun collectSimBalances() = subIntent {
        connectedDevice
            .flatMapLatest { device ->
                if (device ==
                    null
                ) {
                    emptyFlow()
                } else {
                    repository.simBalances().flowOn(dispatchers.io)
                }
            }
            .collect { response ->
                if (response is Response.Success) reduce { copy(simBalance = response.value) }
            }
    }

    private fun staleSecondsSince(mark: TimeMark): Flow<Int?> = flow {
        while (currentCoroutineContext().isActive) {
            val elapsed = mark.elapsedNow()
            emit(elapsed.inWholeSeconds.toInt().takeIf { elapsed >= STALE_AFTER })
            delay(TICK)
        }
    }

    private suspend fun onDeviceReady(device: AlarmDevice) = subIntent {
        reduce { copy(deviceName = device.systemName, deviceId = device.systemId) }
    }

    // Работа с блоком уже отменена (launchOnDevice); кнопки в отправке — «Нет связи», PIN закрыт.
    private suspend fun onConnectionLost() = subIntent {
        if (!fastMount && currentState.vehicle != null) speaker.stop()
        reduce {
            val lost = pending?.let { it to CommandStatus.Finished(CommandOutcome.NO_LINK, resultSeq + 1) }
            copy(
                pending = null,
                statuses = if (lost != null) statuses + lost else statuses,
                resultSeq = lost?.second?.seq ?: resultSeq,
                staleSeconds = null,
                dialog = dialog.takeUnless {
                    it is CheckStateDialog.Pin || it is CheckStateDialog.Blocked || it is CheckStateDialog.IdleSpeed ||
                        it is CheckStateDialog.ProgramMode || it is CheckStateDialog.ServiceMode ||
                        it is CheckStateDialog.Stale
                },
            )
        }
    }

    private suspend fun onVehicle(vehicle: VehicleState) = subIntent {
        val programWasOn = currentState.vehicle?.programMode == true
        reduce {
            val previous = this.vehicle
            copy(
                vehicle = vehicle,
                lastSnapshot = timeSource.markNow(),
                tick = tick + 1,
                changedZones = if (previous == null) emptySet() else changedZones(previous, vehicle),
                guardChanged = previous != null && previous.security != vehicle.security,
                commands = commandsFor(vehicle, fastMount),
                dialog = dialog.takeUnless {
                    (it is CheckStateDialog.ProgramMode && !vehicle.programMode) ||
                        (it is CheckStateDialog.ServiceMode && !vehicle.serviceMode)
                },
            )
        }
        if (fastMount && vehicle.programMode) exitProgramModeOnce()
        if (!fastMount && programWasOn && !vehicle.programMode) postSideEffect(CheckStateEffect.ProgramModeOff)
    }

    // Быстрый монтаж: блок в режиме программирования не охраняет — выводим его оттуда один раз.
    private suspend fun exitProgramModeOnce() = subIntent {
        if (currentState.programExiting) return@subIntent
        reduce { copy(programExiting = true) }
        launchOnDevice {
            withContext(dispatchers.io) {
                programModeRepository.exit().onError { logger.w(it) { "Program mode exit failed" } }
            }
        }
    }

    fun onCommand(command: StateCommand) {
        intent {
            val state = currentState
            if (state.pending != null || state.loading) return@intent
            val blocker = state.blocker(command)
            when {
                state.programLocked && command != StateCommand.PROGRAM_MODE_OFF ->
                    reduce { copy(dialog = CheckStateDialog.ProgramMode()) }

                blocker != null -> postSideEffect(CheckStateEffect.CommandBlocked(blocker))

                command == StateCommand.SAVE_IDLE_SPEED ->
                    reduce { copy(dialog = CheckStateDialog.IdleSpeed()) }

                state.commands.any { it.command == command && it.danger } ->
                    reduce { copy(dialog = CheckStateDialog.Confirm(command)) }

                else -> send(command)
            }
        }
    }

    fun onConfirm() {
        intent {
            val dialog = currentState.dialog as? CheckStateDialog.Confirm ?: return@intent
            reduce { copy(dialog = null) }
            send(dialog.command)
        }
    }

    fun onHeroTap() {
        intent {
            val state = currentState
            val vehicle = state.vehicle ?: return@intent
            val dialog = when {
                state.staleSeconds != null -> CheckStateDialog.Stale
                state.programLocked && !state.alarm -> CheckStateDialog.ProgramMode()
                !fastMount && vehicle.serviceMode -> CheckStateDialog.ServiceMode()
                else -> return@intent
            }
            reduce { copy(dialog = dialog) }
        }
    }

    /** Шит закрывается сразу: дальше блок перезагружается, связь рвётся и возвращается — это видно на карточке. */
    fun onProgramExit() {
        intent {
            if (currentState.dialog !is CheckStateDialog.ProgramMode || currentState.pending != null) return@intent
            reduce { copy(dialog = null) }
            val command = StateCommand.PROGRAM_MODE_OFF
            execute(command, fromProgramSheet = true) { programModeRepository.exit().toReply() }
        }
    }

    /** Шит остаётся открытым до снимка без ТО; не вышло — кнопка возвращается, итог — как у пульта. */
    fun onServiceOff() {
        intent {
            val dialog = currentState.dialog as? CheckStateDialog.ServiceMode ?: return@intent
            if (dialog.busy || currentState.pending != null) return@intent
            reduce { copy(dialog = CheckStateDialog.ServiceMode(busy = true)) }
            val command = StateCommand.SERVICE_MODE_OFF
            execute(command) { repository.send(command) }
        }
    }

    fun onIdleSpeedSave() {
        intent {
            if (currentState.dialog !is CheckStateDialog.IdleSpeed || currentState.pending != null) return@intent
            // Причину уже показывает сам лист.
            if (currentState.blocker(StateCommand.SAVE_IDLE_SPEED) == null) saveIdleSpeed()
        }
    }

    fun onSimSelected(index: Int) {
        intent {
            if (currentState.dialog !is CheckStateDialog.SelectSim || currentState.pending != null) return@intent
            reduce { copy(dialog = null) }
            execute(StateCommand.SELECT_SIM) { repository.setActiveSim(index) }
        }
    }

    fun onSimBalanceDismiss() {
        intent { reduce { copy(simBalance = null) } }
    }

    /** «Повторить» в снэкбаре — без повторного подтверждения: его уже дали. */
    fun onRetry(command: StateCommand) {
        if (currentState.pending != null) return
        if (currentState.programLocked && command != StateCommand.PROGRAM_MODE_OFF) {
            intent { reduce { copy(dialog = CheckStateDialog.ProgramMode()) } }
        } else if (command == StateCommand.SAVE_IDLE_SPEED) {
            intent {
                val blocker = currentState.blocker(command)
                if (blocker == null) saveIdleSpeed() else postSideEffect(CheckStateEffect.CommandBlocked(blocker))
            }
        } else {
            send(command)
        }
    }

    fun onPinSubmit(pin: String) {
        val dialog = currentState.dialog as? CheckStateDialog.Pin ?: return
        // PIN уже отправляется — повторный тап не запускает второй вход в режим программирования.
        if (dialog.pin.sending || currentState.pending != null) return
        val servicePin = ServicePin.parseOrNull(pin) ?: return
        enterProgramMode(servicePin)
    }

    fun onDialogDismiss() {
        intent {
            reduce {
                val busy = when (val current = dialog) {
                    is CheckStateDialog.Pin -> current.pin.sending
                    is CheckStateDialog.Blocked -> current.block.disarming
                    is CheckStateDialog.ServiceMode -> current.busy
                    else -> false
                }
                if (busy) this else copy(dialog = null)
            }
        }
    }

    /** Снято с охраны — вход повторяется сам: остались другие причины — диалог вернётся уже с ними. */
    fun onBlockDisarm() {
        launchOnDevice {
            val block = (currentState.dialog as? CheckStateDialog.Blocked)?.block
            val disarmed = disarm.disarmFrom(block, dispatchers) { next ->
                reduce { copy(dialog = next?.let(CheckStateDialog::Blocked)) }
            }
            if (disarmed) enterProgramMode(pin = null)
        }
    }

    fun onBack() {
        intent {
            val vehicle = currentState.vehicle
            val dialog = when {
                fastMount -> CheckStateDialog.FastBack

                vehicle != null && (vehicle.serviceMode || vehicle.programMode) ->
                    CheckStateDialog.Exit(service = vehicle.serviceMode, program = vehicle.programMode)

                else -> null
            }
            if (dialog == null) {
                postSideEffect(CheckStateEffect.Close)
            } else {
                reduce { copy(dialog = dialog) }
            }
        }
    }

    /** Уходим, даже если блок не ответил. */
    fun onExitTurnOff() {
        intent {
            val dialog = currentState.dialog as? CheckStateDialog.Exit ?: return@intent
            reduce { copy(dialog = null) }
            val job = launchOnDevice {
                // Уходим и когда связь оборвалась посреди команд (работу с блоком отменяет обрыв).
                try {
                    withContext(dispatchers.io) {
                        if (dialog.service) {
                            withTimeoutOrNull(COMMAND_TIMEOUT) {
                                repository.send(StateCommand.SERVICE_MODE_OFF)
                                    .onError { logger.w(it) { "Service mode was not turned off on exit" } }
                            }
                        }
                        if (dialog.program) {
                            withTimeoutOrNull(COMMAND_TIMEOUT) {
                                programModeRepository.exit()
                                    .onError { logger.w(it) { "Program mode was not turned off on exit" } }
                            }
                        }
                    }
                } finally {
                    postSideEffect(CheckStateEffect.Close)
                }
            }
            if (job == null) postSideEffect(CheckStateEffect.Close)
        }
    }

    fun onSetupOpen() {
        intent { reduce { copy(setup = ButtonSetup()) } }
    }

    fun onSetupClose() {
        intent { reduce { copy(setup = null) } }
    }

    /** Два нажатия подряд меняют кнопки местами; обе не с пульта — выбор переходит на вторую. */
    fun onSetupPick(button: PultButton) {
        intent {
            val selected = (currentState.setup ?: return@intent).selected
            val buttons = currentState.buttons
            when {
                selected == button -> reduce { copy(setup = ButtonSetup()) }

                selected == null || (selected !in buttons && button !in buttons) ->
                    reduce { copy(setup = ButtonSetup(selected = button)) }

                else -> saveButtons(
                    buttons.swapped(selected, button),
                    placed = if (selected in buttons) button else selected,
                )
            }
        }
    }

    fun onSetupReset() {
        intent { saveButtons(null, placed = null) }
    }

    private suspend fun saveButtons(buttons: List<PultButton>?, placed: PultButton?) = subIntent {
        val response = withContext(dispatchers.io) {
            specialistSettings.saveCommandButtons(buttons?.map { it.name })
        }
        if (response is Response.Error) {
            logger.w(response.exception) { "Command buttons are not saved" }
        } else {
            reduce { copy(customButtons = buttons, setup = setup?.let { ButtonSetup(placed = placed) }) }
        }
    }

    fun onNext(notDone: Int, total: Int) {
        intent {
            if (notDone > 0) {
                reduce { copy(dialog = CheckStateDialog.FastFinish(notDone, total)) }
            } else {
                postSideEffect(CheckStateEffect.Next)
            }
        }
    }

    fun onFinishConfirm() {
        intent {
            reduce { copy(dialog = null) }
            postSideEffect(CheckStateEffect.Next)
        }
    }

    private fun send(command: StateCommand) {
        when (command) {
            StateCommand.PROGRAM_MODE_ON -> enterProgramMode(pin = null)
            StateCommand.PROGRAM_MODE_OFF -> execute(command) { programModeRepository.exit().toReply() }
            StateCommand.SELECT_SIM -> openSimSheet()
            else -> execute(command) { repository.send(command) }
        }
    }

    // Блок запоминает свои текущие обороты, числа в команде нет: записанным считаем последний показанный снимок.
    private suspend fun saveIdleSpeed() = subIntent {
        val rpm = currentState.vehicle?.engine?.rpm
        val command = StateCommand.SAVE_IDLE_SPEED
        reduce {
            copy(dialog = (dialog as? CheckStateDialog.IdleSpeed)?.copy(saving = true, result = null) ?: dialog)
        }
        execute(command, idleSpeed = rpm) { repository.send(command) }
    }

    private fun openSimSheet() {
        intent {
            val link = currentState.vehicle?.link ?: return@intent
            reduce { copy(dialog = CheckStateDialog.SelectSim(count = link.simCount, active = link.activeSim)) }
        }
    }

    // Команда с итогом на кнопке и в снэкбаре. Обрыв связи во время отправки — onConnectionLost.
    // fromProgramSheet: итог выхода из шита не уходит в снэкбар — ошибка возвращает шит, успех — тост по снимку.
    private fun execute(
        command: StateCommand,
        idleSpeed: Int? = null,
        fromProgramSheet: Boolean = false,
        block: suspend () -> Response<CommandReply>,
    ) {
        val job = launchOnDevice {
            reduce { copy(pending = command, statuses = statuses + (command to CommandStatus.Sending)) }
            val reply = withTimeoutOrNull(COMMAND_TIMEOUT) { withContext(dispatchers.io) { block() } }
            finish(command, reply.toOutcome(), idleSpeed, fromProgramSheet)
        }
        if (job == null) finish(command, CommandOutcome.NO_LINK, fromProgramSheet = fromProgramSheet)
    }

    private fun enterProgramMode(pin: ServicePin?) {
        val systemId = currentState.deviceId ?: return
        val command = StateCommand.PROGRAM_MODE_ON
        val job = launchOnDevice {
            val dialog = currentState.dialog as? CheckStateDialog.Pin
            reduce {
                copy(
                    pending = command,
                    statuses = statuses + (command to CommandStatus.Sending),
                    dialog = dialog?.let { pinDialog -> pinDialog.copy(pin = pinDialog.pin.copy(sending = true)) },
                )
            }
            when (val result = withContext(dispatchers.io) { programMode.enter(systemId, pin) }) {
                ProgramModeEntryResult.Entered -> finish(command, CommandOutcome.DONE)

                ProgramModeEntryResult.PinLocked -> showPin(dialog, wrong = false)

                // Неверный — только введённый PIN; молчаливая попытка SDK (сохранённый или 1111/2222) — запрос PIN.
                ProgramModeEntryResult.WrongPin -> showPin(dialog, wrong = pin != null)

                is ProgramModeEntryResult.Blocked -> showBlocked(result.blockers)

                ProgramModeEntryResult.Failed -> finish(command, CommandOutcome.NO_REPLY)
            }
        }
        if (job == null) finish(command, CommandOutcome.NO_LINK)
    }

    private suspend fun showPin(previous: CheckStateDialog.Pin?, wrong: Boolean) = subIntent {
        val count = (previous?.pin?.wrongCount ?: 0) + if (wrong) 1 else 0
        reduce {
            // Отсчёт блокировки приходит отдельным потоком по блоку — новый диалог не должен его потерять.
            val lockedFor = (dialog as? CheckStateDialog.Pin)?.pin?.lockedFor
            copy(
                pending = null,
                statuses = statuses - StateCommand.PROGRAM_MODE_ON,
                dialog = CheckStateDialog.Pin(
                    ServicePinDialogState(wrong = wrong, wrongCount = count, lockedFor = lockedFor),
                ),
            )
        }
    }

    private suspend fun showBlocked(blockers: Set<ProgramModeBlocker>) = subIntent {
        reduce {
            copy(
                pending = null,
                statuses = statuses - StateCommand.PROGRAM_MODE_ON,
                dialog = CheckStateDialog.Blocked(ProgramModeBlockState(blockers)),
            )
        }
    }

    private fun finish(
        command: StateCommand,
        outcome: CommandOutcome,
        idleSpeed: Int? = null,
        fromProgramSheet: Boolean = false,
    ) {
        intent {
            val idleSheet = currentState.dialog is CheckStateDialog.IdleSpeed && command == StateCommand.SAVE_IDLE_SPEED
            val status = CommandStatus.Finished(outcome, currentState.resultSeq + 1)
            reduce {
                copy(
                    pending = null,
                    statuses = statuses + (command to status),
                    resultSeq = status.seq,
                    dialog = dialogAfter(command, outcome, fromProgramSheet),
                    savedIdleSpeed = idleSpeed.takeIf { outcome == CommandOutcome.DONE } ?: savedIdleSpeed,
                )
            }
            if (!idleSheet && !fromProgramSheet) postSideEffect(CheckStateEffect.CommandFinished(command, outcome))
            // Итог на кнопке — несколько секунд, потом кнопка возвращается в покой (если итог не сменился новым).
            delay(RESULT_VISIBLE)
            reduce { if (statuses[command] == status) copy(statuses = statuses - command) else this }
        }
    }

    private fun Response<CommandReply>?.toOutcome(): CommandOutcome = when (this) {
        null -> CommandOutcome.NO_REPLY
        is Response.Success -> if (value == CommandReply.DONE) CommandOutcome.DONE else CommandOutcome.REJECTED
        is Response.Error -> if (currentDevice == null) CommandOutcome.NO_LINK else CommandOutcome.NO_REPLY
    }

    private fun Response<Unit>.toReply(): Response<CommandReply> = when (this) {
        is Response.Success -> Response.Success(CommandReply.DONE)
        is Response.Error -> this
    }

    private companion object {
        val STALE_AFTER = 10.seconds
        val TICK = 1.seconds
        val COMMAND_TIMEOUT = 15.seconds
        val RESULT_VISIBLE = 3.seconds
    }
}

private fun CheckStateState.dialogAfter(
    command: StateCommand,
    outcome: CommandOutcome,
    fromProgramSheet: Boolean,
): CheckStateDialog? {
    val current = dialog
    val failed = outcome != CommandOutcome.DONE
    return when {
        current is CheckStateDialog.IdleSpeed && command == StateCommand.SAVE_IDLE_SPEED ->
            current.copy(saving = false, result = outcome)

        fromProgramSheet && failed && outcome != CommandOutcome.NO_LINK -> CheckStateDialog.ProgramMode(error = true)

        current is CheckStateDialog.ServiceMode && command == StateCommand.SERVICE_MODE_OFF && failed ->
            CheckStateDialog.ServiceMode()

        current is CheckStateDialog.Pin -> null

        else -> current
    }
}

private fun changedZones(previous: VehicleState, current: VehicleState): Set<Zone> =
    Zone.entries.filterTo(mutableSetOf()) { previous.zone(it) != current.zone(it) }
