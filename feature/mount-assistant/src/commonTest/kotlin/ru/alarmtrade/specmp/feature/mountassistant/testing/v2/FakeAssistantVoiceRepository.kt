package ru.alarmtrade.specmp.feature.mountassistant.testing.v2

import kotlin.time.Duration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.AssistantVoiceException
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceRequest
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.repository.AssistantVoiceRepository

/** Фразу ведёт тест: [emit] / [fail] / [complete] — в идущую подписку [recognize]. */
internal class FakeAssistantVoiceRepository(availability: VoiceAvailability = VoiceAvailability.Available()) :
    AssistantVoiceRepository {
    val availability = MutableStateFlow<Response<VoiceAvailability>>(Response.Success(availability))
    val requests = mutableListOf<VoiceRequest>()
    var refreshes = 0
    var stops = 0
    var cancelled = 0
    var stopResult: Response<Unit> = Response.Success(Unit)
    private var session = Channel<Response<VoiceEvent>>(Channel.UNLIMITED)

    override fun availability(): Flow<Response<VoiceAvailability>> = availability

    override suspend fun refreshAvailability(): Response<Unit> {
        refreshes++
        return Response.Success(Unit)
    }

    override fun recognize(request: VoiceRequest): Flow<Response<VoiceEvent>> {
        val channel = Channel<Response<VoiceEvent>>(Channel.UNLIMITED)
        return flow {
            requests += request
            session = channel
            for (item in channel) {
                emit(item)
                val ended = item is Response.Error || (item as? Response.Success)?.value is VoiceEvent.Final
                if (ended) break
            }
        }.onCompletion { cause -> if (cause is CancellationException) cancelled++ }
    }

    override suspend fun stop(): Response<Unit> {
        stops++
        return stopResult
    }

    fun emit(event: VoiceEvent) {
        session.trySend(Response.Success(event))
    }

    fun fail(failure: VoiceFailure, retryAfter: Duration? = null) {
        session.trySend(Response.Error(AssistantVoiceException(failure, retryAfter)))
    }

    fun complete() {
        session.close()
    }
}
