package ru.alarmtrade.specmp.core.testing

import kotlin.time.Duration
import kotlinx.coroutines.delay
import ru.alarmtrade.specmp.core.speech.VoiceFeedback
import ru.alarmtrade.specmp.core.speech.VoiceFeedbackCue

/** [playTime] — сколько «звучит» сигнал; [onPlay] — проверить, что успело случиться к началу сигнала. */
class FakeVoiceFeedback(override val canVibrate: Boolean = true) : VoiceFeedback {
    data class Played(val cue: VoiceFeedbackCue, val sound: Boolean, val vibration: Boolean)

    val played = mutableListOf<Played>()
    var playTime: Duration = Duration.ZERO
    var onPlay: (VoiceFeedbackCue) -> Unit = {}

    val cues: List<VoiceFeedbackCue> get() = played.map(Played::cue)

    override suspend fun play(cue: VoiceFeedbackCue, sound: Boolean, vibration: Boolean) {
        played += Played(cue, sound, vibration)
        onPlay(cue)
        if (playTime > Duration.ZERO) delay(playTime)
    }
}
