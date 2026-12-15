package ru.alarmtrade.specmp.core.speech

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.specmp.core.voice.SpeechResult
import ru.alarmtrade.specmp.core.voice.SpeechState
import ru.alarmtrade.specmp.core.voice.SpeechSynthesizer
import ru.alarmtrade.specmp.core.voice.SpeechVoice

class LocalSpeechEngineTest {
    private val tts = RecordingSynthesizer()
    private val fallback = RecordingSpeechEngine()

    @Test
    fun `local voice is ready without a system voice and the fallback stays cold`() = runTest {
        fallback.availability.value = SpeechAvailability.Unsupported
        val engine = LocalSpeechEngine(tts, fallback)
        engine.prepare()
        assertEquals(SpeechAvailability.Ready, engine.availability.value)
        assertTrue(tts.texts.isEmpty())
        engine.speak("Фраза")
        assertEquals(listOf("Фраза"), tts.texts)
        assertEquals(SpeechVoice.MALE, tts.lastVoice)
        assertEquals(0, fallback.prepares)
        assertTrue(fallback.started.isEmpty())
    }

    @Test
    fun `unavailable local model keeps previous engine and installation status`() = runTest {
        tts.state.value = SpeechState.UNAVAILABLE
        val engine = LocalSpeechEngine(tts, fallback)
        fallback.availability.value = SpeechAvailability.NoVoice(true)
        engine.prepare()
        assertEquals(SpeechAvailability.NoVoice(true), engine.availability.value)
        launch { engine.speak("Текст") }
        runCurrent()
        assertEquals(listOf("Текст"), fallback.started)
        assertTrue(tts.texts.isEmpty())
        fallback.finishCurrent()
    }

    @Test
    fun `failure before playback uses the fallback once`() = runTest {
        tts.result = SpeechResult.FAILED
        val engine = LocalSpeechEngine(tts, fallback)
        launch { engine.speak("Текст") }
        runCurrent()
        assertEquals(listOf("Текст"), fallback.started)
        fallback.finishCurrent()
    }

    @Test
    fun `busy cancelled and partially played phrases never trigger fallback`() = runTest {
        val engine = LocalSpeechEngine(tts, fallback)
        for (result in listOf(SpeechResult.BUSY, SpeechResult.CANCELLED, SpeechResult.FAILED)) {
            tts.result = result
            tts.start = result == SpeechResult.FAILED
            engine.speak("Текст")
        }
        assertTrue(fallback.started.isEmpty())
    }

    @Test
    fun `new step interrupts current local speech and drops queued warnings`() = runTest {
        tts.gate = CompletableDeferred()
        val speaker = QueuedSpeaker(LocalSpeechEngine(tts, fallback), backgroundScope)
        speaker.speak("Шаг")
        speaker.speak("Предупреждение", SpeechMode.QUEUE)
        runCurrent()
        speaker.speak("Тревога")
        runCurrent()
        assertEquals(listOf("Шаг", "Тревога"), tts.texts)
        assertTrue(speaker.speaking.value)
        speaker.stop()
        runCurrent()
        assertEquals(false, speaker.speaking.value)
    }

    private class RecordingSynthesizer : SpeechSynthesizer {
        override val state = MutableStateFlow(SpeechState.IDLE)
        val texts = mutableListOf<String>()
        var lastVoice: SpeechVoice? = null
        var result = SpeechResult.COMPLETED
        var start = false
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun speak(text: String, voice: SpeechVoice, onPlaybackStarted: () -> Unit): SpeechResult {
            texts += text
            lastVoice = voice
            if (start) onPlaybackStarted()
            gate?.await()
            return result
        }

        override suspend fun preload() = SpeechResult.COMPLETED
        override fun stop() = Unit
        override fun unload() = Unit
    }
}
