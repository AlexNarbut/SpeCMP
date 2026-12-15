package ru.alarmtrade.specmp.core.speech.feedback

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import ru.alarmtrade.specmp.core.speech.VoiceFeedbackCue

internal const val CUE_SAMPLE_RATE = 44_100

private const val AMPLITUDE = 0.3
private const val FADE_MS = 8
private const val MILLIS_IN_SECOND = 1000
private const val VIBRATION_GAP_MS = 80L
private const val VIBRATION_EDGE_MS = 30L
private const val VIBRATION_UNDERSTOOD_MS = 20L
private const val VIBRATION_ERROR_MS = 60L

/** Тон сигнала: 16 бит моно [CUE_SAMPLE_RATE] Гц, края сглажены — без щелчков. */
internal fun cueSamples(cue: VoiceFeedbackCue): ShortArray = when (cue) {
    VoiceFeedbackCue.RECORDING_STARTED -> sweep(from = 660.0, to = 990.0, millis = 120)

    VoiceFeedbackCue.RECORDING_ENDED -> sweep(from = 990.0, to = 660.0, millis = 120)

    VoiceFeedbackCue.UNDERSTOOD -> sweep(from = 880.0, to = 880.0, millis = 70) +
        ShortArray(frames(millis = 50)) +
        sweep(from = 1320.0, to = 1320.0, millis = 70)

    VoiceFeedbackCue.ERROR -> sweep(from = 300.0, to = 260.0, millis = 250)
}

/** Вибрация сигнала: длительности (мс) «вибрация, пауза, вибрация…». */
internal fun cueVibration(cue: VoiceFeedbackCue): LongArray = when (cue) {
    VoiceFeedbackCue.RECORDING_STARTED, VoiceFeedbackCue.RECORDING_ENDED -> longArrayOf(VIBRATION_EDGE_MS)
    VoiceFeedbackCue.UNDERSTOOD -> longArrayOf(VIBRATION_UNDERSTOOD_MS, VIBRATION_GAP_MS, VIBRATION_UNDERSTOOD_MS)
    VoiceFeedbackCue.ERROR -> longArrayOf(VIBRATION_ERROR_MS, VIBRATION_GAP_MS, VIBRATION_ERROR_MS)
}

private fun frames(millis: Int): Int = CUE_SAMPLE_RATE * millis / MILLIS_IN_SECOND

private fun sweep(from: Double, to: Double, millis: Int): ShortArray {
    val count = frames(millis)
    val fade = frames(FADE_MS)
    var phase = 0.0
    return ShortArray(count) { index ->
        val progress = index.toDouble() / count
        phase += 2 * PI * (from + (to - from) * progress) / CUE_SAMPLE_RATE
        val edge = minOf(index, count - 1 - index)
        val envelope = if (edge < fade) (1 - cos(PI * edge / fade)) / 2 else 1.0
        (sin(phase) * envelope * AMPLITUDE * Short.MAX_VALUE).toInt().toShort()
    }
}
