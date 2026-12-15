package ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.climate

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import ru.alarmtrade.common.core.response.Response as SdkResponse
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommand
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.SendDiagnosticCommandRequest
import ru.alarmtrade.specialist.interactors.bluetoothAlarmDevice.BluetoothAlarmDeviceInteractor
import ru.alarmtrade.specmp.core.specialist.sdk.resolveOrNull

// Ответ null — интерактор недоступен на платформе.
internal interface ClimateDataSource {
    suspend fun startRequestingState(): SdkResponse<Unit>?
    suspend fun stopRequestingState(): SdkResponse<Unit>?
    fun telemetry(): Flow<SdkResponse<DeviceState>>?
    suspend fun send(command: DiagnosticCommand): SdkResponse<DiagnosticCommandResult>?
}

internal class SpecialistClimateDataSource(private val alarmDevice: () -> BluetoothAlarmDeviceInteractor) :
    ClimateDataSource {
    override suspend fun startRequestingState(): SdkResponse<Unit>? =
        alarmDevice.resolveOrNull()?.startRequestingDeviceStateUseCase?.execute()

    override suspend fun stopRequestingState(): SdkResponse<Unit>? =
        alarmDevice.resolveOrNull()?.stopRequestingDeviceStateUseCase?.execute()

    override fun telemetry(): Flow<SdkResponse<DeviceState>>? = alarmDevice.resolveOrNull()?.let { interactor ->
        flow { emitAll(interactor.getDeviceTelemetryStateFlowUseCase.execute()) }
    }

    override suspend fun send(command: DiagnosticCommand): SdkResponse<DiagnosticCommandResult>? =
        alarmDevice.resolveOrNull()?.sendDiagnosticCommandUseCase?.execute(SendDiagnosticCommandRequest(command))
}
