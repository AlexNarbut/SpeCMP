package ru.alarmtrade.specmp.assistant.devvoice

import kotlin.time.Duration.Companion.milliseconds
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.AssistantVoiceException
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEndReason
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceLimits
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason

internal const val DEV_VOICE_PROTOCOL = 1
internal const val DEV_VOICE_SAMPLE_RATE = 16_000
internal const val DEV_VOICE_FRAME_MS = 20
internal const val DEV_VOICE_FRAME_BYTES = DEV_VOICE_SAMPLE_RATE / 1000 * DEV_VOICE_FRAME_MS * 2
internal const val DEV_VOICE_INFO_PATH = "/api/Voice/Info"
internal const val DEV_VOICE_INTERPRET_PATH = "/api/Voice/Interpret"
internal const val DEV_VOICE_TRANSCRIBE_PATH = "/api/voice/ws/transcribe"

private const val OVERLOADED_PAUSE_MS = 3_000L
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val HTTP_SERVICE_UNAVAILABLE = 503
private const val AUDIO_HEADER_BYTES = 4
private val HANDSHAKE_STATUS = Regex("""but was '?(\d{3})""")

/** Сообщения сервера `ws/transcribe` (контракт «Ассистента 2.0», метод 3); неизвестные типы отбрасываются. */
internal sealed interface DevVoiceServerMessage {
    data object Ready : DevVoiceServerMessage

    data class Speech(val started: Boolean) : DevVoiceServerMessage

    data class Partial(val revision: Int, val text: String, val stableChars: Int) : DevVoiceServerMessage

    data class Final(val text: String, val endReason: VoiceEndReason) : DevVoiceServerMessage

    data class Error(val code: String, val retryAfterMs: Long?) : DevVoiceServerMessage

    data object Pong : DevVoiceServerMessage
}

internal object DevVoiceProtocol {
    private val json = Json { ignoreUnknownKeys = true }

    val stop: String = command("stop")
    val cancel: String = command("cancel")
    val ping: String = command("ping")

    fun start(sessionId: String, conversationId: String?, language: String): String = buildJsonObject {
        put("type", "start")
        put("protocol", DEV_VOICE_PROTOCOL)
        put("session_id", sessionId)
        conversationId?.let { put("conversation_id", it) }
        put("lang", language)
        putJsonObject("audio") {
            put("codec", "pcm_s16le")
            put("sample_rate", DEV_VOICE_SAMPLE_RATE)
            put("channels", 1)
            put("frame_ms", DEV_VOICE_FRAME_MS)
        }
        put("trigger", "button")
    }.toString()

    fun interpret(sessionId: String, conversationId: String?, text: String, language: String): String =
        buildJsonObject {
            put("session_id", sessionId)
            conversationId?.let { put("conversation_id", it) }
            put("text", text)
            put("lang", language)
            put("expect", "command")
        }.toString()

    fun decodeServerMessage(text: String): DevVoiceServerMessage? = decodeOrNull(text) { body ->
        when (body.string("type")) {
            "ready" -> DevVoiceServerMessage.Ready

            "speech" -> DevVoiceServerMessage.Speech(started = body.string("state") == "started")

            "partial" -> {
                val value = body.string("text").orEmpty()
                DevVoiceServerMessage.Partial(
                    revision = body.getValue("rev").jsonPrimitive.int,
                    text = value,
                    stableChars = (body["stable_chars"]?.jsonPrimitive?.intOrNull ?: 0).coerceIn(0, value.length),
                )
            }

            "final" -> DevVoiceServerMessage.Final(
                text = body.string("text").orEmpty(),
                endReason = devVoiceEndReasonOf(body.string("end_reason")),
            )

            "error" -> body.toError()

            "pong" -> DevVoiceServerMessage.Pong

            else -> null
        }
    }

    /** Ответ `Info` 200: `ok` и `degraded` — голос работает (без понимания команд), иначе выключен. */
    fun decodeInfo(text: String): VoiceAvailability? = decodeOrNull(text) { body ->
        when (body.string("status")) {
            "ok", "degraded" -> VoiceAvailability.Available(
                (body["limits"] as? JsonObject)?.toLimits() ?: VoiceLimits(),
            )

            else -> VoiceAvailability.Unavailable(VoiceUnavailableReason.SERVICE_DOWN)
        }
    }

    fun decodeError(text: String): DevVoiceServerMessage.Error? = decodeOrNull(text) { it.toError() }

    fun decodeCleanedText(text: String): String? = decodeOrNull(text) { it.string("cleaned_text") }

    fun audioFrame(seq: Int, pcm: ByteArray): ByteArray {
        val frame = ByteArray(AUDIO_HEADER_BYTES + pcm.size)
        for (index in 0 until AUDIO_HEADER_BYTES) {
            frame[index] = (seq ushr (Byte.SIZE_BITS * (AUDIO_HEADER_BYTES - 1 - index))).toByte()
        }
        pcm.copyInto(frame, AUDIO_HEADER_BYTES)
        return frame
    }

    private fun command(type: String): String = buildJsonObject { put("type", type) }.toString()

    @Suppress("SwallowedException")
    private inline fun <T> decodeOrNull(text: String, block: (JsonObject) -> T?): T? = try {
        block(json.parseToJsonElement(text).jsonObject)
    } catch (e: SerializationException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    } catch (e: NoSuchElementException) {
        null
    }

    private fun JsonObject.string(key: String): String? = get(key)?.jsonPrimitive?.contentOrNull

    private fun JsonObject.toError(): DevVoiceServerMessage.Error? = string("code")?.let { code ->
        DevVoiceServerMessage.Error(code, get("retry_after_ms")?.jsonPrimitive?.longOrNull)
    }

    private fun JsonObject.toLimits(): VoiceLimits {
        val defaults = VoiceLimits()
        fun duration(key: String, default: kotlin.time.Duration) =
            get(key)?.jsonPrimitive?.long?.milliseconds ?: default
        return VoiceLimits(
            maxUtterance = duration("max_utterance_ms", defaults.maxUtterance),
            silenceEnd = duration("silence_end_ms", defaults.silenceEnd),
            noSpeech = duration("no_speech_ms", defaults.noSpeech),
        )
    }
}

/** Коды ошибок контракта — в отказы порта так же, как адаптер SDK (`AssistantVoiceMappers.kt`). */
internal fun DevVoiceServerMessage.Error.toException(): AssistantVoiceException = when (code) {
    "overloaded" -> AssistantVoiceException(VoiceFailure.OVERLOADED, (retryAfterMs ?: OVERLOADED_PAUSE_MS).milliseconds)
    "unavailable" -> AssistantVoiceException(VoiceFailure.UNAVAILABLE, retryAfterMs?.milliseconds)
    "asr_failed" -> AssistantVoiceException(VoiceFailure.NOT_RECOGNIZED)
    else -> AssistantVoiceException(VoiceFailure.OTHER)
}

internal fun devVoiceFailureOfHttpStatus(status: Int): AssistantVoiceException = when (status) {
    HTTP_TOO_MANY_REQUESTS -> AssistantVoiceException(VoiceFailure.OVERLOADED, OVERLOADED_PAUSE_MS.milliseconds)
    HTTP_SERVICE_UNAVAILABLE -> AssistantVoiceException(VoiceFailure.UNAVAILABLE)
    else -> AssistantVoiceException(VoiceFailure.OTHER)
}

/** Отказ рукопожатия движок сообщает только текстом («…expected 101 but was 503»); кода нет — обрыв связи. */
internal fun devVoiceHandshakeFailure(error: Throwable): AssistantVoiceException {
    val status = generateSequence(error) { it.cause }
        .firstNotNullOfOrNull { cause -> cause.message?.let { HANDSHAKE_STATUS.find(it) } }
        ?.groupValues?.get(1)?.toIntOrNull()
    return if (status ==
        null
    ) {
        AssistantVoiceException(VoiceFailure.CONNECTION_LOST)
    } else {
        devVoiceFailureOfHttpStatus(status)
    }
}

/** Неизвестный `end_reason` и `semantic` — обычный конец фразы, как у адаптера SDK. */
internal fun devVoiceEndReasonOf(value: String?): VoiceEndReason = when (value) {
    "client_stop" -> VoiceEndReason.CLIENT_STOP
    "no_speech" -> VoiceEndReason.NO_SPEECH
    "max_duration" -> VoiceEndReason.MAX_DURATION
    "server_shutdown" -> VoiceEndReason.SERVER_SHUTDOWN
    else -> VoiceEndReason.SILENCE
}

internal fun devVoiceWsUrl(baseUrl: String): String {
    val base = baseUrl.trim().trimEnd('/')
    val wsBase = when {
        base.startsWith("https://") -> "wss://" + base.removePrefix("https://")
        base.startsWith("http://") -> "ws://" + base.removePrefix("http://")
        else -> base
    }
    return wsBase + DEV_VOICE_TRANSCRIBE_PATH
}

internal fun devVoiceHttpUrl(baseUrl: String, path: String): String = baseUrl.trim().trimEnd('/') + path
