package ru.alarmtrade.specmp.feature.device.selection.ui.presentation.screen.scan

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.device.selection.domain.model.DeviceKind
import ru.alarmtrade.specmp.feature.device.selection.domain.model.ScannedDeviceMode
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.model.DeviceUiItem

class DeviceGroupsTest {

    private fun ble(id: String, mode: ScannedDeviceMode = ScannedDeviceMode.BASE, restricted: Boolean = false) =
        DeviceUiItem.Ble(
            id = id,
            name = id,
            address = id,
            kind = DeviceKind.ALARM,
            mode = mode,
            rssi = -50,
            hasDeviceBond = false,
            hasPhoneBond = false,
            restricted = restricted,
        )

    private val usb = DeviceUiItem.Usb(
        id = "usb-1",
        name = "DX4G",
        address = "1",
        manufacturerName = "NPO",
        vidPid = "0483:5710",
        systemId = 1,
        firmwareVersion = null,
        isBootMode = true,
    )

    private fun groups(vararg items: DeviceUiItem) =
        ScanDeviceState(devices = LCEState.Content(items.toList())).deviceGroups()

    @Test
    fun `pairing devices go first keeping their relative order`() {
        val result = groups(
            ble("A"),
            ble("B", ScannedDeviceMode.PAIRING),
            usb,
            ble("C", ScannedDeviceMode.PAIRING),
        )

        assertEquals(listOf("B", "C"), result.pairing.map { it.id })
        assertEquals(listOf("A", "usb-1"), result.others.map { it.id })
        assertEquals(listOf("B", "C", "A", "usb-1"), result.all.map { it.id })
        assertTrue(result.grouped)
    }

    @Test
    fun `no pairing devices means no groups`() {
        val result = groups(ble("A"), ble("B", ScannedDeviceMode.BOOT), usb)

        assertFalse(result.grouped)
        assertEquals(listOf("A", "B", "usb-1"), result.all.map { it.id })
    }

    @Test
    fun `boot devices stay among others`() {
        val result = groups(ble("A", ScannedDeviceMode.BOOT), ble("B", ScannedDeviceMode.PAIRING))

        assertEquals(listOf("A"), result.others.map { it.id })
    }

    @Test
    fun `restricted device in pairing is in the pairing group`() {
        val result = groups(ble("A"), ble("B", ScannedDeviceMode.PAIRING, restricted = true))

        assertEquals(listOf("B"), result.pairing.map { it.id })
    }

    @Test
    fun `no content gives empty groups`() {
        val result = ScanDeviceState(devices = LCEState.Loading).deviceGroups()

        assertTrue(result.all.isEmpty())
        assertFalse(result.grouped)
    }
}
