package ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.climate

import kotlinx.collections.immutable.persistentMapOf
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.ClimateDiagnosticCode
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.ClimateDiagnosticCommand
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.ClimateTemperatureDiagnosticCommand
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommand
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.ClimateAdvanceHeaterStatus
import ru.alarmtrade.devices.domain.alarmDevice.state.status.ClimateParam
import ru.alarmtrade.devices.domain.alarmDevice.state.status.ClimateParamStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateControl
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunctionStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateSnapshot

/** Пустой стартовый снимок SDK (`deviceId == -1`, невалидный) — `null`. */
internal fun DeviceState.toClimateSnapshot(): ClimateSnapshot? {
    if (deviceId < 0 || !isValid) return null
    val climate = carState.climateInfo
    return ClimateSnapshot(
        persistentMapOf(
            ClimateFunction.SEAT_HEATING to climate.seatHeating.toLevel(),
            ClimateFunction.SEAT_AERATION to climate.seatAeration.toLevel(),
            ClimateFunction.STEERING_HEATING to climate.steeringWheelHeating.toSwitch(),
            ClimateFunction.GLASS_HEATING to climate.glassHeating.toSwitch(),
            ClimateFunction.DEFROSTER to climate.defroster.toSwitch(),
            ClimateFunction.CLIMATE to ClimateFunctionStatus.Climate(
                on = climate.climate.status == ClimateParamStatus.ENABLE,
                temperature = climate.climate.value,
            ),
            ClimateFunction.AIR_CONDITIONER to climate.airConditioner.toSwitch(),
            ClimateFunction.HV_BAT_HEATING to climate.hvBatHeating.toSwitch(),
        ),
    )
}

private fun ClimateParam.HeaterStatus.toLevel() = ClimateFunctionStatus.Level(
    when (status) {
        ClimateAdvanceHeaterStatus.DISABLE -> 0
        ClimateAdvanceHeaterStatus.LEVEL_1 -> 1
        ClimateAdvanceHeaterStatus.LEVEL_2 -> 2
        ClimateAdvanceHeaterStatus.LEVEL_3 -> MAX_HEATER_LEVEL
    },
)

private fun ClimateParam.OnlyStatus.toSwitch() = ClimateFunctionStatus.Switch(status == ClimateParamStatus.ENABLE)

/** Кнопка без кода (действие не этой функции) — `null`. */
internal fun ClimateCommand.toSdk(): DiagnosticCommand? = when (this) {
    is ClimateCommand.SetTemperature -> ClimateTemperatureDiagnosticCommand(celsius)
    is ClimateCommand.Switch -> control.toSdkCode()?.let(::ClimateDiagnosticCommand)
}

internal fun DiagnosticCommandResult.toReply(): ClimateCommandReply = when (this) {
    DiagnosticCommandResult.SUPPORTED -> ClimateCommandReply.SUPPORTED
    DiagnosticCommandResult.UNSUPPORTED -> ClimateCommandReply.UNSUPPORTED
}

private fun ClimateControl.toSdkCode(): ClimateDiagnosticCode? = when (function) {
    ClimateFunction.COMFORT -> when (action) {
        ClimateAction.WINDOWS_UP -> ClimateDiagnosticCode.WINDOW_UP
        ClimateAction.WINDOWS_DOWN -> ClimateDiagnosticCode.WINDOW_DOWN
        else -> null
    }

    else -> switchCodes[function]?.let { (on, off) -> onOff(on, off) }
}

private val switchCodes: Map<ClimateFunction, Pair<ClimateDiagnosticCode, ClimateDiagnosticCode>> = mapOf(
    ClimateFunction.SEAT_HEATING to (ClimateDiagnosticCode.SEAT_HEATING_ON to ClimateDiagnosticCode.SEAT_HEATING_OFF),
    ClimateFunction.SEAT_AERATION to
        (ClimateDiagnosticCode.SEAT_AERATION_ON to ClimateDiagnosticCode.SEAT_AERATION_OFF),
    ClimateFunction.STEERING_HEATING to
        (ClimateDiagnosticCode.STEERING_WHEEL_HEATING_ON to ClimateDiagnosticCode.STEERING_WHEEL_HEATING_OFF),
    ClimateFunction.GLASS_HEATING to
        (ClimateDiagnosticCode.GLASS_HEATING_ON to ClimateDiagnosticCode.GLASS_HEATING_OFF),
    ClimateFunction.DEFROSTER to (ClimateDiagnosticCode.DEFROSTER_ON to ClimateDiagnosticCode.DEFROSTER_OFF),
    ClimateFunction.CLIMATE to (ClimateDiagnosticCode.CLIMATE_ON to ClimateDiagnosticCode.CLIMATE_OFF),
    ClimateFunction.AIR_CONDITIONER to
        (ClimateDiagnosticCode.AIR_CONDITION_ON to ClimateDiagnosticCode.AIR_CONDITION_OFF),
    ClimateFunction.HV_BAT_HEATING to
        (ClimateDiagnosticCode.HV_BAT_HEATING_ON to ClimateDiagnosticCode.HV_BAT_HEATING_OFF),
    ClimateFunction.COMMAND_1 to (ClimateDiagnosticCode.CMD_1_ON to ClimateDiagnosticCode.CMD_1_OFF),
    ClimateFunction.COMMAND_2 to (ClimateDiagnosticCode.CMD_2_ON to ClimateDiagnosticCode.CMD_2_OFF),
    ClimateFunction.COMMAND_3 to (ClimateDiagnosticCode.CMD_3_ON to ClimateDiagnosticCode.CMD_3_OFF),
)

private fun ClimateControl.onOff(on: ClimateDiagnosticCode, off: ClimateDiagnosticCode): ClimateDiagnosticCode? =
    when (action) {
        ClimateAction.ON -> on
        ClimateAction.OFF -> off
        else -> null
    }

private const val MAX_HEATER_LEVEL = 3
