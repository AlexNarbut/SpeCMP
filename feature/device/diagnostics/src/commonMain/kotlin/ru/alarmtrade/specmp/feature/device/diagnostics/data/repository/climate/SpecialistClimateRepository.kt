package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.climate

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withContext
import ru.alarmtrade.common.core.response.Response as SdkResponse
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.common.safeFlowRun
import ru.alarmtrade.specmp.core.specialist.sdk.interactorUnavailable
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse
import ru.alarmtrade.specmp.core.specialist.sdk.toResponseOrUnavailable
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.climate.ClimateDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.climate.toClimateSnapshot
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.climate.toReply
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.climate.toSdk
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateSnapshot

internal class SpecialistClimateRepository(private val dataSource: ClimateDataSource) : ClimateRepository {

    override fun statuses(): Flow<Response<ClimateSnapshot>> = flow {
        val started = dataSource.startRequestingState().toResponseOrUnavailable()
        if (started is Response.Error) {
            emit(started)
            return@flow
        }
        try {
            safeFlowRun { dataSource.telemetry()?.toSnapshots() ?: flowOf(interactorUnavailable()) }
                .collect(::emit)
        } finally {
            // Опрос — ресурс блока: останавливаем и при отмене сбора (уход с экрана, потеря связи).
            withContext(NonCancellable) { dataSource.stopRequestingState() }
        }
    }

    override suspend fun send(command: ClimateCommand): Response<ClimateCommandReply> {
        val sdkCommand = command.toSdk() ?: return Response.Error(IllegalArgumentException("No code for $command"))
        return dataSource.send(sdkCommand).toResponseOrUnavailable().map { it.toReply() }
    }
}

private fun Flow<SdkResponse<DeviceState>>.toSnapshots(): Flow<Response<ClimateSnapshot>> = mapNotNull { sdk ->
    when (val response = sdk.toResponse()) {
        is Response.Success -> response.value.toClimateSnapshot()?.let { Response.Success(it) }
        is Response.Error -> response
    }
}
