package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.heater

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withContext
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.SendControlCommandRequest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.common.safeFlowRun
import ru.alarmtrade.specmp.core.specialist.sdk.interactorUnavailable
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse
import ru.alarmtrade.specmp.core.specialist.sdk.toResponseOrUnavailable
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.heater.HeaterDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.heater.toHeaterStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.heater.toSdk
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterStatus

private fun Response<DeviceState>.toHeaterResponse(): Response<HeaterStatus>? = when (this) {
    is Response.Success -> value.toHeaterStatus()?.let { Response.Success(it) }
    is Response.Error -> this
}

internal class SpecialistHeaterRepository(private val dataSource: HeaterDataSource) : HeaterRepository {

    override fun statuses(): Flow<Response<HeaterStatus>> = flow {
        val started = dataSource.startRequestingState().toResponseOrUnavailable()
        if (started is Response.Error) {
            emit(started)
            return@flow
        }
        try {
            safeFlowRun {
                dataSource.telemetry()
                    ?.mapNotNull { sdk -> sdk.toResponse().toHeaterResponse() }
                    ?: flowOf(interactorUnavailable())
            }.collect(::emit)
        } finally {
            // Опрос — ресурс блока: останавливаем и при отмене сбора (уход с экрана, потеря связи).
            withContext(NonCancellable) { dataSource.stopRequestingState() }
        }
    }

    override suspend fun send(command: HeaterCommand): Response<HeaterCommandReply> =
        dataSource.sendCommand(SendControlCommandRequest(command.toSdk())).toResponseOrUnavailable()
            .map { if (it.isSuccess) HeaterCommandReply.ACCEPTED else HeaterCommandReply.REJECTED }
}
