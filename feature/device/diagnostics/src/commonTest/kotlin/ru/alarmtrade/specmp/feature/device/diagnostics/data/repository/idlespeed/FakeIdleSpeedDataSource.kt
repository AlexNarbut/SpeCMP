package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.idlespeed

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.commands.ControlCommandResponse
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.idlespeed.IdleSpeedDataSource

internal class FakeIdleSpeedDataSource : IdleSpeedDataSource {
    var start: SpecialistResponse<Unit>? = SpecialistResponse.Success(Unit)
    var states: Flow<SpecialistResponse<DeviceState>>? = emptyFlow()
    var reply: SpecialistResponse<ControlCommandResponse>? = null
    val calls = mutableListOf<String>()

    override suspend fun startPolling(delayMs: Long): SpecialistResponse<Unit>? {
        calls += "start:$delayMs"
        return start
    }

    override suspend fun stopPolling(): SpecialistResponse<Unit>? {
        calls += "stop"
        return SpecialistResponse.Success(Unit)
    }

    override fun telemetry(): Flow<SpecialistResponse<DeviceState>>? = states

    override suspend fun calibrateIdleSpeed(): SpecialistResponse<ControlCommandResponse>? {
        calls += "calibrate"
        return reply
    }
}
