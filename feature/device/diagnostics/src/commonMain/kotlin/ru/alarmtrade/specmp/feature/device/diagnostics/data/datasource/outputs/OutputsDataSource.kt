package ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.outputs

import ru.alarmtrade.common.core.response.Response as SdkResponse
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.OutputDiagnosticCommand
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.SendDiagnosticCommandRequest
import ru.alarmtrade.specialist.domain.alarmDevice.diagnostics.DiagnosticOutput
import ru.alarmtrade.specialist.interactors.bluetoothAlarmDevice.BluetoothAlarmDeviceInteractor
import ru.alarmtrade.specmp.core.specialist.sdk.resolveOrNull

// Ответ null — интерактор недоступен на платформе.
internal interface OutputsDataSource {
    suspend fun outputs(): SdkResponse<List<DiagnosticOutput>>?
    suspend fun send(command: OutputDiagnosticCommand): SdkResponse<DiagnosticCommandResult>?
}

internal class SpecialistOutputsDataSource(private val alarmDevice: () -> BluetoothAlarmDeviceInteractor) :
    OutputsDataSource {
    override suspend fun outputs(): SdkResponse<List<DiagnosticOutput>>? =
        alarmDevice.resolveOrNull()?.getDiagnosticOutputsUseCase?.execute()

    override suspend fun send(command: OutputDiagnosticCommand): SdkResponse<DiagnosticCommandResult>? =
        alarmDevice.resolveOrNull()?.sendDiagnosticCommandUseCase?.execute(SendDiagnosticCommandRequest(command))
}
