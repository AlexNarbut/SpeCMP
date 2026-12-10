package ru.alarmtrade.specmp.feature.device.autostart.data.repository

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.transformWhile
import ru.alarmtrade.specialist.domain.errors.IncorrectServicePinException
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlockedException
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.common.safeFlowRun
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse
import ru.alarmtrade.specmp.core.specialist.sdk.toResponseOrUnavailable
import ru.alarmtrade.specmp.feature.device.autostart.data.datasource.AutostartDataSource
import ru.alarmtrade.specmp.feature.device.autostart.data.mapper.isWriting
import ru.alarmtrade.specmp.feature.device.autostart.data.mapper.toAutostartState
import ru.alarmtrade.specmp.feature.device.autostart.data.mapper.toEvent
import ru.alarmtrade.specmp.feature.device.autostart.domain.model.AutostartState
import ru.alarmtrade.specmp.feature.device.autostart.domain.model.BypassEvent
import ru.alarmtrade.specmp.feature.device.autostart.domain.model.BypassLearningException
import ru.alarmtrade.specmp.feature.device.autostart.domain.model.CloneEvent
import ru.alarmtrade.specmp.feature.device.autostart.domain.model.CloneProcedureException
import ru.alarmtrade.specmp.feature.device.autostart.domain.model.CloneProcedureFailure
import ru.alarmtrade.specmp.feature.device.autostart.domain.repository.AutostartStatusRepository
import ru.alarmtrade.specmp.feature.device.autostart.domain.repository.BypassLearningRepository
import ru.alarmtrade.specmp.feature.device.autostart.domain.repository.CloneRepository

/** Поток кончается на итоге или на первой ошибке SDK; лог событий обучения на сервер SDK пишет сам. */
internal class SpecialistBypassLearningRepository(private val dataSource: AutostartDataSource) :
    BypassLearningRepository {

    override fun learn(): Flow<Response<BypassEvent>> = flow {
        val source = dataSource.learnBypass()
        if (source == null) {
            emit(Response.Error(BypassLearningException()))
            return@flow
        }
        val events = safeFlowRun { source.map { it.toResponse() } }
            .transformWhile { response ->
                when (response) {
                    is Response.Success -> emit(Response.Success(response.value.toEvent()))
                    is Response.Error -> emit(Response.Error(response.exception.toBypassError()))
                }
                response is Response.Success
            }
        emitAll(events)
    }

    // Отказ блока войти в режим программирования идёт наружу как есть — экран показывает общий диалог причин.
    private fun Throwable.toBypassError(): Throwable =
        this as? ProgramModeBlockedException ?: BypassLearningException(this)
}

internal class SpecialistCloneRepository(private val dataSource: AutostartDataSource) : CloneRepository {

    private val logger = Logger.withTag(this::class.simpleName.orEmpty())

    override suspend fun attempts(): Response<Int?> {
        val response = dataSource.cloneAttempts().toResponseOrUnavailable().map { it.int }
        when (response) {
            is Response.Success -> logger.d { "Clone attempts: ${response.value}" }
            is Response.Error -> logger.w(response.exception) { "Clone attempts failed: ${response.exception}" }
        }
        return response
    }

    override fun run(): Flow<Response<CloneEvent>> = flow {
        val source = dataSource.cloneProcedure()
        if (source == null) {
            logger.w { "Clone procedure unavailable: SDK interactor or device not ready" }
            emit(Response.Error(CloneProcedureException(CloneProcedureFailure.UNKNOWN)))
            return@flow
        }
        logger.d { "Clone procedure started" }
        // Дошли ли до записи в блок: от этого зависит смысл итога «готово» (см. toEvent).
        var written = false
        val events = safeFlowRun { source.map { it.toResponse() } }
            .transformWhile { response ->
                when (response) {
                    is Response.Success -> {
                        val state = response.value
                        val event = state.toEvent(written)
                        logger.d {
                            "Clone SDK state: status=${state.status}, cloneStatus=${state.cloneResult}, " +
                                "calculatingError=${state.calculatingError}, tips=${state.tips} -> $event"
                        }
                        written = written || event.isWriting
                        emit(Response.Success(event))
                    }

                    is Response.Error -> {
                        val error = response.exception.toCloneError()
                        logger.w(response.exception) { "Clone SDK error: ${response.exception} -> $error" }
                        emit(Response.Error(error))
                    }
                }
                response is Response.Success
            }
            .onEach { response ->
                if (response is Response.Success && response.value is CloneEvent.Finished) {
                    logger.d { "Clone procedure finished: ${response.value}" }
                }
            }
        emitAll(events)
    }

    private fun Throwable.toCloneError(): Throwable = when (this) {
        is ProgramModeBlockedException -> this
        is IncorrectServicePinException -> CloneProcedureException(CloneProcedureFailure.WRONG_PIN, this)
        else -> CloneProcedureException(CloneProcedureFailure.UNKNOWN, this)
    }
}

internal class SpecialistAutostartStatusRepository(private val dataSource: AutostartDataSource) :
    AutostartStatusRepository {

    override suspend fun status(): Response<AutostartState> =
        dataSource.cloneBypassState().toResponseOrUnavailable().map { it.toAutostartState() }
}
