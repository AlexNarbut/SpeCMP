package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.idlespeed

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.withContext
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.common.safeFlowRun
import ru.alarmtrade.specmp.core.specialist.sdk.interactorUnavailable
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse
import ru.alarmtrade.specmp.core.specialist.sdk.toResponseOrUnavailable
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.idlespeed.IdleSpeedDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.idlespeed.toRpm
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.idlespeed.IdleSpeedRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.idlespeed.IdleSpeedSaveResult

internal class SpecialistIdleSpeedRepository(private val dataSource: IdleSpeedDataSource) : IdleSpeedRepository {

    override fun rpm(): Flow<Response<Int>> = flow {
        when (val started = dataSource.startPolling(POLL_PERIOD_MS).toResponseOrUnavailable()) {
            is Response.Error -> emit(started)

            // Опрос — ресурс блока: останавливается и при отмене сбора (уход с экрана, потеря связи).
            is Response.Success -> emitAll(
                safeFlowRun { dataSource.telemetry()?.mapNotNull(::toRpmResponse) ?: flowOf(interactorUnavailable()) }
                    .onCompletion { withContext(NonCancellable) { dataSource.stopPolling() } },
            )
        }
    }

    override suspend fun saveIdleSpeed(): Response<IdleSpeedSaveResult> =
        dataSource.calibrateIdleSpeed().toResponseOrUnavailable()
            .map { if (it.isSuccess) IdleSpeedSaveResult.SAVED else IdleSpeedSaveResult.REJECTED }

    internal companion object {
        const val POLL_PERIOD_MS = 1_000L
    }
}

private fun toRpmResponse(sdk: SpecialistResponse<DeviceState>): Response<Int>? =
    when (val response = sdk.toResponse()) {
        is Response.Success -> response.value.toRpm()?.let { Response.Success(it) }
        is Response.Error -> response
    }
