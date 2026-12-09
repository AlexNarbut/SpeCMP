package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.climate

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import ru.alarmtrade.common.core.response.Response as SdkResponse
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommand
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.climate.ClimateDataSource

internal class FakeClimateDataSource : ClimateDataSource {
    var start: SdkResponse<Unit>? = SdkResponse.Success(Unit)
    var states: Flow<SdkResponse<DeviceState>>? = emptyFlow()
    var reply: SdkResponse<DiagnosticCommandResult>? = null

    val calls = mutableListOf<String>()
    val commands = mutableListOf<DiagnosticCommand>()

    override suspend fun startRequestingState(): SdkResponse<Unit>? {
        calls += "start"
        return start
    }

    override suspend fun stopRequestingState(): SdkResponse<Unit>? {
        calls += "stop"
        return SdkResponse.Success(Unit)
    }

    override fun telemetry(): Flow<SdkResponse<DeviceState>>? = states

    override suspend fun send(command: DiagnosticCommand): SdkResponse<DiagnosticCommandResult>? {
        commands += command
        return reply
    }
}
