package ru.alarmtrade.specmp.assistant.devvoice

import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.http.takeFrom
import io.ktor.websocket.Frame
import io.ktor.websocket.close
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.AssistantVoiceException
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure

private const val CLOSE_TIMEOUT_MS = 1_000L

/** Соединение `ws/transcribe`: текстовые сообщения сервера и отправка; обрыв закрывает [incoming] отказом. */
internal interface DevVoiceSocket {
    val incoming: ReceiveChannel<String>

    suspend fun sendText(text: String)

    suspend fun sendBinary(bytes: ByteArray)

    suspend fun close()
}

internal fun interface DevVoiceSocketFactory {
    /** Бросает `AssistantVoiceException`: отказ рукопожатия по коду HTTP или обрыв связи. */
    suspend fun open(url: String): DevVoiceSocket
}

internal class KtorDevVoiceSocketFactory(private val client: HttpClient) : DevVoiceSocketFactory {

    override suspend fun open(url: String): DevVoiceSocket {
        val session = try {
            client.webSocketSession { this.url.takeFrom(url) }
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            throw devVoiceHandshakeFailure(e)
        }
        val incoming = Channel<String>(Channel.UNLIMITED)
        session.launch {
            for (frame in session.incoming) {
                if (frame is Frame.Text) incoming.send(frame.readText())
            }
        }.invokeOnCompletion { cause ->
            // Ktor завершает оборванный сокет CancellationException: читателю нужен обычный обрыв связи.
            incoming.close(cause?.let { AssistantVoiceException(VoiceFailure.CONNECTION_LOST, cause = it) })
        }
        return KtorDevVoiceSocket(session, incoming)
    }
}

private class KtorDevVoiceSocket(
    private val session: DefaultClientWebSocketSession,
    override val incoming: ReceiveChannel<String>,
) : DevVoiceSocket {

    override suspend fun sendText(text: String) {
        session.send(Frame.Text(text))
    }

    override suspend fun sendBinary(bytes: ByteArray) {
        session.send(Frame.Binary(true, bytes))
    }

    override suspend fun close() {
        withTimeoutOrNull(CLOSE_TIMEOUT_MS) { session.close() }
        session.cancel()
    }
}
