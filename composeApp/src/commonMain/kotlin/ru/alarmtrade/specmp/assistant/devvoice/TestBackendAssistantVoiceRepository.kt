package ru.alarmtrade.specmp.assistant.devvoice

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceRequest
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.repository.AssistantVoiceRepository

/**
 * Временный прямой клиент локального тестового бэкенда (контракт «Ассистента 2.0», методы 1, 3 и 4) — только
 * отладочная сборка Android и desktop, пока протокол отлаживается; затем переезжает в модуль SDK `specialist-voice`.
 * После `final` с текстом — `Processing` и очистка (`Interpret`); не ответила — в поиск идёт сырой текст.
 */
@OptIn(ExperimentalUuidApi::class)
internal class TestBackendAssistantVoiceRepository(
    private val http: DevVoiceHttp,
    private val phrase: DevVoicePhrase,
    private val baseUrl: () -> String,
    private val newSessionId: () -> String = { Uuid.random().toString() },
) : AssistantVoiceRepository {

    private val availabilityState = MutableStateFlow<VoiceAvailability?>(null)
    private val stopSignal = MutableStateFlow<CompletableDeferred<Unit>?>(null)

    override fun availability(): Flow<Response<VoiceAvailability>> =
        availabilityState.filterNotNull().map { Response.Success(it) }

    override suspend fun refreshAvailability(): Response<Unit> {
        val availability = http.info(baseUrl())
        availabilityState.update { availability }
        return Response.Success(Unit)
    }

    override fun recognize(request: VoiceRequest): Flow<Response<VoiceEvent>> = channelFlow<Response<VoiceEvent>> {
        val stop = CompletableDeferred<Unit>()
        stopSignal.update { stop }
        val url = baseUrl()
        val sessionId = newSessionId()
        val final = phrase.run(devVoiceWsUrl(url), sessionId, request, stop) { send(Response.Success(it)) }
        val cleaned = final.text.takeIf { it.isNotBlank() }?.let { text ->
            send(Response.Success(VoiceEvent.Processing))
            http.interpret(url, sessionId, request.conversationId, text, request.language)
        }
        send(Response.Success(VoiceEvent.Final(final.text, final.endReason, cleaned ?: final.text)))
    }.catch { emit(Response.Error(it)) }

    override suspend fun stop(): Response<Unit> {
        stopSignal.value?.complete(Unit)
        return Response.Success(Unit)
    }
}
