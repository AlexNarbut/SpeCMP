package ru.alarmtrade.specmp.feature.device.selection.ui.presentation.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import ru.alarmtrade.specmp.feature.device.selection.domain.model.DeviceKind
import ru.alarmtrade.specmp.feature.device.selection.domain.model.ScannedDeviceMode

class DeviceFirstSeenOrderTest {

    private fun ble(id: String, rssi: Int = -50, mode: ScannedDeviceMode = ScannedDeviceMode.BASE) = DeviceUiItem.Ble(
        id = id,
        name = id,
        address = id,
        kind = DeviceKind.ALARM,
        mode = mode,
        rssi = rssi,
        hasDeviceBond = false,
        hasPhoneBond = false,
    )

    private fun DeviceFirstSeenOrder.next(items: List<DeviceUiItem>): Pair<DeviceFirstSeenOrder, List<String>> {
        val order = with(items)
        return order to order.arrange(items).map { it.id }
    }

    @Test
    fun `first emit keeps scan order`() {
        val (_, ids) = DeviceFirstSeenOrder().next(listOf(ble("B"), ble("A"), ble("C")))

        assertEquals(listOf("B", "A", "C"), ids)
    }

    @Test
    fun `reshuffled scan keeps first seen order`() {
        val (order, _) = DeviceFirstSeenOrder().next(listOf(ble("B"), ble("A")))

        val (_, ids) = order.next(listOf(ble("A", rssi = -40), ble("B", rssi = -90)))

        assertEquals(listOf("B", "A"), ids)
    }

    @Test
    fun `new device goes after known ones`() {
        val (order, _) = DeviceFirstSeenOrder().next(listOf(ble("B"), ble("A")))

        val (_, ids) = order.next(listOf(ble("C"), ble("A"), ble("B")))

        assertEquals(listOf("B", "A", "C"), ids)
    }

    @Test
    fun `device that disappeared returns to its old place`() {
        val (first, _) = DeviceFirstSeenOrder().next(listOf(ble("A"), ble("B"), ble("C")))
        val (second, gone) = first.next(listOf(ble("C"), ble("A")))
        val (_, back) = second.next(listOf(ble("C"), ble("B"), ble("A")))

        assertEquals(listOf("A", "C"), gone)
        assertEquals(listOf("A", "B", "C"), back)
    }

    @Test
    fun `nothing new keeps the same order instance`() {
        val order = DeviceFirstSeenOrder().with(listOf(ble("A")))

        assertSame(order, order.with(listOf(ble("A", rssi = -70))))
    }

    @Test
    fun `mode change does not move a device in the order`() {
        val (order, _) = DeviceFirstSeenOrder().next(listOf(ble("A"), ble("B")))

        val (_, ids) = order.next(listOf(ble("B", mode = ScannedDeviceMode.PAIRING), ble("A")))

        assertEquals(listOf("A", "B"), ids)
    }
}
