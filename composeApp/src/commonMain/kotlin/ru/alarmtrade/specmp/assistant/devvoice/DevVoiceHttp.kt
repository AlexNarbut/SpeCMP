package ru.alarmtrade.specmp.assistant.devvoice

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason

private const val CONNECT_TIMEOUT_MS = 5_000L
private const val INFO_TIMEOUT_MS = 20_000L
internal const val DEV_VOICE_INTERPRET_TIMEOUT_MS = 5_000L

/**
 * Есть только в отладочной сборке Android и desktop: платформенный модуль Koin кладёт микрофон и HTTP-движок. Нет —
 * прямого клиента тестового бэкенда нет, голос идёт только через SDK.
 */
internal class DevVoiceAccess(val microphone: DevVoiceMicrophone, val engine: HttpClientEngineFactory<*>)

internal fun devVoiceHttpClient(engine: HttpClientEngineFactory<*>): HttpClient = HttpClient(engine) {
    expectSuccess = false
    install(HttpTimeout) { connectTimeoutMillis = CONNECT_TIMEOUT_MS }
    install(WebSockets)
}

/** Методы 1 и 4 контракта без авторизации: локальный сервер её не проверяет. */
internal class DevVoiceHttp(private val client: HttpClient) {

    /** Сбой сети — `NO_NETWORK`; ответ не 200 или непонятный — `SERVICE_DOWN` (со сроком сервера для `unavailable`). */
    suspend fun info(baseUrl: String): VoiceAvailability {
        val response = safeRun {
            val reply = client.get(devVoiceHttpUrl(baseUrl, DEV_VOICE_INFO_PATH)) {
                timeout { requestTimeoutMillis = INFO_TIMEOUT_MS }
            }
            reply.status to reply.bodyAsText()
        }
        val (status, body) = when (response) {
            is Response.Success -> response.value
            is Response.Error -> return VoiceAvailability.Unavailable(VoiceUnavailableReason.NO_NETWORK)
        }
        if (status == HttpStatusCode.OK) {
            return DevVoiceProtocol.decodeInfo(body)
                ?: VoiceAvailability.Unavailable(VoiceUnavailableReason.SERVICE_DOWN)
        }
        val error = DevVoiceProtocol.decodeError(body)?.toException() ?: devVoiceFailureOfHttpStatus(status.value)
        val retryAfter = error.retryAfter.takeIf { error.failure == VoiceFailure.UNAVAILABLE }
        return VoiceAvailability.Unavailable(VoiceUnavailableReason.SERVICE_DOWN, retryAfter)
    }

    /** Очищенный текст фразы; `null` — сервер не ответил как надо, вызывающий берёт сырой текст. */
    suspend fun interpret(
        baseUrl: String,
        sessionId: String,
        conversationId: String?,
        text: String,
        language: String,
    ): String? {
        val response = safeRun {
            val reply = client.post(devVoiceHttpUrl(baseUrl, DEV_VOICE_INTERPRET_PATH)) {
                timeout { requestTimeoutMillis = DEV_VOICE_INTERPRET_TIMEOUT_MS }
                contentType(ContentType.Application.Json)
                setBody(DevVoiceProtocol.interpret(sessionId, conversationId, text, language))
            }
            if (reply.status == HttpStatusCode.OK) DevVoiceProtocol.decodeCleanedText(reply.bodyAsText()) else null
        }
        return (response as? Response.Success)?.value?.takeIf { it.isNotBlank() }
    }
}
