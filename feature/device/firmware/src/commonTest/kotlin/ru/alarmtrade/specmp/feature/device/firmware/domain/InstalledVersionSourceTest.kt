package ru.alarmtrade.specmp.feature.device.firmware.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareCan
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareModuleKind
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.InstalledVersionSource
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.canFilter
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.installedCanVersion
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.installedVersionSource
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.isMainProgram
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.CanInfo
import ru.alarmtrade.specmp.feature.device.interaction.testing.testAlarmDevice

class InstalledVersionSourceTest {

    private val can = FirmwareCan("2154", 103, "1.03")

    @Test
    fun `microbot and charging station tester report the block firmware version`() {
        assertEquals(InstalledVersionSource.DEVICE, FirmwareModuleKind.Microbot.installedVersionSource)
        assertEquals(InstalledVersionSource.DEVICE, FirmwareModuleKind.ChargingStationTester.installedVersionSource)
        assertEquals(InstalledVersionSource.DEVICE, FirmwareModuleKind.AlarmMain.installedVersionSource)
    }

    @Test
    fun `can module reports the can firmware version of the block`() {
        assertEquals(InstalledVersionSource.CAN, FirmwareModuleKind.CanModule.installedVersionSource)
        assertEquals(
            "1.03",
            testAlarmDevice.copy(can = CanInfo("1.03", "2154", isFactory = false)).installedCanVersion,
        )
        assertNull(testAlarmDevice.installedCanVersion)
        assertNull(testAlarmDevice.copy(can = CanInfo(" ", "2154", isFactory = false)).installedCanVersion)
    }

    @Test
    fun `fuel sensor and watch bluetooth have no installed version`() {
        assertEquals(InstalledVersionSource.NONE, FirmwareModuleKind.FuelSensor.installedVersionSource)
        assertEquals(InstalledVersionSource.NONE, FirmwareModuleKind.WatchBluetooth.installedVersionSource)
    }

    @Test
    fun `can filter is applied to the alarm, microbot and can module only`() {
        FirmwareModuleKind.entries.forEach { kind ->
            val expected = can.takeIf {
                kind == FirmwareModuleKind.AlarmMain ||
                    kind == FirmwareModuleKind.Microbot ||
                    kind == FirmwareModuleKind.CanModule
            }
            assertEquals(expected, kind.canFilter(can), "$kind")
            assertNull(kind.canFilter(null), "$kind")
        }
    }

    @Test
    fun `only the alarm and microbot are the main program`() {
        val main = setOf(FirmwareModuleKind.AlarmMain, FirmwareModuleKind.Microbot)
        FirmwareModuleKind.entries.forEach { kind -> assertEquals(kind in main, kind.isMainProgram, "$kind") }
    }
}
