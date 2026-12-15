package ru.alarmtrade.specmp.core.speech

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import ru.alarmtrade.specmp.core.voice.SpeechResult
import ru.alarmtrade.specmp.core.voice.SpeechState
import ru.alarmtrade.specmp.core.voice.SpeechSynthesizer

internal class LocalSpeechEngine(private val synthesizer: SpeechSynthesizer, private val fallback: SpeechEngine) :
    SpeechEngine {
    private val installed = synthesizer.state.value != SpeechState.UNAVAILABLE

    override val availability: StateFlow<SpeechAvailability> =
        if (installed) MutableStateFlow(SpeechAvailability.Ready) else fallback.availability

    override fun prepare() {
        if (!installed) fallback.prepare()
    }

    override suspend fun speak(text: String) {
        if (!installed) {
            fallback.speak(text)
            return
        }
        var started = false
        val result = synthesizer.speak(text) { started = true }
        // Never repeat a partially played phrase or play over another owner's microphone.
        if (!started && (result == SpeechResult.UNAVAILABLE || result == SpeechResult.FAILED)) {
            fallback.prepare()
            fallback.speak(text)
        }
    }

    override fun release() = fallback.release()

    override fun reset() {
        synthesizer.unload()
        fallback.reset()
    }

    override fun openVoiceInstall() = fallback.openVoiceInstall()
}
