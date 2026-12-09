package ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.heater

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.commands.ControlCommandResponse
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.SendControlCommandRequest
import ru.alarmtrade.specialist.interactors.bluetoothAlarmDevice.BluetoothAlarmDeviceInteractor
import ru.alarmtrade.specmp.core.specialist.sdk.resolveOrNull

// Ответ null — интерактор недоступен на платформе.
internal interface HeaterDataSource {
    suspend fun startRequestingState(): SpecialistResponse<Unit>?
    suspend fun stopRequestingState(): SpecialistResponse<Unit>?
    fun telemetry(): Flow<SpecialistResponse<DeviceState>>?
    suspend fun sendCommand(request: SendControlCommandRequest): SpecialistResponse<ControlCommandResponse>?
}

internal class SpecialistHeaterDataSource(private val alarmDevice: () -> BluetoothAlarmDeviceInteractor) :
    HeaterDataSource {
    override suspend fun startRequestingState() =
        alarmDevice.resolveOrNull()?.startRequestingDeviceStateUseCase?.execute()

    override suspend fun stopRequestingState() =
        alarmDevice.resolveOrNull()?.stopRequestingDeviceStateUseCase?.execute()

    override fun telemetry() = alarmDevice.resolveOrNull()?.getDeviceTelemetryStateFlowUseCase?.let { useCase ->
        flow { emitAll(useCase.execute()) }
    }

    override suspend fun sendCommand(request: SendControlCommandRequest) =
        alarmDevice.resolveOrNull()?.sendControlCommandUseCase?.execute(request)
}
