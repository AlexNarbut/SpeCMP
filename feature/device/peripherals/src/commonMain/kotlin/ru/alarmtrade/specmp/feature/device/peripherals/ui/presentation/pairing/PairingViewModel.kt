package ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.pairing

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlocker
import ru.alarmtrade.specmp.core.common.device.programModeBlockers
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ServicePin
import ru.alarmtrade.specmp.feature.device.interaction.domain.repository.DisarmRepository
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ProgramModeEntry
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ProgramModeEntryResult
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ServicePinCooldown
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.DynamicPeripheral
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralFailure
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralType
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.toPeripheralFailure
import ru.alarmtrade.specmp.feature.device.peripherals.domain.repository.DynamicPeripheralsRepository
import ru.alarmtrade.specmp.feature.device.presentation.core.pin.ServicePinDialogState
import ru.alarmtrade.specmp.feature.device.presentation.core.programmode.ProgramModeBlockState
import ru.alarmtrade.specmp.feature.device.presentation.core.programmode.disarmFrom
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel

/**
 * Таблица опрашивается, пока экран подписан (`repeatOnSubscription`). Блок входит в режим программирования до
 * чтения — через [ProgramModeEntry], чтобы неверный PIN давал диалог и кулдаун. Итог приживления и удаления виден
 * только по опросу: SDK подтверждает лишь приём команды.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PairingViewModel(
    deviceSession: DeviceSession,
    private val repository: DynamicPeripheralsRepository,
    private val programMode: ProgramModeEntry,
    private val pinCooldown: ServicePinCooldown,
    private val disarm: DisarmRepository,
    private val dispatchers: AppDispatchers,
) : BaseDeviceViewModel<PairingState, PairingEffect>(deviceSession, PairingState()) {

    override suspend fun IntentScope.onStart() {
        onEachDeviceReady(::onDeviceReady)
        onDeviceLost { reduce { copy(pin = null, block = null, deleting = emptySet()) } }
        intent { repeatOnSubscription { poll() } }
        pinCooldown.lockedFor(select { systemId.takeIf { pin != null } })
            .collectIntoState { lock -> copy(pin = pin?.copy(lockedFor = lock)) }
    }

    private suspend fun onDeviceReady(device: AlarmDevice) = subIntent {
        reduce {
            copy(
                deviceName = device.systemName,
                systemId = device.systemId,
                bluetooth = deviceSession.transport.value != ConnectionTransport.USB,
            )
        }
    }

    private suspend fun poll() = subIntent {
        // SDK — на IO (slotsFlow); combine и пересборка групп таблицы — на Default; на Main — только ошибки.
        combine(connectedDevice, select { pollGeneration }) { device, _ -> device }
            .flatMapLatest { device -> if (device == null) emptyFlow() else slotsFlow(device.systemId) }
            .onEach { response -> if (response is Response.Success) onTable(response.value) }
            .flowOn(dispatchers.default)
            .collect { response ->
                if (response is Response.Error) onReadError(response.exception)
            }
    }

    private fun slotsFlow(systemId: Long): Flow<Response<List<DynamicPeripheral>>> = flow {
        subIntent {
            reduce { if (slots.isEmpty()) copy(phase = PairingPhase.ENTERING) else this }
            when (val result = programMode.enter(systemId, pin = null)) {
                ProgramModeEntryResult.Entered -> {
                    reduce { if (slots.isEmpty()) copy(phase = PairingPhase.READING) else this }
                    emitAll(repository.slots())
                }

                ProgramModeEntryResult.PinLocked -> showPin(wrong = false)

                ProgramModeEntryResult.WrongPin -> showPin(wrong = false)

                is ProgramModeEntryResult.Blocked -> showReadBlocked(result.blockers)

                ProgramModeEntryResult.Failed -> reduce { copy(phase = PairingPhase.REFUSED) }
            }
        }
    }.flowOn(dispatchers.io)

    private suspend fun onTable(slots: List<DynamicPeripheral>) = subIntent {
        val removed = currentState.deleting.filter { id -> slots.firstOrNull { it.slot == id }?.paired == false }
        reduce {
            val session = pairing?.takeIf { current ->
                current.outcome == PairingOutcome.WAITING &&
                    slots.firstOrNull { it.slot == current.slot }?.paired == true
            }
            copy(
                phase = PairingPhase.READY,
                slots = slots,
                groups = groupSlots(slots),
                occupied = slots.count { it.paired },
                deleting = deleting - removed.toSet(),
                pairing = session?.copy(outcome = PairingOutcome.SUCCESS) ?: pairing,
                flash = session?.let { SlotFlash(it.slot, (flash?.seq ?: 0) + 1) } ?: flash,
            )
        }
        if (removed.isNotEmpty()) postSideEffect(PairingEffect.Snackbar(PairingMessage.DELETED))
    }

    // Таблица уже есть — переподписываемся молча (поток SDK кончается на первой ошибке); нет — экран ошибки.
    private suspend fun onReadError(error: Throwable) = subIntent {
        val failure = error.toPeripheralFailure()
        val blockers = error.programModeBlockers
        when {
            blockers != null -> showReadBlocked(blockers)

            failure == PeripheralFailure.WRONG_PIN -> showPin(wrong = false)

            currentState.slots.isNotEmpty() -> {
                delay(RETRY_PAUSE)
                reduce { copy(pollGeneration = pollGeneration + 1) }
            }

            failure == PeripheralFailure.PROGRAM_MODE_REFUSED -> reduce { copy(phase = PairingPhase.REFUSED) }

            else -> reduce { copy(phase = PairingPhase.READ_FAILED) }
        }
    }

    // Опрос остановлен: под диалогом — экран отказа с «Повторить», таблица вернётся после входа в режим.
    private suspend fun showReadBlocked(blockers: Set<ProgramModeBlocker>) = subIntent {
        reduce { copy(phase = PairingPhase.REFUSED, pin = null) }
        showBlocked(blockers, BlockedPairingAction.Read)
    }

    private suspend fun showBlocked(blockers: Set<ProgramModeBlocker>, action: BlockedPairingAction) = subIntent {
        reduce { copy(block = PairingBlock(ProgramModeBlockState(blockers), action)) }
    }

    /** Снято с охраны — прерванное действие повторяется само: остались другие причины — диалог вернётся с ними. */
    fun onBlockDisarm() {
        launchOnDevice {
            val blocked = currentState.block ?: return@launchOnDevice
            val disarmed = disarm.disarmFrom(blocked.dialog, dispatchers) { next ->
                reduce { copy(block = next?.let { blocked.copy(dialog = it) }) }
            }
            if (disarmed) retry(blocked.action)
        }
    }

    fun onBlockDismiss() {
        intent { reduce { if (block?.dialog?.disarming == true) this else copy(block = null) } }
    }

    private fun retry(action: BlockedPairingAction) {
        when (action) {
            BlockedPairingAction.Read -> onRetry()
            is BlockedPairingAction.Pair -> currentState.slot(action.slot)?.let { pair(it, action.address) }
            is BlockedPairingAction.Delete -> delete(action.slot)
            is BlockedPairingAction.Update -> update(action.slot)
        }
    }

    fun onRetry() {
        intent { reduce { copy(phase = PairingPhase.ENTERING, pollGeneration = pollGeneration + 1) } }
    }

    fun onSlotClick(slot: Int) {
        intent {
            if (currentState.waiting) return@intent
            reduce { copy(selected = slot, sheet = SlotSheet.ACTIONS, address = "", addressError = false) }
        }
    }

    fun onSheetDismiss() {
        intent { reduce { copy(sheet = null) } }
    }

    fun onInstruction(slot: Int) {
        intent { reduce { copy(selected = slot, sheet = SlotSheet.INSTRUCTION) } }
    }

    fun onInstructionToggle() {
        intent { reduce { copy(instructionOpen = !instructionOpen) } }
    }

    /** Датчикам шин нужен адрес — сначала форма адреса. */
    fun onPair(slot: Int) {
        intent {
            val target = currentState.slot(slot) ?: return@intent
            if (currentState.waiting) return@intent
            if (target.type == PeripheralType.TPMS) {
                reduce { copy(selected = slot, sheet = SlotSheet.ADDRESS, address = "", addressError = false) }
            } else {
                pair(target, address = null)
            }
        }
    }

    fun onAddressChange(value: String) {
        intent {
            val clean = value.uppercase().filter { it.isDigit() || it in 'A'..'Z' }.take(ADDRESS_LENGTH)
            reduce { copy(address = clean, addressError = false) }
        }
    }

    fun onAddressSubmit() {
        intent {
            val state = currentState
            val target = state.slot(state.selected) ?: return@intent
            if (!AddressPattern.matches(state.address)) {
                reduce { copy(addressError = true) }
                return@intent
            }
            pair(target, state.address)
        }
    }

    private fun pair(target: DynamicPeripheral, address: String?) {
        launchOnDevice(PAIR_KEY) {
            reduce { copy(sheet = null, selected = target.slot, instructionOpen = false) }
            when (val result = withContext(dispatchers.io) { repository.pair(target.slot, address) }) {
                is Response.Success -> startCountdown(target.slot)
                is Response.Error -> onCommandError(result.exception, BlockedPairingAction.Pair(target.slot, address))
            }
        }
    }

    private suspend fun startCountdown(slot: Int) = subIntent {
        reduce { copy(pairing = PairingSession(slot, PAIRING_SECONDS, PairingOutcome.WAITING)) }
        for (left in PAIRING_SECONDS - 1 downTo 0) {
            delay(TICK)
            if (currentState.pairing?.outcome != PairingOutcome.WAITING) return@subIntent
            reduce {
                val session = pairing ?: return@reduce this
                copy(
                    pairing = session.copy(
                        secondsLeft = left,
                        outcome = if (left == 0) PairingOutcome.FAILED else session.outcome,
                    ),
                )
            }
        }
    }

    /** Отмена только скрывает плашку: блок сам выйдет из режима приживления по таймауту. */
    fun onPairingCancel() {
        intent {
            if (!currentState.waiting) return@intent
            cancelLaunched(PAIR_KEY)
            reduce { copy(pairing = null) }
        }
    }

    fun onPairingClose() {
        intent { reduce { copy(pairing = null) } }
    }

    fun onPairingRetry() {
        intent {
            val slot = currentState.slot(currentState.pairing?.slot) ?: return@intent
            reduce { copy(pairing = null) }
            onPair(slot.slot)
        }
    }

    fun onDelete(slot: Int) {
        intent { reduce { copy(dialog = PairingDialog.Delete(slot), sheet = null) } }
    }

    fun onDeleteConfirm() {
        intent {
            val dialog = currentState.dialog as? PairingDialog.Delete ?: return@intent
            reduce { copy(dialog = null) }
            delete(dialog.slot)
        }
    }

    private fun delete(slot: Int) {
        launchOnDevice {
            reduce { copy(deleting = deleting + slot) }
            val result = withContext(dispatchers.io) { repository.delete(slot) }
            if (result is Response.Error) {
                reduce { copy(deleting = deleting - slot) }
                onCommandError(result.exception, BlockedPairingAction.Delete(slot))
            }
        }
    }

    fun onUpdate(slot: Int) {
        intent {
            reduce { copy(sheet = null) }
            update(slot)
        }
    }

    private fun update(slot: Int) {
        launchOnDevice {
            when (val result = withContext(dispatchers.io) { repository.update(slot) }) {
                is Response.Success -> postSideEffect(PairingEffect.Snackbar(PairingMessage.UPDATE_SENT))
                is Response.Error -> onCommandError(result.exception, BlockedPairingAction.Update(slot))
            }
        }
    }

    fun onDialogDismiss() {
        intent { reduce { copy(dialog = null) } }
    }

    fun onPinSubmit(pin: String) {
        val dialog = currentState.pin ?: return
        if (dialog.sending) return
        val systemId = currentState.systemId ?: return
        val servicePin = ServicePin.parseOrNull(pin) ?: return
        launchOnDevice {
            reduce { copy(pin = this.pin?.copy(sending = true)) }
            when (val result = withContext(dispatchers.io) { programMode.enter(systemId, servicePin) }) {
                ProgramModeEntryResult.Entered ->
                    reduce { copy(pin = null, phase = PairingPhase.READING, pollGeneration = pollGeneration + 1) }

                ProgramModeEntryResult.PinLocked -> showPin(wrong = false)

                ProgramModeEntryResult.WrongPin -> showPin(wrong = true)

                is ProgramModeEntryResult.Blocked -> showReadBlocked(result.blockers)

                ProgramModeEntryResult.Failed -> reduce { copy(pin = null, phase = PairingPhase.REFUSED) }
            }
        }
    }

    fun onPinDismiss() {
        intent { reduce { if (pin?.sending == true) this else copy(pin = null) } }
    }

    private suspend fun onCommandError(error: Throwable, action: BlockedPairingAction) = subIntent {
        val blockers = error.programModeBlockers
        if (blockers != null) {
            showBlocked(blockers, action)
            return@subIntent
        }
        when (error.toPeripheralFailure()) {
            PeripheralFailure.UNSUPPORTED -> reduce { copy(dialog = PairingDialog.Unsupported) }

            PeripheralFailure.WRONG_PIN -> showPin(wrong = false)

            PeripheralFailure.PROGRAM_MODE_REFUSED -> reduce { copy(phase = PairingPhase.REFUSED) }

            PeripheralFailure.NOT_CONFIRMED,
            PeripheralFailure.UNKNOWN,
            PeripheralFailure.INFO_NO_ANSWER,
            PeripheralFailure.INFO_NOT_FOUND,
            -> postSideEffect(PairingEffect.Snackbar(PairingMessage.COMMAND_FAILED))
        }
    }

    private suspend fun showPin(wrong: Boolean) = subIntent {
        reduce {
            val previous = pin
            copy(
                pin = ServicePinDialogState(
                    wrong = wrong,
                    wrongCount = (previous?.wrongCount ?: 0) + if (wrong) 1 else 0,
                    lockedFor = previous?.lockedFor,
                ),
            )
        }
    }

    private companion object {
        const val PAIR_KEY = "pair"
        const val ADDRESS_LENGTH = 8
        val AddressPattern = Regex("[0-9A-F]{8}")
        val TICK = 1.seconds
        val RETRY_PAUSE = 2.seconds
    }
}
