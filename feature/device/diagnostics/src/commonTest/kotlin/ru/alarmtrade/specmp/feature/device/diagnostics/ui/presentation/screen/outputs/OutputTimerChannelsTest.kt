package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

class OutputTimerChannelsTest {

    @Test
    fun `consecutive blocks collapse into a range, single ones are listed`() {
        assertEquals("2", timerChannelRanges(listOf(2)))
        assertEquals("1–3, 5", timerChannelRanges(listOf(1, 2, 3, 5)))
        assertEquals("1, 3, 5, 7, 9", timerChannelRanges(listOf(1, 3, 5, 7, 9)))
        assertEquals("1–10", timerChannelRanges((1..10).toList()))
        assertEquals("4–5, 9–10", timerChannelRanges(listOf(4, 5, 9, 10)))
    }

    @Test
    fun `unordered and repeated blocks are normalized`() {
        assertEquals("1–3, 5", timerChannelRanges(listOf(5, 3, 1, 2, 2)))
    }

    @Test
    fun `no text when the output is not selected or settings are not read`() {
        assertNull(item(timerChannels = persistentListOf()).timerChannelsText)
        assertNull(item(timerChannels = null).timerChannelsText)
        assertEquals("1–3, 5", item(timerChannels = persistentListOf(1, 2, 3, 5)).timerChannelsText)
    }

    @Test
    fun `not assigned - only without functions and timer channels`() {
        assertTrue(item(functions = persistentListOf(), timerChannels = persistentListOf()).notAssigned)
        assertTrue(item(functions = persistentListOf(), timerChannels = null).notAssigned)
        assertFalse(item(functions = persistentListOf(), timerChannels = persistentListOf(2)).notAssigned)
        assertFalse(item(functions = persistentListOf("Сирена"), timerChannels = persistentListOf()).notAssigned)
        assertFalse(item(functions = null, timerChannels = persistentListOf()).notAssigned)
    }

    private fun item(functions: ImmutableList<String>? = null, timerChannels: ImmutableList<Int>?) =
        OutputItem(0, "CH1", technical = true, isWireless = false, functions = functions, timerChannels = timerChannels)
}
