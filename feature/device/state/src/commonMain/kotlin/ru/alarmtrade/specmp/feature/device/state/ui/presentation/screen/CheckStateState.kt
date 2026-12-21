package ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen

import androidx.compose.runtime.Immutable
import kotlin.time.Duration
import kotlin.time.TimeMark
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.feature.device.presentation.core.pin.ServicePinDialogState
import ru.alarmtrade.specmp.feature.device.presentation.core.programmode.ProgramModeBlockState
import ru.alarmtrade.specmp.feature.device.state.domain.model.Autostart
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.SimBalance
import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState
import ru.alarmtrade.specmp.feature.device.state.domain.model.Zone

/**
 * @property staleSeconds новых снимков нет столько секунд (≥ порога) при живой связи; `null` — данные свежие.
 * @property savedIdleSpeed обороты холостого хода, записанные в блок с этого экрана (метка на тахометре).
 * @property customButtons кнопки пульта, выбранные пользователем; `null` — набор по умолчанию.
 * @property setup открыто окно «Настройка кнопок».
 * @property programExiting быстрый монтаж: приложение само выводит блок из режима программирования.
 * @property linked связь с блоком есть; без неё карточка статуса не открывает шиты по последнему снимку.
 */
@Immutable
data class CheckStateState(
    val deviceName: String? = null,
    val deviceId: Long? = null,
    val linked: Boolean = false,
    val fastMount: Boolean = false,
    val vehicle: VehicleState? = null,
    val tick: Int = 0,
    val changedZones: Set<Zone> = emptySet(),
    val guardChanged: Boolean = false,
    val staleSeconds: Int? = null,
    val commands: List<CommandUi> = emptyList(),
    val statuses: Map<StateCommand, CommandStatus> = emptyMap(),
    val pending: StateCommand? = null,
    val programExiting: Boolean = false,
    val dialog: CheckStateDialog? = null,
    val lastSnapshot: TimeMark? = null,
    val resultSeq: Int = 0,
    val simBalance: SimBalance? = null,
    val savedIdleSpeed: Int? = null,
    val holdDuration: HoldDuration = HoldDuration.NORMAL,
    val customButtons: List<PultButton>? = null,
    val setup: ButtonSetup? = null,
) {
    val loading: Boolean get() = vehicle == null

    /** Тревога видна только под охраной (как в макете): иначе «Тревога» в зоне — просто её значение. */
    val alarm: Boolean get() = vehicle?.alarm == true

    /** Расширенный монтаж, блок в режиме программирования: команды пульта, кроме выхода, открывают шит. */
    val programLocked: Boolean get() = !fastMount && vehicle?.programMode == true

    /** Шит по касанию карточки статуса; `null` — карточка не нажимается. В быстром монтаже ТО — командой пульта. */
    val heroSheet: CheckStateDialog?
        get() {
            val vehicle = vehicle ?: return null
            return when {
                !linked -> null
                staleSeconds != null -> CheckStateDialog.Stale
                programLocked && !alarm -> CheckStateDialog.ProgramMode()
                !fastMount && vehicle.serviceMode -> CheckStateDialog.ServiceMode()
                else -> null
            }
        }

    val buttons: List<PultButton>
        get() = customButtons ?: DefaultButtons

    val pultCommands: List<CommandUi>
        get() = buttons.map { button ->
            val command = button.command(vehicle)
            commands.find { it.command == command }
                ?: CommandUi(command, sheet = programLocked && command != StateCommand.PROGRAM_MODE_OFF)
        }

    /** Доступные команды, которых нет на пульте. */
    val otherCommands: List<CommandUi>
        get() {
            val pult = pultCommands.map { it.command }
            return commands.filter { it.command !in pult }
        }

    fun status(command: StateCommand): CommandStatus = statuses[command] ?: CommandStatus.Idle

    /** Почему команду сейчас не выполнить; кнопка приглушена, но нажимается — причину показывает тост. */
    fun blocker(command: StateCommand): CommandBlocker? = when {
        vehicle == null -> null
        command == StateCommand.SAVE_IDLE_SPEED -> idleSpeedBlocker(vehicle, staleSeconds)
        else -> missingReason(command, vehicle, fastMount)
    }

    /** Блокировка ввода PIN — в открытый диалог PIN; без него не меняется. */
    fun withPinLock(lock: Duration?): CheckStateState {
        val pinDialog = dialog as? CheckStateDialog.Pin ?: return this
        return copy(dialog = pinDialog.copy(pin = pinDialog.pin.copy(lockedFor = lock)))
    }
}

/** [tap] — отправка обычным нажатием, без удержания; [sheet] — нажатие открывает лист команды. */
@Immutable
data class CommandUi(
    val command: StateCommand,
    val danger: Boolean = false,
    val tap: Boolean = false,
    val sheet: Boolean = false,
) {
    val opensSheet: Boolean get() = danger || sheet
}

@Immutable
sealed interface CommandStatus {
    data object Idle : CommandStatus

    data object Sending : CommandStatus

    /** Итог; [seq] отличает повторный итог той же команды (его сброс по таймеру не трогает новый). */
    data class Finished(val outcome: CommandOutcome, val seq: Int) : CommandStatus
}

enum class CommandOutcome { DONE, REJECTED, NO_REPLY, NO_LINK }

enum class CommandBlocker { ENGINE_OFF, STALE, FAST_MOUNT, NO_GSM, ONE_SIM }

@Immutable
sealed interface CheckStateDialog {
    data class Confirm(val command: StateCommand) : CheckStateDialog

    data class Pin(val pin: ServicePinDialogState = ServicePinDialogState()) : CheckStateDialog

    data class Blocked(val block: ProgramModeBlockState) : CheckStateDialog

    data class Exit(val service: Boolean, val program: Boolean) : CheckStateDialog

    /** [active] — текущая SIM, с 0. */
    data class SelectSim(val count: Int, val active: Int) : CheckStateDialog

    /** [result] — итог последней записи, живёт до закрытия листа или новой записи. */
    data class IdleSpeed(val saving: Boolean = false, val result: CommandOutcome? = null) : CheckStateDialog

    /** [error] — выход из режима не удался при живой связи. */
    data class ProgramMode(val error: Boolean = false) : CheckStateDialog

    /** [busy] — «Выключить» отправлено, ждём снимка без ТО. */
    data class ServiceMode(val busy: Boolean = false) : CheckStateDialog

    data object Stale : CheckStateDialog

    data object FastBack : CheckStateDialog

    data class FastFinish(val notDone: Int, val total: Int) : CheckStateDialog
}

internal fun idleSpeedBlocker(vehicle: VehicleState?, staleSeconds: Int?): CommandBlocker? {
    val engine = vehicle?.engine
    val rpm = engine?.rpm ?: 0
    return when {
        engine?.status != EngineStatus.RUNNING || rpm <= 0 -> CommandBlocker.ENGINE_OFF
        staleSeconds != null -> CommandBlocker.STALE
        else -> null
    }
}

internal fun commandsFor(vehicle: VehicleState?, fastMount: Boolean): List<CommandUi> {
    val commands = availableCommands(vehicle, fastMount)
    if (fastMount || vehicle?.programMode != true) return commands
    return commands.map { if (it.command == StateCommand.PROGRAM_MODE_OFF) it else it.copy(sheet = true) }
}

private fun availableCommands(vehicle: VehicleState?, fastMount: Boolean): List<CommandUi> {
    val engineRunning = vehicle?.engine?.status == EngineStatus.RUNNING
    val autostartRunning = vehicle?.engine?.autostart is Autostart.Running
    val heater = if (vehicle?.heater?.on == true) StateCommand.HEATER_OFF else StateCommand.HEATER_ON
    val service = if (vehicle?.serviceMode == true) StateCommand.SERVICE_MODE_OFF else StateCommand.SERVICE_MODE_ON
    val program = if (vehicle?.programMode == true) StateCommand.PROGRAM_MODE_OFF else StateCommand.PROGRAM_MODE_ON
    val link = vehicle?.link
    val gsmSims = if (link != null && link.gsmOn && !fastMount) link.simCount else 0
    return buildList {
        add(CommandUi(StateCommand.ARM))
        add(CommandUi(StateCommand.DISARM))
        if (!engineRunning) add(CommandUi(StateCommand.START_ENGINE, danger = true))
        if (autostartRunning) add(CommandUi(StateCommand.EXTEND_AUTOSTART))
        if (engineRunning) add(CommandUi(StateCommand.STOP_ENGINE))
        add(CommandUi(StateCommand.SAVE_IDLE_SPEED, sheet = true))
        add(CommandUi(StateCommand.OPEN_TRUNK))
        add(CommandUi(heater))
        add(CommandUi(service))
        if (!fastMount) add(CommandUi(program))
        add(CommandUi(StateCommand.PANIC, danger = true))
        add(CommandUi(StateCommand.LIGHT_WAY))
        if (gsmSims >= 2) add(CommandUi(StateCommand.SELECT_SIM, sheet = true))
        if (gsmSims >= 1) add(CommandUi(StateCommand.REQUEST_SIM_BALANCE, tap = true))
    }
}
