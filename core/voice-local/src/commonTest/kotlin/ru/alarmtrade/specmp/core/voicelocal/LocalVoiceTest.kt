package ru.alarmtrade.specmp.core.voicelocal

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.specmp.core.voice.RecognitionEvent
import ru.alarmtrade.specmp.core.voice.RecognitionFailure
import ru.alarmtrade.specmp.core.voice.RecognitionMode
import ru.alarmtrade.specmp.core.voice.RecognitionState
import ru.alarmtrade.specmp.core.voice.SpeechResult
import ru.alarmtrade.specmp.core.voice.SpeechState
import ru.alarmtrade.specmp.core.voice.SpeechVoice

class LocalVoiceTest {
    private val platform = FakePlatform()
    private val runtime = VoiceRuntime(platform)
    private val speaker = LocalSynthesizer(runtime.synthesis)
    private val recognizer = LocalRecognizer(runtime.recognition)

    @Test
    fun missingPlatformIsSafe() = runTest {
        val missing = VoiceRuntime(null)
        val output = LocalSynthesizer(missing.synthesis)
        val input = LocalRecognizer(missing.recognition)
        assertEquals(SpeechState.UNAVAILABLE, output.state.value)
        assertEquals(SpeechResult.UNAVAILABLE, output.speak("нет"))
        assertEquals(RecognitionState.UNAVAILABLE, input.state.value)
        assertEquals(RecognitionEvent.Error(RecognitionFailure.UNAVAILABLE), input.recognize().first())
    }

    @Test
    fun voicesAndPreloadAreIndependent() = runTest {
        assertEquals(SpeechResult.INVALID_INPUT, speaker.speak("   "))
        assertEquals(SpeechResult.COMPLETED, speaker.preload())
        assertFalse(platform.input.loaded)
        assertEquals(SpeechResult.COMPLETED, recognizer.preload())
        assertEquals(SpeechResult.COMPLETED, speaker.speak("один", SpeechVoice.FEMALE))
        assertEquals(SpeechResult.COMPLETED, speaker.speak("два"))
        assertEquals(listOf(SpeechVoice.FEMALE, SpeechVoice.MALE), platform.output.voices)
        speaker.unload()
        assertFalse(platform.output.loaded)
        assertTrue(platform.input.loaded)
    }

    @Test
    fun callerCanOnlyCancelItsOwnPlayback() = runTest {
        platform.output.wait = true
        val playback = async(start = CoroutineStart.UNDISPATCHED) { speaker.speak("текст") }
        val other = LocalSynthesizer(runtime.synthesis)
        assertEquals(SpeechState.PLAYING, speaker.state.value)
        assertEquals(SpeechResult.BUSY, other.speak("занято"))
        assertEquals(RecognitionEvent.Error(RecognitionFailure.BUSY), recognizer.recognize().first())
        other.stop()
        other.unload()
        assertTrue(playback.isActive)
        speaker.stop()
        assertEquals(SpeechResult.CANCELLED, playback.await())
        assertEquals(SpeechState.IDLE, speaker.state.value)
        assertEquals(SpeechResult.COMPLETED, recognizer.preload())
    }

    @Test
    fun closingCollectorReleasesMicBeforeReply() = runTest {
        val events = recognizer.recognize(RecognitionMode.SINGLE, previewAfterMs = 100).toList()
        assertTrue(events.contains(RecognitionEvent.Preview("предпросмотр")))
        assertEquals("текст", assertIs<RecognitionEvent.Final>(events.last()).text)
        assertFalse(platform.input.listening)
        assertEquals(RecognitionState.IDLE, recognizer.state.value)
        assertEquals(SpeechResult.COMPLETED, speaker.speak("ответ"))
    }

    @Test
    fun continuousListenerDecodesCurrentPhraseBeforeNextPulse() = runTest {
        val event = recognizer.recognize(RecognitionMode.CONTINUOUS).first { it is RecognitionEvent.Final }
        assertEquals("предпросмотр", assertIs<RecognitionEvent.Final>(event).text)
        assertFalse(platform.input.listening)
        assertEquals(RecognitionState.IDLE, recognizer.state.value)
    }

    @Test
    fun manualStopReturnsAudioAndCancelDiscardsIt() = runTest {
        val events = mutableListOf<RecognitionEvent>()
        recognizer.recognize(RecognitionMode.MANUAL).collect {
            if (it is RecognitionEvent.Listening) recognizer.stop()
            events.add(it)
        }
        assertEquals("аудио", assertIs<RecognitionEvent.Final>(events.last()).text)
        assertEquals(1, platform.input.transcriptions)
        val recording =
            async(start = CoroutineStart.UNDISPATCHED) { recognizer.recognize(RecognitionMode.MANUAL).last() }
        recognizer.cancel()
        assertEquals(RecognitionEvent.Error(RecognitionFailure.CANCELLED), recording.await())
        assertEquals(1, platform.input.transcriptions)
    }

    @Test
    fun backgroundUnloadsBothModelsAndExternalCancellationPropagates() = runTest {
        speaker.preload()
        recognizer.preload()
        val recording = launch(start = CoroutineStart.UNDISPATCHED) {
            recognizer.recognize(RecognitionMode.CONTINUOUS).collect()
        }
        runtime.unload()
        recording.join()
        assertFalse(platform.input.loaded)
        assertFalse(platform.output.loaded)
        assertFalse(platform.input.listening)
        platform.output.wait = true
        val playback = launch(start = CoroutineStart.UNDISPATCHED) { speaker.speak("фраза") }
        playback.cancelAndJoin()
        assertTrue(playback.isCancelled)
        assertEquals(SpeechState.IDLE, speaker.state.value)
    }

    @Test
    fun pcmAndManualCaptureDoNotRequireEndpointDetection() = runTest {
        platform.input.detection = false
        assertEquals(RecognitionEvent.Error(RecognitionFailure.UNAVAILABLE), recognizer.recognize().first())
        assertEquals(RecognitionEvent.Error(RecognitionFailure.INVALID_AUDIO), recognizer.transcribe(byteArrayOf(1)))
        assertEquals(RecognitionEvent.Error(RecognitionFailure.INVALID_AUDIO), recognizer.transcribe(ByteArray(800002)))
        assertEquals("аудио", assertIs<RecognitionEvent.Final>(recognizer.transcribe(ByteArray(640))).text)
        assertFalse(platform.input.listening)
    }

    private class FakePlatform : LocalVoicePlatform() {
        override val input = Input()
        override val output = Output()
    }

    private open class Model : VoiceModel {
        override val available = true
        var loaded = false
        override suspend fun prepare() {
            loaded = true
        }

        override fun unload() {
            loaded = false
        }
    }

    private class Output :
        Model(),
        VoiceOutput {
        val voices = mutableListOf<SpeechVoice>()
        var wait = false

        override suspend fun play(text: String, voice: SpeechVoice, started: () -> Unit) {
            voices.add(voice)
            started()
            if (wait) awaitCancellation()
        }
    }

    private class Input :
        Model(),
        VoiceInput {
        override var detection = true
        var listening = false
        var transcriptions = 0
        private var decodes = 0

        override suspend fun record(keepRecording: suspend (Long) -> Boolean): ByteArray {
            if (keepRecording(20)) awaitCancellation()
            return ByteArray(640)
        }

        override suspend fun transcribe(pcm: ByteArray): String {
            transcriptions++
            return "аудио"
        }

        override fun pulses(): Flow<Pulse> = flow {
            listening = true
            try {
                emit(Pulse.SPEAKING)
                emit(Pulse.COMPLETE)
                awaitCancellation()
            } finally {
                listening = false
            }
        }

        override suspend fun decode(): String = if (decodes++ == 0) "предпросмотр" else "текст"
    }
}
