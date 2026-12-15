package ru.alarmtrade.specmp.assistant.devvoice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import ru.alarmtrade.specmp.assistant.normalizedVoiceLevel
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.AssistantVoiceException
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceRequest

/** Сроки ожидания по контракту: соединение, `ready`, `final` после `stop` (с `ping` посередине). */
internal class DevVoiceTimeouts(
    val connect: Duration = 5.seconds,
    val ready: Duration = 3.seconds,
    val final: Duration = 5.seconds,
    val ping: Duration = 4.seconds,
    val close: Duration = 1.seconds,
)

/**
 * Одна фраза `ws/transcribe`: микрофон пишет сразу, не дожидаясь `ready`; `stop` — досылаем записанное и ждём `final`.
 * Конец — `final` (микрофон и соединение закрыты); сбой — `AssistantVoiceException`; отмена — `cancel` серверу.
 */
internal class DevVoicePhrase(
    private val sockets: DevVoiceSocketFactory,
    private val microphone: DevVoiceMicrophone,
    private val timeouts: DevVoiceTimeouts = DevVoiceTimeouts(),
) {

    suspend fun run(
        url: String,
        sessionId: String,
        request: VoiceRequest,
        stop: Deferred<Unit>,
        emit: suspend (VoiceEvent) -> Unit,
    ): DevVoiceServerMessage.Final {
        var socket: DevVoiceSocket? = null
        try {
            return coroutineScope {
                val frames = Channel<ByteArray>(Channel.UNLIMITED)
                val capture = launch {
                    microphone.frames().collect { frame ->
                        emit(VoiceEvent.Level(normalizedVoiceLevel(devVoicePcmLevel(frame))))
                        frames.send(frame)
                    }
                }
                val opened = withTimeoutOrNull(timeouts.connect) { sockets.open(url) }
                    ?: throw AssistantVoiceException(VoiceFailure.TIMEOUT)
                socket = opened
                opened.sendText(DevVoiceProtocol.start(sessionId, request.conversationId, request.language))
                val readyWatch = launch {
                    delay(timeouts.ready)
                    throw AssistantVoiceException(VoiceFailure.TIMEOUT)
                }
                val sender = launch {
                    var seq = 1
                    for (frame in frames) opened.sendBinary(DevVoiceProtocol.audioFrame(seq++, frame))
                }
                launch {
                    stop.await()
                    capture.cancelAndJoin()
                    frames.close()
                    sender.join()
                    opened.sendText(DevVoiceProtocol.stop)
                    delay(timeouts.ping)
                    opened.sendText(DevVoiceProtocol.ping)
                    delay(timeouts.final - timeouts.ping)
                    throw AssistantVoiceException(VoiceFailure.TIMEOUT)
                }
                val final = receive(opened, readyWatch, emit)
                coroutineContext.cancelChildren()
                final
            }
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            throw e as? AssistantVoiceException ?: AssistantVoiceException(VoiceFailure.CONNECTION_LOST, cause = e)
        } finally {
            // Отменили подписку (а не сбой): серверу — cancel, чтобы он не доводил фразу.
            val cancelled = !currentCoroutineContext().isActive
            withContext(NonCancellable) {
                if (cancelled) withTimeoutOrNull(timeouts.close) { socket?.sendText(DevVoiceProtocol.cancel) }
                withTimeoutOrNull(timeouts.close) { socket?.close() }
            }
        }
    }

    private suspend fun receive(
        socket: DevVoiceSocket,
        readyWatch: Job,
        emit: suspend (VoiceEvent) -> Unit,
    ): DevVoiceServerMessage.Final {
        var ready = false
        var revision = Int.MIN_VALUE
        for (text in socket.incoming) {
            when (val message = DevVoiceProtocol.decodeServerMessage(text)) {
                DevVoiceServerMessage.Ready -> if (!ready) {
                    ready = true
                    readyWatch.cancel()
                    emit(VoiceEvent.Listening)
                }

                is DevVoiceServerMessage.Speech -> if (ready) emit(VoiceEvent.Speech(message.started))

                is DevVoiceServerMessage.Partial -> if (message.revision > revision) {
                    revision = message.revision
                    emit(VoiceEvent.Partial(message.text, message.stableChars))
                }

                is DevVoiceServerMessage.Final -> return message

                is DevVoiceServerMessage.Error -> throw message.toException()

                DevVoiceServerMessage.Pong, null -> Unit
            }
        }
        throw AssistantVoiceException(VoiceFailure.CONNECTION_LOST)
    }
}
