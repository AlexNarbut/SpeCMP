package ru.alarmtrade.specmp.peripherals

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareDeviceUnknownException
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareNotFoundException
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareVersion
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralFirmwareRelease
import ru.alarmtrade.specmp.firmware.FakeFirmwareRepository

class AppPeripheralFirmwareCatalogRepositoryTest {
    private val firmware = FakeFirmwareRepository()
    private val repository = AppPeripheralFirmwareCatalogRepository(firmware)

    @Test
    fun `latest release of the model module compares by catalog rules`() = runTest {
        firmware.serialModule = Response.Success(9L)
        firmware.latest[9L] = FirmwareVersion(1, "2.20", LocalDate(2026, 1, 1), "", "")

        val release = assertIs<Response.Success<PeripheralFirmwareRelease?>>(repository.latest("BT-760")).value!!

        assertEquals("2.20", release.version)
        assertTrue(release.isNewerThan("2.14"))
        assertFalse(release.isNewerThan("2.20"))
        assertFalse(release.isNewerThan("2.20 B"))
    }

    @Test
    fun `model missing in the catalog or without firmware is no release`() = runTest {
        firmware.serialModule = Response.Error(FirmwareDeviceUnknownException())
        assertNull(assertIs<Response.Success<PeripheralFirmwareRelease?>>(repository.latest("X")).value)

        firmware.serialModule = Response.Success(null)
        assertNull(assertIs<Response.Success<PeripheralFirmwareRelease?>>(repository.latest("X")).value)

        firmware.serialModule = Response.Success(9L)
        firmware.latestError = FirmwareNotFoundException()
        assertNull(assertIs<Response.Success<PeripheralFirmwareRelease?>>(repository.latest("X")).value)
    }

    @Test
    fun `server failure stays an error`() = runTest {
        firmware.serialModule = Response.Error(IllegalStateException("503"))

        assertIs<Response.Error>(repository.latest("BT-760"))
    }
}
