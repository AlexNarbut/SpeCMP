package ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.fuel

import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.FuelCalibrationReadiness
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.CalibrateFuelRequest
import ru.alarmtrade.specialist.interactors.bluetoothAlarmDevice.BluetoothAlarmDeviceInteractor
import ru.alarmtrade.specmp.core.specialist.sdk.resolveOrNull

// Ответ null — интерактор недоступен на платформе.
internal interface FuelCalibrationDataSource {
    suspend fun prepare(): SpecialistResponse<FuelCalibrationReadiness>?

    suspend fun calibrate(request: CalibrateFuelRequest): SpecialistResponse<DiagnosticCommandResult>?

    suspend fun resetProgrammingLevels(): SpecialistResponse<Unit>?
}

internal class SpecialistFuelCalibrationDataSource(private val alarmDevice: () -> BluetoothAlarmDeviceInteractor) :
    FuelCalibrationDataSource {
    override suspend fun prepare(): SpecialistResponse<FuelCalibrationReadiness>? =
        alarmDevice.resolveOrNull()?.prepareFuelCalibrationUseCase?.execute()

    override suspend fun calibrate(request: CalibrateFuelRequest): SpecialistResponse<DiagnosticCommandResult>? =
        alarmDevice.resolveOrNull()?.calibrateFuelUseCase?.execute(request)

    override suspend fun resetProgrammingLevels(): SpecialistResponse<Unit>? =
        alarmDevice.resolveOrNull()?.resetProgrammingLevelsUseCase?.execute()
}
