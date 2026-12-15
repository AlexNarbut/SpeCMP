package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OutputsTimeTest {

    @Test
    fun `formats tenths, whole seconds without a fraction`() {
        assertEquals("0,8", formatTenths(8, ","))
        assertEquals("1", formatTenths(10, ","))
        assertEquals("12.5", formatTenths(125, "."))
        assertEquals("20", formatTenths(200, ","))
    }

    @Test
    fun `parses seconds with comma or dot`() {
        assertEquals(8, parseTenths("0,8"))
        assertEquals(8, parseTenths(" 0.8 "))
        assertEquals(50, parseTenths("5"))
        assertEquals(10, parseTenths("1,"))
        assertEquals(200, parseTenths("20,0"))
    }

    @Test
    fun `rejects out of range, finer than 0,1 s and garbage`() {
        assertNull(parseTenths("0"))
        assertNull(parseTenths("20,1"))
        assertNull(parseTenths("0,05"))
        assertNull(parseTenths("-1"))
        assertNull(parseTenths("abc"))
        assertNull(parseTenths(""))
    }

    @Test
    fun `technical names are short latin codes`() {
        assertEquals(
            listOf(true, true, false, false),
            listOf("CH1", "VKEY", "CH5(K1)", "Замок капота").map(::isTechnicalName),
        )
    }
}
