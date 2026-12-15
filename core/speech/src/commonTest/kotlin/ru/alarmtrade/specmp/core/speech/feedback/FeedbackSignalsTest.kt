package ru.alarmtrade.specmp.core.speech.feedback

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import ru.alarmtrade.specmp.core.speech.VoiceFeedbackCue

class FeedbackSignalsTest {

    private fun millis(cue: VoiceFeedbackCue): Int = cueSamples(cue).size * 1000 / CUE_SAMPLE_RATE

    @Test
    fun `tone lengths follow the design`() {
        assertEquals(120, millis(VoiceFeedbackCue.RECORDING_STARTED))
        assertEquals(120, millis(VoiceFeedbackCue.RECORDING_ENDED))
        assertEquals(190, millis(VoiceFeedbackCue.UNDERSTOOD))
        assertEquals(250, millis(VoiceFeedbackCue.ERROR))
    }

    @Test
    fun `tones start and end in silence and never clip`() {
        VoiceFeedbackCue.entries.forEach { cue ->
            val samples = cueSamples(cue)
            assertTrue(abs(samples.first().toInt()) < 50, "$cue start")
            assertTrue(abs(samples.last().toInt()) < 50, "$cue end")
            assertTrue(samples.all { abs(it.toInt()) < Short.MAX_VALUE / 2 }, "$cue level")
        }
    }

    @Test
    fun `understood is two tones with a pause`() {
        val samples = cueSamples(VoiceFeedbackCue.UNDERSTOOD)
        val pause = samples.copyOfRange(CUE_SAMPLE_RATE * 75 / 1000, CUE_SAMPLE_RATE * 115 / 1000)

        assertTrue(pause.all { it.toInt() == 0 })
    }

    @Test
    fun `vibration follows the design`() {
        assertContentEquals(longArrayOf(30), cueVibration(VoiceFeedbackCue.RECORDING_STARTED))
        assertContentEquals(longArrayOf(30), cueVibration(VoiceFeedbackCue.RECORDING_ENDED))
        assertContentEquals(longArrayOf(20, 80, 20), cueVibration(VoiceFeedbackCue.UNDERSTOOD))
        assertContentEquals(longArrayOf(60, 80, 60), cueVibration(VoiceFeedbackCue.ERROR))
    }
}
