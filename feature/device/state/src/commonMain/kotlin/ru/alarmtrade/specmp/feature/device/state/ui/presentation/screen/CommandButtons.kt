package ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState

/** Кнопка, которую можно вынести на пульт; парные команды — одна кнопка. Имена хранятся в настройках: не менять. */
enum class PultButton {
    ARM,
    DISARM,
    ENGINE,
    SERVICE_MODE,
    HEATER,
    TRUNK,
    IDLE_SPEED,
    PANIC,
    LIGHT_WAY,
    PROGRAM_MODE,
    SELECT_SIM,
    SIM_BALANCE,
}

/** Окно «Настройка кнопок»: [selected] ждёт вторую кнопку для обмена, [placed] только что встала на пульт. */
@Immutable
data class ButtonSetup(val selected: PultButton? = null, val placed: PultButton? = null)

internal const val PULT_BUTTONS = 5

internal val DefaultButtons: List<PultButton> = listOf(
    PultButton.ARM,
    PultButton.DISARM,
    PultButton.ENGINE,
    PultButton.SERVICE_MODE,
    PultButton.HEATER,
)

/** Сохранённое другой версией приложения или повреждённое — как ненастроенное. */
internal fun parseButtons(saved: List<String>?): List<PultButton>? = saved
    ?.mapNotNull { name -> PultButton.entries.find { it.name == name } }
    ?.distinct()
    ?.takeIf { it.size == PULT_BUTTONS }

internal fun List<PultButton>.swapped(first: PultButton, second: PultButton): List<PultButton> = map {
    when (it) {
        first -> second
        second -> first
        else -> it
    }
}

internal fun PultButton.command(vehicle: VehicleState?): StateCommand = when (this) {
    PultButton.ARM -> StateCommand.ARM

    PultButton.DISARM -> StateCommand.DISARM

    PultButton.ENGINE ->
        paired(vehicle?.engine?.status == EngineStatus.RUNNING, StateCommand.START_ENGINE, StateCommand.STOP_ENGINE)

    PultButton.SERVICE_MODE ->
        paired(vehicle?.serviceMode, StateCommand.SERVICE_MODE_ON, StateCommand.SERVICE_MODE_OFF)

    PultButton.HEATER -> paired(vehicle?.heater?.on, StateCommand.HEATER_ON, StateCommand.HEATER_OFF)

    PultButton.TRUNK -> StateCommand.OPEN_TRUNK

    PultButton.IDLE_SPEED -> StateCommand.SAVE_IDLE_SPEED

    PultButton.PANIC -> StateCommand.PANIC

    PultButton.LIGHT_WAY -> StateCommand.LIGHT_WAY

    PultButton.PROGRAM_MODE ->
        paired(vehicle?.programMode, StateCommand.PROGRAM_MODE_ON, StateCommand.PROGRAM_MODE_OFF)

    PultButton.SELECT_SIM -> StateCommand.SELECT_SIM

    PultButton.SIM_BALANCE -> StateCommand.REQUEST_SIM_BALANCE
}

private fun paired(active: Boolean?, on: StateCommand, off: StateCommand): StateCommand =
    if (active == true) off else on

/** Почему команды сейчас нет среди доступных ([commandsFor]): её кнопка остаётся на пульте приглушённой. */
internal fun missingReason(command: StateCommand, vehicle: VehicleState, fastMount: Boolean): CommandBlocker? =
    when (command) {
        StateCommand.PROGRAM_MODE_ON, StateCommand.PROGRAM_MODE_OFF -> CommandBlocker.FAST_MOUNT.takeIf { fastMount }

        StateCommand.SELECT_SIM, StateCommand.REQUEST_SIM_BALANCE -> when {
            fastMount -> CommandBlocker.FAST_MOUNT
            !vehicle.link.gsmOn || vehicle.link.simCount < 1 -> CommandBlocker.NO_GSM
            command == StateCommand.SELECT_SIM && vehicle.link.simCount < 2 -> CommandBlocker.ONE_SIM
            else -> null
        }

        else -> null
    }
