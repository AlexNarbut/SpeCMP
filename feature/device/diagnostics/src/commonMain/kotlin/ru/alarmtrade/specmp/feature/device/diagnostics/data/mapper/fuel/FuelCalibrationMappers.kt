package ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.fuel

import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.FuelCalibrationAction as SdkAction
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.FuelCalibrationLevel
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.FuelCalibrationReadiness as SdkReadiness
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationReadiness
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelLevel

internal fun fuelLevels(): List<FuelLevel> = FuelCalibrationLevel.entries.map { FuelLevel(it.index, it.percent) }

internal fun FuelCalibrationAction.toSdk(): SdkAction = when (this) {
    FuelCalibrationAction.ADD -> SdkAction.ADD
    FuelCalibrationAction.DELETE -> SdkAction.DELETE
}

internal fun SdkReadiness.toDomain(): FuelCalibrationReadiness = when (this) {
    SdkReadiness.READY -> FuelCalibrationReadiness.READY
    SdkReadiness.PROGRAM_MODE_EXITED -> FuelCalibrationReadiness.PROGRAM_MODE_EXITED
    SdkReadiness.ENGINE_NOT_STARTED -> FuelCalibrationReadiness.ENGINE_NOT_STARTED
}

internal fun DiagnosticCommandResult.toFuelReply(): FuelCalibrationReply = when (this) {
    DiagnosticCommandResult.SUPPORTED -> FuelCalibrationReply.ACCEPTED
    DiagnosticCommandResult.UNSUPPORTED -> FuelCalibrationReply.UNSUPPORTED
}
