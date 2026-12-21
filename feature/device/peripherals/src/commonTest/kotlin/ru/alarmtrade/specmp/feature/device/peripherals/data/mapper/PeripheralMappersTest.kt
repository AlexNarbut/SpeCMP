package ru.alarmtrade.specmp.feature.device.peripherals.data.mapper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import ru.alarmtrade.devices.domain.alarmDevice.connection.DeviceType
import ru.alarmtrade.devices.domain.alarmDevice.peripheral.PeripheralDeviceDetails
import ru.alarmtrade.devices.domain.alarmDevice.peripheral.PeripheralDeviceDetailsHeader
import ru.alarmtrade.devices.domain.alarmDevice.peripheral.PeripheralDeviceStatus
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralInfo
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralType
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.SystemPeripheralTypes

class PeripheralMappersTest {
    private val unknownOnPurpose = setOf(DeviceType.VEHICLE_CHARGER, DeviceType.MICROBOT, DeviceType.UNKNOWN)

    @Test
    fun `every sdk peripheral type has its own type`() {
        val unmapped = DeviceType.entries.filter {
            it !in unknownOnPurpose &&
                it.toPeripheralType() == PeripheralType.UNKNOWN
        }

        assertEquals(emptyList(), unmapped)
    }

    @Test
    fun `every catalog type is polled and maps back to itself`() {
        SystemPeripheralTypes.forEach { type ->
            val sdkTypes = type.pollTypes()
            assertTrue(sdkTypes.isNotEmpty(), "$type")
            sdkTypes.forEach { assertEquals(type, it.toPeripheralType()) }
        }
    }

    private fun header(type: DeviceType, connected: Boolean = true) = PeripheralDeviceDetailsHeader(
        address = "e19428cd0c15",
        deviceType = type,
        status = PeripheralDeviceStatus.Default(isBound = true, isConnected = connected),
        model = "MODEL",
        serialNumber = "2104020871",
        signalLevel = -61,
    )

    private fun online(type: PeripheralType) = PeripheralInfo("E19428CD0C15", type, true, "MODEL", "2104020871", "1.06")

    @Test
    fun `details tails map by type`() {
        assertEquals(
            online(PeripheralType.TAG).copy(voltage = 2.9f),
            PeripheralDeviceDetails.Tag(header(DeviceType.TAG_760), "1.06", 2.9f).toPeripheralInfo(),
        )
        assertEquals(
            online(PeripheralType.KEYFOB),
            PeripheralDeviceDetails.RemoteControl(header(DeviceType.REMOTE_CONTROL), "1.06").toPeripheralInfo(),
        )
        assertEquals(
            online(PeripheralType.RELAY).copy(voltage = 12.4f),
            PeripheralDeviceDetails.Relay(header(DeviceType.RELAY_BTR_101), "1.06", 12.4f).toPeripheralInfo(),
        )
        assertEquals(
            online(PeripheralType.RHM).copy(temperature = 24),
            PeripheralDeviceDetails.RhmSirenModule(header(DeviceType.RHM), "1.06", 24).toPeripheralInfo(),
        )
        assertEquals(
            online(PeripheralType.HOOD_LOCK).copy(temperature = 18, triggerCount = 124),
            PeripheralDeviceDetails.HoodLock(header(DeviceType.HOOD_LOCK), "1.06", 18, 124).toPeripheralInfo(),
        )
        assertEquals(
            online(PeripheralType.PIR_SENSOR).copy(voltage = 3.01f, temperature = 21, pirIndex = 2),
            PeripheralDeviceDetails.PirSensor(header(DeviceType.PIR_SENSOR), "1.06", 3.01f, 21, 2).toPeripheralInfo(),
        )
        assertEquals(
            online(PeripheralType.DOOR_SENSOR).copy(voltage = 3.05f, temperature = 19),
            PeripheralDeviceDetails.DoorModule(header(DeviceType.DOOR_MODULE_DMS), "1.06", 3.05f, 19)
                .toPeripheralInfo(),
        )
        assertEquals(
            online(
                PeripheralType.FUEL_SENSOR,
            ).copy(fuelLiters = 42, fuelPercent = 64, temperature = 19, voltage = 3.4f),
            PeripheralDeviceDetails.FuelSensor(header(DeviceType.FUEL_SENSOR), "1.06", 42, 64, 19, 3.4f)
                .toPeripheralInfo(),
        )
    }

    @Test
    fun `offline details keep only address and type`() {
        val info = PeripheralDeviceDetails.Tag(header(DeviceType.TAG_760, connected = false), "1.06", 2.9f)
            .toPeripheralInfo()

        assertEquals(PeripheralInfo("E19428CD0C15", PeripheralType.TAG, online = false), info)
        assertNull(info.model)
    }
}
