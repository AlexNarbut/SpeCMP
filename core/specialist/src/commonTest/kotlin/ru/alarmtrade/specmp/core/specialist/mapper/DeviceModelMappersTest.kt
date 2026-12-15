package ru.alarmtrade.specmp.core.specialist.mapper

import kotlin.test.Test
import kotlin.test.assertEquals
import ru.alarmtrade.specialist.domain.alarmDevice.information.SubsystemWithDefaultSettings
import ru.alarmtrade.specmp.core.common.device.DeviceModel

class DeviceModelMappersTest {

    private fun subsystem(id: Long, title: String, systemName: String) =
        SubsystemWithDefaultSettings(subsystemId = id, title = title, systemName = systemName)

    @Test
    fun `models show the full name, keep the system name and sort ignoring case`() {
        val models = listOf(
            subsystem(134, "Smart Pro", "DXL1940L"),
            subsystem(101, "Mini", "X-1000BT"),
            subsystem(135, "dx-91", "dx-91"),
            subsystem(106, "Mini", "X-1000BT b64"),
        ).toDeviceModels()

        assertEquals(
            listOf(
                DeviceModel("dx-91", "dx-91", subsystemId = 135, title = "dx-91"),
                DeviceModel("X-1000BT b64", "Mini (X-1000BT b64)", subsystemId = 106, title = "Mini"),
                DeviceModel("X-1000BT", "Mini (X-1000BT)", subsystemId = 101, title = "Mini"),
                DeviceModel("DXL1940L", "Smart Pro (DXL1940L)", subsystemId = 134, title = "Smart Pro"),
            ),
            models,
        )
    }

    @Test
    fun `same full name collapses to one entry`() {
        val models = listOf(
            subsystem(89, "X-1900", "X-1910BT b64"),
            subsystem(91, "X-1900", "X-1910BT b64"),
        ).toDeviceModels()

        assertEquals(
            listOf(DeviceModel("X-1910BT b64", "X-1900 (X-1910BT b64)", subsystemId = 89, title = "X-1900")),
            models,
        )
    }

    @Test
    fun `one system name with two product names keeps both`() {
        val models = listOf(
            subsystem(101, "Mini", "X-1000BT"),
            subsystem(102, "X-1000 BT", "X-1000BT"),
        ).toDeviceModels()

        assertEquals(
            listOf(
                DeviceModel("X-1000BT", "Mini (X-1000BT)", subsystemId = 101, title = "Mini"),
                DeviceModel("X-1000BT", "X-1000 BT (X-1000BT)", subsystemId = 102, title = "X-1000 BT"),
            ),
            models,
        )
    }

    @Test
    fun `subsystem without a system name is dropped`() {
        val models = listOf(subsystem(1, "Ghost", ""), subsystem(2, "Ghost", "  "), subsystem(3, "", "DX-91"))
            .toDeviceModels()

        assertEquals(listOf(DeviceModel("DX-91", "DX-91", subsystemId = 3)), models)
    }
}
