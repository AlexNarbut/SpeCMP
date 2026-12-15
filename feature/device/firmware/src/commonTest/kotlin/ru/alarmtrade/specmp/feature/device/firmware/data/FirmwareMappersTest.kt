package ru.alarmtrade.specmp.feature.device.firmware.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.devices.domain.alarmDevice.DataWritingError
import ru.alarmtrade.devices.domain.alarmDevice.firmware.FirmwareUpdateState
import ru.alarmtrade.devices.domain.alarmDevice.firmware.FirmwareUpdateStatus
import ru.alarmtrade.specialist.domain.alarmDevice.firmware.SubsystemFirmware
import ru.alarmtrade.specialist.domain.alarmDevice.firmware.SubsystemFirmwareType
import ru.alarmtrade.specialist.domain.alarmDevice.information.SubsystemInformation
import ru.alarmtrade.specialist.domain.alarmDevice.information.SubsystemType
import ru.alarmtrade.specialist.domain.appDevice.ConnectionType
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.firmware.data.mapper.bootTarget
import ru.alarmtrade.specmp.feature.device.firmware.data.mapper.toDomain
import ru.alarmtrade.specmp.feature.device.firmware.data.mapper.toKind
import ru.alarmtrade.specmp.feature.device.firmware.data.mapper.toModule
import ru.alarmtrade.specmp.feature.device.firmware.data.mapper.toProgress
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareFailure
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareModuleKind
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareUpdateProgress
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.WriteFailureReason
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.toFirmwareFailure
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BootModeTarget
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport

class FirmwareMappersTest {

    @Test
    fun `main program types enter the bootloader through the main command where the sdk allows it`() {
        listOf(
            SubsystemType.ALARM_MAIN,
            SubsystemType.WATCH_MAIN,
            SubsystemType.GPS_TRACKER_MAIN,
            SubsystemType.BMW_BYPASS_MAIN,
            SubsystemType.REMOTE_CONTROL_MAIN,
            SubsystemType.MICROBOT_MAIN,
            SubsystemType.CAN_STM32H563IIK,
        ).forEach { type ->
            assertEquals(BootModeTarget.MainProgram, type.bootTarget(ConnectionTransport.BLE), "BLE $type")
            assertEquals(BootModeTarget.MainProgram, type.bootTarget(ConnectionTransport.USB), "USB $type")
        }
        assertEquals(
            BootModeTarget.MainProgram,
            SubsystemType.CHARGING_STATION_TESTER.bootTarget(ConnectionTransport.USB),
        )
        assertNull(SubsystemType.CHARGING_STATION_TESTER.bootTarget(ConnectionTransport.BLE))
        assertEquals(BootModeTarget.MainProgram, SubsystemType.FUEL_SENSOR.bootTarget(ConnectionTransport.BLE))
        assertNull(SubsystemType.FUEL_SENSOR.bootTarget(ConnectionTransport.USB))
    }

    @Test
    fun `watch interface is updatable only over usb through the main command`() {
        assertEquals(BootModeTarget.MainProgram, SubsystemType.WATCH_INTERFACE.bootTarget(ConnectionTransport.USB))
        assertNull(SubsystemType.WATCH_INTERFACE.bootTarget(ConnectionTransport.BLE))
    }

    @Test
    fun `bluetooth modules are updatable only over ble`() {
        listOf(SubsystemType.BLUETOOTH_MODULE, SubsystemType.WATCH_BLUETOOTH).forEach { type ->
            assertEquals(BootModeTarget.BluetoothModule, type.bootTarget(ConnectionTransport.BLE), "BLE $type")
            assertNull(type.bootTarget(ConnectionTransport.USB), "USB $type")
        }
    }

    @Test
    fun `types without a bootloader in the sdk are not supported`() {
        listOf(
            SubsystemType.BATTERY_CHARGER_MAIN,
            SubsystemType.UNKNOWN,
        ).forEach { type ->
            assertNull(type.bootTarget(ConnectionTransport.BLE), "BLE $type")
            assertNull(type.bootTarget(ConnectionTransport.USB), "USB $type")
        }
    }

    @Test
    fun `module is updatable exactly when the sdk supports the bootloader on the transport`() {
        val transports = mapOf(
            ConnectionTransport.BLE to ConnectionType.BLUETOOTH,
            ConnectionTransport.USB to ConnectionType.USB,
        )
        SubsystemType.entries.forEach { type ->
            transports.forEach { (transport, connection) ->
                assertEquals(
                    type.isBootSupported(connection),
                    type.bootTarget(transport) != null,
                    "$transport $type",
                )
            }
        }
    }

    @Test
    fun `serial transport never enters the bootloader through a command`() {
        SubsystemType.entries.forEach { type -> assertNull(type.bootTarget(ConnectionTransport.SERIAL), "$type") }
    }

    @Test
    fun `subsystem becomes a module`() {
        val module = SubsystemInformation("DX4G", "Pandora DX 4G", 7, SubsystemType.ALARM_MAIN)
            .toModule(ConnectionTransport.BLE)

        assertEquals(7, module.id)
        assertEquals(FirmwareModuleKind.AlarmMain, module.kind)
        assertEquals("DX4G", module.systemName)
        assertEquals("Pandora DX 4G", module.title)
        assertEquals(BootModeTarget.MainProgram, module.bootTarget)
        assertEquals(FirmwareModuleKind.CanModule, SubsystemType.CAN_STM32H563IIK.toKind())
    }

    @Test
    fun `server firmware keeps the date without time zone conversion`() {
        val firmware = SubsystemFirmware(
            id = 3,
            type = SubsystemFirmwareType.RELEASE,
            version = "3.61",
            creationTime = LocalDateTime(2026, 10, 14, 23, 50),
            description = "notes",
            url = "https://example.com/fw.bin",
            canCode = null,
            canVersion = null,
            canVersionString = null,
        ).toDomain()

        assertEquals(LocalDate(2026, 10, 14), firmware.createdOn)
        assertEquals("3.61", firmware.version)
        assertEquals("notes", firmware.description)
        assertEquals("https://example.com/fw.bin", firmware.url)
    }

    @Test
    fun `sdk update states map to stages`() {
        assertEquals(
            Response.Success(FirmwareUpdateProgress.Sending(64)),
            FirmwareUpdateState(FirmwareUpdateStatus.SENDING_DATA, stateProgress = 64).toProgress(),
        )
        assertEquals(
            Response.Success(FirmwareUpdateProgress.Sending(null)),
            FirmwareUpdateState(FirmwareUpdateStatus.SENDING_DATA).toProgress(),
        )
        assertEquals(
            Response.Success(FirmwareUpdateProgress.Verifying),
            FirmwareUpdateState(FirmwareUpdateStatus.CHECKING_CRC).toProgress(),
        )
        assertEquals(
            Response.Success(FirmwareUpdateProgress.Applying),
            FirmwareUpdateState(FirmwareUpdateStatus.APPLYING).toProgress(),
        )
        assertEquals(
            Response.Success(FirmwareUpdateProgress.Finished),
            FirmwareUpdateState(FirmwareUpdateStatus.FINISHED_SUCCESS).toProgress(),
        )
    }

    @Test
    fun `write errors keep their reason and a missing reason is unknown`() {
        val expected = mapOf(
            DataWritingError.CRC to WriteFailureReason.Crc,
            DataWritingError.TIMEOUT to WriteFailureReason.Timeout,
            DataWritingError.LOST_PACKET to WriteFailureReason.LostPacket,
            DataWritingError.WRONG_PACKET_LENGTH to WriteFailureReason.WrongPacketLength,
            DataWritingError.DEVICE_NOT_READY to WriteFailureReason.DeviceNotReady,
            DataWritingError.APPLYING_ERROR to WriteFailureReason.ApplyingError,
            DataWritingError.UNKNOWN to WriteFailureReason.Unknown,
        )
        expected.forEach { (error, reason) ->
            assertEquals(
                FirmwareFailure.Write(reason),
                FirmwareUpdateState(FirmwareUpdateStatus.FINISHED_ERROR, error = error).toProgress().failure(),
            )
        }
        assertEquals(
            FirmwareFailure.Write(WriteFailureReason.Unknown),
            FirmwareUpdateState(FirmwareUpdateStatus.FINISHED_ERROR).toProgress().failure(),
        )
    }

    private fun Response<FirmwareUpdateProgress>.failure(): FirmwareFailure? =
        (this as? Response.Error)?.exception?.toFirmwareFailure()
}
