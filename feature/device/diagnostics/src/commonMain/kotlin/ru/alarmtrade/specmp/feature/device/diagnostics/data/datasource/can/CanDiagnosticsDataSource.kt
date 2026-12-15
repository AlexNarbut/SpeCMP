package ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.can

import ru.alarmtrade.common.core.response.Response as SdkResponse
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.SendDiagnosticCommandRequest
import ru.alarmtrade.specialist.interactors.bluetoothAlarmDevice.BluetoothAlarmDeviceInteractor
import ru.alarmtrade.specmp.core.specialist.sdk.resolveOrNull

// Ответ null — интерактор недоступен на платформе.
internal interface CanDiagnosticsDataSource {
    suspend fun send(request: SendDiagnosticCommandRequest): SdkResponse<DiagnosticCommandResult>?
}

internal class SpecialistCanDiagnosticsDataSource(private val alarmDevice: () -> BluetoothAlarmDeviceInteractor) :
    CanDiagnosticsDataSource {
    override suspend fun send(request: SendDiagnosticCommandRequest): SdkResponse<DiagnosticCommandResult>? =
        alarmDevice.resolveOrNull()?.sendDiagnosticCommandUseCase?.execute(request)
}
