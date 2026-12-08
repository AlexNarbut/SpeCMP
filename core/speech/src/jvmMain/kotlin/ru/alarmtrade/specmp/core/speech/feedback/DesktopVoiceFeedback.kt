package ru.alarmtrade.specmp.core.speech.feedback

import kotlinx.coroutines.CoroutineDispatcher
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.speech.VoiceFeedback
import ru.alarmtrade.specmp.core.speech.VoiceFeedbackCue
import ru.alarmtrade.specmp.core.speech.piper.SourceDataLinePcmPlayer

internal class DesktopVoiceFeedback(io: CoroutineDispatcher) : VoiceFeedback {

    private val player = SourceDataLinePcmPlayer(io)

    override val canVibrate: Boolean = false

    override suspend fun play(cue: VoiceFeedbackCue, sound: Boolean, vibration: Boolean) {
        if (sound) safeRun { player.play(cueSamples(cue), CUE_SAMPLE_RATE) }
    }
}
