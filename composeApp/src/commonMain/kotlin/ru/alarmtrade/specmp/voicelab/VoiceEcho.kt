package ru.alarmtrade.specmp.voicelab

import kotlinx.coroutines.flow.first
import ru.alarmtrade.specmp.core.voice.RecognitionEvent
import ru.alarmtrade.specmp.core.voice.RecognitionMode
import ru.alarmtrade.specmp.core.voice.SpeechRecognizer

private const val START_TIMEOUT_MS = 8000
private const val PREFIX_CHECK_MS = 1800
private val activation = Regex(
    """^[\s«"“„…—–-]*слушай[\s,.:;!?…—–-]+петрович(?=$|[\s,.:;!?…—–-])[\s,.:;!?…—–-]*""",
    RegexOption.IGNORE_CASE,
)

internal data class EchoPhrase(val text: String, val recognitionMs: Long)

internal fun afterActivation(text: String): String? =
    activation.find(text)?.let { text.substring(it.range.last + 1).trim() }

internal class VoiceEcho(private val input: SpeechRecognizer, private val onPhase: (LabPhase) -> Unit) {
    private var waitingForText = false
    private var quietMs = 0

    suspend fun listen(): EchoPhrase {
        var result: EchoPhrase? = null
        onPhase(LabPhase.WAITING)
        input.recognize(RecognitionMode.CONTINUOUS, PREFIX_CHECK_MS).first { event ->
            when (event) {
                is RecognitionEvent.Speech -> if (event.active) quietMs = 0 else silence(event.durationMs)

                is RecognitionEvent.Preview -> if (!waitingForText && afterActivation(event.text) != null) {
                    onPhase(LabPhase.LISTENING)
                }

                RecognitionEvent.Processing -> if (waitingForText) onPhase(LabPhase.RECOGNITION)

                is RecognitionEvent.Final -> result = complete(event)

                is RecognitionEvent.Error -> error(event.reason)

                is RecognitionEvent.Listening -> Unit
            }
            result != null
        }
        return checkNotNull(result)
    }

    private fun silence(durationMs: Int) {
        if (!waitingForText) return
        quietMs += durationMs
        if (quietMs >= START_TIMEOUT_MS) {
            waitingForText = false
            onPhase(LabPhase.WAITING)
        }
    }

    private fun complete(event: RecognitionEvent.Final): EchoPhrase? {
        quietMs = 0
        val raw = event.text.trim()
        val tail = afterActivation(raw)
        val text = tail ?: raw.takeIf { waitingForText }
        if (!text.isNullOrBlank() && text.any { it.isLetterOrDigit() }) {
            return EchoPhrase(text, event.recognitionMs)
        }
        waitingForText = tail != null
        onPhase(if (waitingForText) LabPhase.LISTENING else LabPhase.WAITING)
        return null
    }
}
