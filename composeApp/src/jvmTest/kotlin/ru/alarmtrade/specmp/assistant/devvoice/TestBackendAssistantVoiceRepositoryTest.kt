package ru.alarmtrade.specmp.assistant.devvoice

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.AssistantVoiceException
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEndReason
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceLimits
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceRequest
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason

@OptIn(ExperimentalCoroutinesApi::class)
class TestBackendAssistantVoiceRepositoryTest {

    private val socket = FakeSocket()
    private val microphone = FakeMicrophone()
    private val requests = mutableListOf<HttpRequestData>()
    private var http: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { respondJson(CLEANED) }
    private var openFailure: AssistantVoiceException? = null
    private val opened = mutableListOf<String>()

    private val client = HttpClient(
        MockEngine { request ->
            requests += request
            http(request)
        },
    )
    private val repository = TestBackendAssistantVoiceRepository(
        http = DevVoiceHttp(client),
        phrase = DevVoicePhrase(
            sockets = { url ->
                opened += url
                openFailure?.let { throw it }
                socket
            },
            microphone = microphone,
        ),
        baseUrl = { "http://localhost:8085" },
        newSessionId = { "session-1" },
    )

    private fun TestScope.phrase(
        request: VoiceRequest = VoiceRequest("ru", "conversation-1"),
    ): Pair<MutableList<Response<VoiceEvent>>, Job> {
        val items = mutableListOf<Response<VoiceEvent>>()
        val job = launch(UnconfinedTestDispatcher(testScheduler), CoroutineStart.UNDISPATCHED) {
            repository.recognize(request).toList(items)
        }
        runCurrent()
        return items to job
    }

    private val List<Response<VoiceEvent>>.events get() = map { assertIs<Response.Success<VoiceEvent>>(it).value }

    private fun List<Response<VoiceEvent>>.failure(): VoiceFailure =
        assertIs<AssistantVoiceException>(assertIs<Response.Error>(last()).exception).failure

    @Test
    fun phraseStreamsTextAndEndsWithCleanedFinal() = runTest {
        val (items, job) = phrase()

        assertEquals(listOf("ws://localhost:8085/api/voice/ws/transcribe"), opened)
        val start = Json.parseToJsonElement(socket.texts.first()).jsonObject
        assertEquals("start", start["type"]?.jsonPrimitive?.content)
        assertEquals("session-1", start["session_id"]?.jsonPrimitive?.content)
        assertEquals("conversation-1", start["conversation_id"]?.jsonPrimitive?.content)
        assertTrue(microphone.active)

        microphone.frames.send(ByteArray(DEV_VOICE_FRAME_BYTES))
        socket.server("""{"type":"ready","session_id":"session-1","protocol":1,"last_seq":0}""")
        socket.server("""{"type":"speech","state":"started"}""")
        socket.server("""{"type":"partial","rev":1,"text":"ну покажи","stable_chars":3}""")
        socket.server("""{"type":"partial","rev":1,"text":"устаревший","stable_chars":0}""")
        socket.server("""{"type":"speech","state":"stopped"}""")
        socket.server("""{"type":"final","text":"ну покажи время","end_reason":"silence"}""")
        job.join()

        assertEquals(
            listOf(
                VoiceEvent.Level(0f),
                VoiceEvent.Listening,
                VoiceEvent.Speech(active = true),
                VoiceEvent.Partial("ну покажи", 3),
                VoiceEvent.Speech(active = false),
                VoiceEvent.Processing,
                VoiceEvent.Final("ну покажи время", VoiceEndReason.SILENCE, cleaned = "Покажи время"),
            ),
            items.events,
        )
        assertEquals(1, socket.frames.size)
        assertEquals(listOf(0, 0, 0, 1), socket.frames.single().take(4).map { it.toInt() })
        assertFalse(microphone.active)
        assertTrue(socket.closed)
        val interpret = Json.parseToJsonElement((requests.single().body as TextContent).text).jsonObject
        assertEquals("ну покажи время", interpret["text"]?.jsonPrimitive?.content)
        assertEquals("session-1", interpret["session_id"]?.jsonPrimitive?.content)
        assertEquals("/api/Voice/Interpret", requests.single().url.encodedPath)
    }

    @Test
    fun failedCleanupFallsBackToTheRawText() = runTest {
        http = { respondError(HttpStatusCode.InternalServerError, """{"code":"internal"}""") }
        val (items, job) = phrase()

        socket.server("""{"type":"ready"}""")
        socket.server("""{"type":"final","text":"ну покажи","end_reason":"client_stop"}""")
        job.join()

        assertEquals(
            listOf(
                VoiceEvent.Processing,
                VoiceEvent.Final("ну покажи", VoiceEndReason.CLIENT_STOP, cleaned = "ну покажи"),
            ),
            items.events.takeLast(2),
        )
    }

    @Test
    fun unreachableCleanupFallsBackToTheRawText() = runTest {
        http = { throw IOException("refused") }
        val (items, job) = phrase()

        socket.server("""{"type":"final","text":"покажи","end_reason":"silence"}""")
        job.join()

        assertEquals(VoiceEvent.Final("покажи", VoiceEndReason.SILENCE, cleaned = "покажи"), items.events.last())
    }

    @Test
    fun emptyFinalSkipsCleanup() = runTest {
        val (items, job) = phrase()

        socket.server("""{"type":"ready"}""")
        socket.server("""{"type":"final","text":"","end_reason":"no_speech"}""")
        job.join()

        assertEquals(VoiceEvent.Final("", VoiceEndReason.NO_SPEECH, cleaned = ""), items.events.last())
        assertFalse(VoiceEvent.Processing in items.events)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun stopSendsRecordedFramesThenStopAndWaitsForFinal() = runTest {
        val (items, job) = phrase()
        socket.server("""{"type":"ready"}""")
        microphone.frames.send(ByteArray(DEV_VOICE_FRAME_BYTES))
        microphone.frames.send(ByteArray(DEV_VOICE_FRAME_BYTES))

        repository.stop()
        runCurrent()

        assertFalse(microphone.active)
        assertEquals(2, socket.frames.size)
        assertEquals(DevVoiceProtocol.stop, socket.texts.last())
        socket.server("""{"type":"final","text":"готово","end_reason":"client_stop"}""")
        job.join()
        assertIs<VoiceEvent.Final>(items.events.last())
    }

    @Test
    fun noFinalAfterStopIsTimeoutWithPing() = runTest {
        val (items, job) = phrase()
        socket.server("""{"type":"ready"}""")

        repository.stop()
        runCurrent()
        advanceTimeBy(4.seconds + 1.seconds / 10)
        assertEquals(DevVoiceProtocol.ping, socket.texts.last())
        advanceTimeBy(1.seconds)
        job.join()

        assertEquals(VoiceFailure.TIMEOUT, items.failure())
        assertFalse(microphone.active)
        assertTrue(socket.closed)
    }

    @Test
    fun noReadyInThreeSecondsIsTimeout() = runTest {
        val (items, job) = phrase()

        advanceTimeBy(3.seconds + 1.seconds / 10)
        job.join()

        assertEquals(VoiceFailure.TIMEOUT, items.failure())
        assertFalse(microphone.active)
    }

    @Test
    fun serverErrorBecomesPortFailure() = runTest {
        val (items, job) = phrase()

        socket.server("""{"type":"error","code":"overloaded","retry_after_ms":7000}""")
        job.join()

        val error = assertIs<AssistantVoiceException>(assertIs<Response.Error>(items.last()).exception)
        assertEquals(VoiceFailure.OVERLOADED, error.failure)
        assertEquals(7.seconds, error.retryAfter)
        assertFalse(microphone.active)
    }

    @Test
    fun droppedConnectionIsConnectionLost() = runTest {
        val (items, job) = phrase()

        socket.serverMessages.close()
        job.join()

        assertEquals(VoiceFailure.CONNECTION_LOST, items.failure())
    }

    @Test
    fun rejectedHandshakeKeepsItsFailure() = runTest {
        openFailure = AssistantVoiceException(VoiceFailure.UNAVAILABLE)
        val (items, job) = phrase()
        job.join()

        assertEquals(VoiceFailure.UNAVAILABLE, items.failure())
        assertFalse(microphone.active)
    }

    @Test
    fun busyMicrophoneIsMicrophoneBusy() = runTest {
        microphone.failure = AssistantVoiceException(VoiceFailure.MICROPHONE_BUSY)
        val (items, job) = phrase()
        job.join()

        assertEquals(VoiceFailure.MICROPHONE_BUSY, items.failure())
    }

    @Test
    fun cancellingTheSubscriptionCancelsOnServerAndClosesMicrophone() = runTest {
        val (_, job) = phrase()
        socket.server("""{"type":"ready"}""")

        job.cancel()
        runCurrent()

        assertEquals(DevVoiceProtocol.cancel, socket.texts.last())
        assertTrue(socket.closed)
        assertFalse(microphone.active)
    }

    @Test
    fun availabilityComesFromInfo() = runTest {
        http = { respondJson("""{"status":"ok","limits":{"max_utterance_ms":30000}}""") }
        repository.refreshAvailability()
        assertEquals(
            VoiceAvailability.Available(VoiceLimits(maxUtterance = 30.seconds)),
            assertIs<Response.Success<VoiceAvailability>>(repository.availability().first()).value,
        )
        assertEquals("/api/Voice/Info", requests.last().url.encodedPath)

        http = {
            respond(
                """{"code":"unavailable","retry_after_ms":60000}""",
                HttpStatusCode.ServiceUnavailable,
                headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        repository.refreshAvailability()
        assertEquals(
            VoiceAvailability.Unavailable(VoiceUnavailableReason.SERVICE_DOWN, 60.seconds),
            assertIs<Response.Success<VoiceAvailability>>(repository.availability().first()).value,
        )

        http = { throw IOException("refused") }
        repository.refreshAvailability()
        assertEquals(
            VoiceAvailability.Unavailable(VoiceUnavailableReason.NO_NETWORK),
            assertIs<Response.Success<VoiceAvailability>>(repository.availability().first()).value,
        )
    }

    private fun MockRequestHandleScope.respondJson(body: String) =
        respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))

    private class FakeSocket : DevVoiceSocket {
        val serverMessages = Channel<String>(Channel.UNLIMITED)
        override val incoming get() = serverMessages
        val texts = mutableListOf<String>()
        val frames = mutableListOf<ByteArray>()
        var closed = false

        fun server(text: String) {
            serverMessages.trySend(text)
        }

        override suspend fun sendText(text: String) {
            texts += text
        }

        override suspend fun sendBinary(bytes: ByteArray) {
            frames += bytes
        }

        override suspend fun close() {
            closed = true
        }
    }

    private class FakeMicrophone : DevVoiceMicrophone {
        val frames = Channel<ByteArray>(Channel.UNLIMITED)
        var failure: AssistantVoiceException? = null
        var active = false

        override fun frames(): Flow<ByteArray> = frames.receiveAsFlow()
            .onStart {
                failure?.let { throw it }
                active = true
            }
            .onCompletion { active = false }
    }

    private companion object {
        const val CLEANED = """{"raw_text":"ну покажи время","cleaned_text":"Покажи время","processed_by":"model"}"""
    }
}
