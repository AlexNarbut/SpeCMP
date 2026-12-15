package ru.alarmtrade.specmp.core.speech.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.speech.VoiceFeedback
import ru.alarmtrade.specmp.core.speech.VoiceFeedbackCue
import ru.alarmtrade.specmp.core.speech.piper.AudioTrackPcmPlayer

internal class AndroidVoiceFeedback(context: Context) : VoiceFeedback {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    private val player = AudioTrackPcmPlayer(
        attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        audioFocus = null,
    )

    override val canVibrate: Boolean = vibrator?.hasVibrator() == true

    override suspend fun play(cue: VoiceFeedbackCue, sound: Boolean, vibration: Boolean) {
        if (vibration && canVibrate) safeRun { vibrate(cueVibration(cue)) }
        if (sound && audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            safeRun { player.play(cueSamples(cue), CUE_SAMPLE_RATE) }
        }
    }

    private fun vibrate(pattern: LongArray) {
        val vibrator = vibrator ?: return
        val timings = longArrayOf(0L) + pattern
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(timings, NO_REPEAT))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(timings, NO_REPEAT)
        }
    }

    private companion object {
        const val NO_REPEAT = -1
    }
}
