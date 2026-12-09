package ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.idlespeed

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.commands.ControlCommandResponse
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.SendControlCommandRequest
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.StartRequestingDeviceStateRequest
import ru.alarmtrade.specialist.domain.alarmDevice.commands.CalibrateIdleSpeedCommand
import ru.alarmtrade.specialist.interactors.bluetoothAlarmDevice.BluetoothAlarmDeviceInteractor
import ru.alarmtrade.specmp.core.specialist.sdk.resolveOrNull

// null — интерактор недоступен на платформе.
internal interface IdleSpeedDataSource {
    suspend fun startPolling(delayMs: Long): SpecialistResponse<Unit>?
    suspend fun stopPolling(): SpecialistResponse<Unit>?
    fun telemetry(): Flow<SpecialistResponse<DeviceState>>?
    suspend fun calibrateIdleSpeed(): SpecialistResponse<ControlCommandResponse>?
}

internal class SpecialistIdleSpeedDataSource(private val alarmDevice: () -> BluetoothAlarmDeviceInteractor) :
    IdleSpeedDataSource {
    override suspend fun startPolling(delayMs: Long) = alarmDevice.resolveOrNull()
        ?.startRequestingDeviceStateWithDelayUseCase
        ?.execute(StartRequestingDeviceStateRequest(delayMs))

    override suspend fun stopPolling() = alarmDevice.resolveOrNull()?.stopRequestingDeviceStateUseCase?.execute()

    override fun telemetry() = alarmDevice.resolveOrNull()?.let { interactor ->
        flow { emitAll(interactor.getDeviceTelemetryStateFlowUseCase.execute()) }
    }

    override suspend fun calibrateIdleSpeed() = alarmDevice.resolveOrNull()
        ?.sendControlCommandUseCase
        ?.execute(SendControlCommandRequest(CalibrateIdleSpeedCommand()))
}
