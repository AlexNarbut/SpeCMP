package ru.alarmtrade.specmp.core.specialist

import com.russhwolf.settings.Settings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.settings.AppSettingsFactory
import ru.alarmtrade.specmp.core.testing.InMemorySettings

class SdkSpecialistSettingsStoreTest {

    private val root = InMemorySettings()

    // Язык конфигураций хранит SDK: интерактор в этих тестах не трогается.
    private fun store() = SdkSpecialistSettingsStore(
        interactor = lazy { error("SDK is not used for the BLE transfer flag") },
        settings = AppSettingsFactory(root).create("bletransfer"),
    )

    @Test
    fun `safe transfer is off by default`() {
        assertFalse(store().bleSafeTransfer())
    }

    @Test
    fun `saved safe transfer survives a new store instance`() = runTest {
        assertIs<Response.Success<Unit>>(store().saveBleSafeTransfer(true))
        assertTrue(store().bleSafeTransfer())

        store().saveBleSafeTransfer(false)
        assertFalse(store().bleSafeTransfer())
    }

    @Test
    fun `safe transfer lives under its own namespace`() = runTest {
        store().saveBleSafeTransfer(true)

        assertEquals(setOf("bletransfer.safe"), root.keys)
    }

    @Test
    fun `hold time is one second by default and survives a new store instance`() = runTest {
        assertEquals(HoldDuration.NORMAL, store().holdDuration())

        assertIs<Response.Success<Unit>>(store().saveHoldDuration(HoldDuration.SHORT))

        assertEquals(HoldDuration.SHORT, store().holdDuration())
    }

    @Test
    fun `unknown stored hold time falls back to the default`() {
        root.putString("bletransfer.hold", "FOREVER")

        assertEquals(HoldDuration.NORMAL, store().holdDuration())
    }

    @Test
    fun `command buttons keep their order and reset to nothing`() = runTest {
        assertNull(store().commandButtons())

        assertIs<Response.Success<Unit>>(store().saveCommandButtons(listOf("TRUNK", "ARM")))
        assertEquals(listOf("TRUNK", "ARM"), store().commandButtons())

        assertIs<Response.Success<Unit>>(store().saveCommandButtons(null))
        assertNull(store().commandButtons())
    }

    @Test
    fun `failed write is an error and keeps the previous value`() = runTest {
        val failing = SdkSpecialistSettingsStore(
            interactor = lazy { error("SDK is not used for the BLE transfer flag") },
            settings = object : Settings by root {
                override fun putBoolean(key: String, value: Boolean) = error("write failed")
            },
        )

        assertIs<Response.Error>(failing.saveBleSafeTransfer(true))
        assertFalse(failing.bleSafeTransfer())
    }
}
