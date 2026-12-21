package ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ru.alarmtrade.specmp.feature.device.peripherals.ui.info
import ru.alarmtrade.specmp.feature.device.peripherals.ui.release

class FirmwareStatusTest {
    private val tag = info("A1B2C3D4E5F6")

    @Test
    fun `newer release on the server is an update`() {
        val status = firmwareStatusOf(tag, CatalogCheck.Found(release("2.20")))

        assertEquals(FirmwareStatus.UpdateAvailable("2.20"), status)
        assertTrue(status.suggestsUpdate)
    }

    @Test
    fun `same release is up to date`() {
        val status = firmwareStatusOf(tag, CatalogCheck.Found(release("2.14")))

        assertEquals(FirmwareStatus.Actual, status)
        assertFalse(status.suggestsUpdate)
    }

    @Test
    fun `unknown installed version shows the server version and suggests update`() {
        val status = firmwareStatusOf(tag.copy(firmwareVersion = null), CatalogCheck.Found(release("2.20")))

        assertEquals(FirmwareStatus.ServerOnly("2.20"), status)
        assertTrue(status.suggestsUpdate)
    }

    @Test
    fun `catalog states map to their statuses`() {
        assertEquals(FirmwareStatus.Checking, firmwareStatusOf(tag, null))
        assertEquals(FirmwareStatus.Checking, firmwareStatusOf(tag, CatalogCheck.Loading))
        assertEquals(FirmwareStatus.Failed, firmwareStatusOf(tag, CatalogCheck.Failed))
        assertEquals(FirmwareStatus.NotFound, firmwareStatusOf(tag, CatalogCheck.NotFound))
    }

    @Test
    fun `offline device is offline whatever the catalog says`() {
        val offline = info("A1B2C3D4E5F6", online = false)

        assertEquals(FirmwareStatus.Offline, firmwareStatusOf(offline, CatalogCheck.Found(release("2.20"))))
    }
}
