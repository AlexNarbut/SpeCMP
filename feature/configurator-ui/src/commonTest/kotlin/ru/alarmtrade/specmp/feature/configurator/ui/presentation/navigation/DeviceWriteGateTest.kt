package ru.alarmtrade.specmp.feature.configurator.ui.presentation.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DeviceWriteGateTest {

    private val source = SourceKey.Cloud(id = 5, deviceName = "FX4GA", title = "Kia Rio")
    private val opened = mutableListOf<DeviceWriteRoute>()
    private var locked = false
    private val gate = DeviceWriteGate({ locked }) { opened += it }

    @Test
    fun `factory CAN shows the lock dialog instead of the unit editor`() {
        locked = true

        gate.open(source)

        assertTrue(gate.lockShown)
        assertTrue(opened.isEmpty())
    }

    @Test
    fun `dismiss closes the lock dialog without opening the editor`() {
        locked = true
        gate.open(source)

        gate.onLockDismiss()

        assertFalse(gate.lockShown)
        assertTrue(opened.isEmpty())
    }

    @Test
    fun `unit without factory CAN goes to the unit editor`() {
        gate.open(source)

        assertFalse(gate.lockShown)
        assertEquals(listOf(DeviceWriteRoute(source)), opened)
    }

    @Test
    fun `lock is read on every write, CAN updated meanwhile opens the editor`() {
        locked = true
        gate.open(source)
        gate.onLockDismiss()

        locked = false
        gate.open(source)

        assertEquals(listOf(DeviceWriteRoute(source)), opened)
    }
}
