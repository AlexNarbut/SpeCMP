package ru.alarmtrade.specmp.feature.device.firmware.domain

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareFileHeader

class FirmwareFileHeaderTest {

    private fun named(name: String?) = FirmwareFileHeader(name, "3.76")

    @Test
    fun `same name matches regardless of case and padding`() {
        assertTrue(named("DX-90").isFor("dx-90  "))
    }

    @Test
    fun `revision suffix in the file matches the unit`() {
        assertTrue(named("DX-90 r10").isFor("DX-90"))
    }

    @Test
    fun `lowercase x in the file is a family wildcard`() {
        assertTrue(named("DXL47xxBTS").isFor("DXL4790BTS"))
        assertFalse(named("DXL47xxBTS").isFor("DXL4890BTS"))
    }

    @Test
    fun `different name does not match`() {
        assertFalse(named("DX-92").isFor("DX4G"))
        assertFalse(named("X-4GADS").isFor("DX-90"))
    }

    @Test
    fun `missing name on either side is not a mismatch`() {
        assertTrue(named(null).isFor("DX4G"))
        assertTrue(named("DX-90").isFor(" "))
    }
}
