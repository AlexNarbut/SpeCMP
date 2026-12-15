package ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate

import kotlinx.collections.immutable.ImmutableMap

/** Функции климата — все 12 всегда: блок не сообщает, какие есть у машины. [hasStatus] — есть ли живой статус. */
enum class ClimateFunction(val hasStatus: Boolean = true) {
    SEAT_HEATING,
    SEAT_AERATION,
    STEERING_HEATING,
    GLASS_HEATING,
    DEFROSTER,
    COMFORT(hasStatus = false),
    CLIMATE,
    AIR_CONDITIONER,
    HV_BAT_HEATING,
    COMMAND_1(hasStatus = false),
    COMMAND_2(hasStatus = false),
    COMMAND_3(hasStatus = false),
    ;

    val actions: List<ClimateAction>
        get() = if (this == COMFORT) COMFORT_ACTIONS else SWITCH_ACTIONS
}

enum class ClimateAction { ON, OFF, WINDOWS_UP, WINDOWS_DOWN, SET_TEMPERATURE }

/** Кнопка команды: функция + действие. */
data class ClimateControl(val function: ClimateFunction, val action: ClimateAction)

sealed interface ClimateCommand {
    val control: ClimateControl

    data class Switch(override val control: ClimateControl) : ClimateCommand

    data class SetTemperature(val celsius: Int) : ClimateCommand {
        override val control: ClimateControl get() = TEMPERATURE_CONTROL
    }
}

sealed interface ClimateFunctionStatus {
    /** Уровень 0 — выключено, 1…3 — уровень подогрева или вентиляции. */
    data class Level(val level: Int) : ClimateFunctionStatus

    data class Switch(val on: Boolean) : ClimateFunctionStatus

    data class Climate(val on: Boolean, val temperature: Int) : ClimateFunctionStatus
}

/** Снимок статуса климата; функций без статуса ([ClimateFunction.hasStatus]) в нём нет. */
data class ClimateSnapshot(val statuses: ImmutableMap<ClimateFunction, ClimateFunctionStatus>)

enum class ClimateCommandReply { SUPPORTED, UNSUPPORTED }

val TEMPERATURE_CONTROL: ClimateControl = ClimateControl(ClimateFunction.CLIMATE, ClimateAction.SET_TEMPERATURE)

private val SWITCH_ACTIONS = listOf(ClimateAction.ON, ClimateAction.OFF)
private val COMFORT_ACTIONS = listOf(ClimateAction.WINDOWS_UP, ClimateAction.WINDOWS_DOWN)
