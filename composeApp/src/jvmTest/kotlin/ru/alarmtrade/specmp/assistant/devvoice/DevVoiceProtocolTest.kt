package ru.alarmtrade.specmp.assistant.devvoice

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEndReason
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceLimits
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason

class DevVoiceProtocolTest {

    @Test
    fun startCarriesSessionLanguageAndAudioFormat() {
        val start = Json.parseToJsonElement(DevVoiceProtocol.start("s-1", "c-1", "ru")).jsonObject

        assertEquals("start", start.string("type"))
        assertEquals(JsonPrimitive(1), start["protocol"])
        assertEquals("s-1", start.string("session_id"))
        assertEquals("c-1", start.string("conversation_id"))
        assertEquals("ru", start.string("lang"))
        assertEquals("button", start.string("trigger"))
        val audio = start.getValue("audio").jsonObject
        assertEquals("pcm_s16le", audio.string("codec"))
        assertEquals(JsonPrimitive(16_000), audio["sample_rate"])
        assertEquals(JsonPrimitive(1), audio["channels"])
        assertEquals(JsonPrimitive(20), audio["frame_ms"])
    }

    @Test
    fun startWithoutConversationOmitsTheField() {
        val start = Json.parseToJsonElement(DevVoiceProtocol.start("s-1", null, "en")).jsonObject

        assertNull(start["conversation_id"])
    }

    @Test
    fun controlMessagesAreTypedObjects() {
        assertEquals("""{"type":"stop"}""", DevVoiceProtocol.stop)
        assertEquals("""{"type":"cancel"}""", DevVoiceProtocol.cancel)
        assertEquals("""{"type":"ping"}""", DevVoiceProtocol.ping)
    }

    @Test
    fun audioFrameStartsWithBigEndianSequence() {
        val frame = DevVoiceProtocol.audioFrame(0x01020304, byteArrayOf(9, 8))

        assertContentEquals(byteArrayOf(1, 2, 3, 4, 9, 8), frame)
    }

    @Test
    fun interpretAsksForCleanupOfTheRawText() {
        val body = Json.parseToJsonElement(DevVoiceProtocol.interpret("s-1", "c-1", "ну покажи", "ru")).jsonObject

        assertEquals("ну покажи", body.string("text"))
        assertEquals("s-1", body.string("session_id"))
        assertEquals("c-1", body.string("conversation_id"))
        assertEquals("ru", body.string("lang"))
        assertEquals("command", body.string("expect"))
    }

    @Test
    fun serverMessagesAreDecoded() {
        assertEquals(
            DevVoiceServerMessage.Ready,
            DevVoiceProtocol.decodeServerMessage("""{"type":"ready","session_id":"s","protocol":1,"last_seq":0}"""),
        )
        assertEquals(
            DevVoiceServerMessage.Speech(started = true),
            DevVoiceProtocol.decodeServerMessage("""{"type":"speech","state":"started"}"""),
        )
        assertEquals(
            DevVoiceServerMessage.Partial(2, "покажи время", 7),
            DevVoiceProtocol.decodeServerMessage(
                """{"type":"partial","rev":2,"text":"покажи время","stable_chars":7}""",
            ),
        )
        assertEquals(
            DevVoiceServerMessage.Final("Покажи время.", VoiceEndReason.CLIENT_STOP),
            DevVoiceProtocol.decodeServerMessage(
                """{"type":"final","text":"Покажи время.","lang":"ru","end_reason":"client_stop","audio_ms":2840}""",
            ),
        )
        assertEquals(
            DevVoiceServerMessage.Error("overloaded", 1500),
            DevVoiceProtocol.decodeServerMessage("""{"type":"error","code":"overloaded","retry_after_ms":1500}"""),
        )
        assertEquals(DevVoiceServerMessage.Pong, DevVoiceProtocol.decodeServerMessage("""{"type":"pong"}"""))
    }

    @Test
    fun stableCharsAreClampedAndOptional() {
        assertEquals(
            DevVoiceServerMessage.Partial(1, "да", 2),
            DevVoiceProtocol.decodeServerMessage("""{"type":"partial","rev":1,"text":"да","stable_chars":9}"""),
        )
        assertEquals(
            DevVoiceServerMessage.Partial(1, "да", 0),
            DevVoiceProtocol.decodeServerMessage("""{"type":"partial","rev":1,"text":"да"}"""),
        )
    }

    @Test
    fun unknownAndBrokenMessagesAreDropped() {
        assertNull(DevVoiceProtocol.decodeServerMessage("""{"type":"result"}"""))
        assertNull(DevVoiceProtocol.decodeServerMessage("""{"type":"partial","text":"без rev"}"""))
        assertNull(DevVoiceProtocol.decodeServerMessage("not json"))
        assertNull(DevVoiceProtocol.decodeServerMessage("[1,2]"))
    }

    @Test
    fun endReasonsFollowTheSdkAdapter() {
        assertEquals(VoiceEndReason.CLIENT_STOP, devVoiceEndReasonOf("client_stop"))
        assertEquals(VoiceEndReason.SILENCE, devVoiceEndReasonOf("silence"))
        assertEquals(VoiceEndReason.NO_SPEECH, devVoiceEndReasonOf("no_speech"))
        assertEquals(VoiceEndReason.MAX_DURATION, devVoiceEndReasonOf("max_duration"))
        assertEquals(VoiceEndReason.SERVER_SHUTDOWN, devVoiceEndReasonOf("server_shutdown"))
        assertEquals(VoiceEndReason.SILENCE, devVoiceEndReasonOf("semantic"))
        assertEquals(VoiceEndReason.SILENCE, devVoiceEndReasonOf(null))
    }

    @Test
    fun errorCodesFollowTheSdkAdapter() {
        fun failure(code: String, retry: Long? = null) = DevVoiceServerMessage.Error(code, retry).toException()

        assertEquals(VoiceFailure.OVERLOADED, failure("overloaded").failure)
        assertEquals(3.seconds, failure("overloaded").retryAfter)
        assertEquals(1500.milliseconds, failure("overloaded", 1500).retryAfter)
        assertEquals(VoiceFailure.UNAVAILABLE, failure("unavailable").failure)
        assertNull(failure("unavailable").retryAfter)
        assertEquals(60.seconds, failure("unavailable", 60_000).retryAfter)
        assertEquals(VoiceFailure.NOT_RECOGNIZED, failure("asr_failed").failure)
        listOf("unauthorized", "bad_request", "too_large", "busy", "internal", "new_code").forEach {
            assertEquals(VoiceFailure.OTHER, failure(it).failure, it)
        }
    }

    @Test
    fun handshakeStatusBecomesTheSameFailureAsHttp() {
        assertEquals(
            VoiceFailure.OVERLOADED,
            devVoiceHandshakeFailure(IllegalStateException("expected status code 101 but was 429")).failure,
        )
        assertEquals(
            VoiceFailure.UNAVAILABLE,
            devVoiceHandshakeFailure(
                RuntimeException("upgrade", IllegalStateException("Expected HTTP 101 response but was '503 Unavail'")),
            ).failure,
        )
        assertEquals(VoiceFailure.OTHER, devVoiceHandshakeFailure(IllegalStateException("but was 401")).failure)
        assertEquals(VoiceFailure.CONNECTION_LOST, devVoiceHandshakeFailure(IllegalStateException("refused")).failure)
    }

    @Test
    fun infoStatusAndLimits() {
        val ok = DevVoiceProtocol.decodeInfo(
            """{"status":"ok","limits":{"max_utterance_ms":30000,"silence_end_ms":2000,"no_speech_ms":4000}}""",
        )
        assertEquals(VoiceAvailability.Available(VoiceLimits(30.seconds, 2.seconds, 4.seconds)), ok)
        assertEquals(
            VoiceAvailability.Available(VoiceLimits()),
            DevVoiceProtocol.decodeInfo("""{"status":"degraded"}"""),
        )
        assertEquals(
            VoiceAvailability.Unavailable(VoiceUnavailableReason.SERVICE_DOWN),
            DevVoiceProtocol.decodeInfo("""{"status":"unavailable"}"""),
        )
        assertNull(DevVoiceProtocol.decodeInfo("<html>"))
    }

    @Test
    fun urlsAreBuiltFromTheBase() {
        assertEquals("ws://localhost:8085/api/voice/ws/transcribe", devVoiceWsUrl("http://localhost:8085/"))
        assertEquals("wss://voice.example/api/voice/ws/transcribe", devVoiceWsUrl(" https://voice.example "))
        assertEquals(
            "http://10.0.2.2:8085/api/Voice/Info",
            devVoiceHttpUrl("http://10.0.2.2:8085", DEV_VOICE_INFO_PATH),
        )
    }

    @Test
    fun pcmLevelIsRmsOfSixteenBitSamples() {
        assertEquals(0f, devVoicePcmLevel(ByteArray(0)))
        assertEquals(0f, devVoicePcmLevel(ByteArray(DEV_VOICE_FRAME_BYTES)))
        val loud = ByteArray(4).also {
            it[0] = 0x00
            it[1] = 0x40
            it[2] = 0x00
            it[3] = 0xC0.toByte()
        }
        assertEquals(0.5f, devVoicePcmLevel(loud))
    }

    private fun kotlinx.serialization.json.JsonObject.string(key: String) = (get(key) as? JsonPrimitive)?.content
}
