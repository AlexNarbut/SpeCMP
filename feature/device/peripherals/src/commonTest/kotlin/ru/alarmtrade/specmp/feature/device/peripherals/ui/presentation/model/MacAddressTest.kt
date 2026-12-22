package ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.model

import kotlin.test.Test
import kotlin.test.assertEquals

class MacAddressTest {
    @Test
    fun twelveHexDigitsSplitByColons() {
        assertEquals("F6:18:83:13:12:5D", formatMacAddress("F6188313125D"))
    }

    @Test
    fun lowercaseBecomesUppercase() {
        assertEquals("F6:18:83:13:12:5D", formatMacAddress("f6188313125d"))
    }

    @Test
    fun wrongLengthShownAsIs() {
        assertEquals("F6188313125", formatMacAddress("F6188313125"))
        assertEquals("F6188313125D0", formatMacAddress("F6188313125D0"))
        assertEquals("", formatMacAddress(""))
    }

    @Test
    fun nonHexShownAsIs() {
        assertEquals("F6188313125G", formatMacAddress("F6188313125G"))
        assertEquals("F6:18:83:13:12:5D", formatMacAddress("F6:18:83:13:12:5D"))
    }

    @Test
    fun displayTextBreaksOnlyAfterColons() {
        assertEquals("F6:\u200B18:\u200B83:\u200B13:\u200B12:\u200B5D", macAddressText("f6188313125d"))
        assertEquals("F6188313125", macAddressText("F6188313125"))
    }
}
