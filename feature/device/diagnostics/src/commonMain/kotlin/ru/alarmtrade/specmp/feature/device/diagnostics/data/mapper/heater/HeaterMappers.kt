package ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.heater

import ru.alarmtrade.devices.domain.alarmDevice.commands.AlarmControlCommand
import ru.alarmtrade.devices.domain.alarmDevice.commands.ClearHeaterErrorsCommand
import ru.alarmtrade.devices.domain.alarmDevice.commands.TurnOffHeaterCommand
import ru.alarmtrade.devices.domain.alarmDevice.commands.TurnOnHeaterCommand
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.HeaterState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.HeaterType as SdkHeaterType
import ru.alarmtrade.devices.domain.alarmDevice.state.status.ServiceZoneStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterPhase
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterType

// Стартовый DeviceState.Empty (deviceId = -1) и неполные снимки — не статус подогревателя.
internal fun DeviceState.toHeaterStatus(): HeaterStatus? =
    if (deviceId < 0 || !isValid) null else carState.heaterState.toHeaterStatus()

internal fun HeaterState.toHeaterStatus(): HeaterStatus {
    val on = heaterStatus == ServiceZoneStatus.ON
    return HeaterStatus(
        type = heaterType.toDomain(),
        phase = when {
            !on -> HeaterPhase.OFF
            flame -> HeaterPhase.FLAME
            else -> HeaterPhase.IGNITION
        },
        temperature = temp,
        voltage = voltage,
        powerPercent = power,
        errors = errors,
    )
}

private fun SdkHeaterType.toDomain(): HeaterType = when (this) {
    SdkHeaterType.UNKNOWN -> HeaterType.UNKNOWN
    SdkHeaterType.WEBASTO -> HeaterType.WEBASTO
    SdkHeaterType.EBERRSPACHER -> HeaterType.EBERSPACHER
}

internal fun HeaterCommand.toSdk(): AlarmControlCommand = when (this) {
    HeaterCommand.START -> TurnOnHeaterCommand()
    HeaterCommand.STOP -> TurnOffHeaterCommand()
    HeaterCommand.CLEAR_ERRORS -> ClearHeaterErrorsCommand()
}
