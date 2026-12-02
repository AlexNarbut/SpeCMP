package ru.alarmtrade.specmp.core.common.device

import kotlin.test.Test
import kotlin.test.assertEquals

class DeviceModelTest {

    private val catalog = listOf(
        DeviceModel("DX-9X", "Pro (DX-9X)"),
        DeviceModel("X-1000BT", "X-1000 BT (X-1000BT)"),
        DeviceModel("X-1000BT", "Mini (X-1000BT)"),
        DeviceModel("X-1000BT b64", "Mini (X-1000BT b64)"),
        DeviceModel("DXL-3900", "DXL-3900"),
    )

    @Test
    fun `product title differs from the system name - both shown`() {
        assertEquals(DeviceModel("X-1000BT", "Mini (X-1000BT)", title = "Mini"), DeviceModel.of("X-1000BT", "Mini"))
    }

    @Test
    fun `title equal to the system name is shown once`() {
        assertEquals(DeviceModel("DXL-3900", "DXL-3900", title = "DXL-3900"), DeviceModel.of("DXL-3900", "DXL-3900"))
    }

    @Test
    fun `blank title shows only the system name`() {
        assertEquals(DeviceModel("DX-91", "DX-91"), DeviceModel.of("DX-91", ""))
        assertEquals(DeviceModel("DX-91", "DX-91"), DeviceModel.of("DX-91", "  "))
    }

    @Test
    fun `title spaces are trimmed for display, the system name is kept as is`() {
        assertEquals(
            DeviceModel("HX-41XX", "UX-41XX v2 (HX-41XX)", title = "UX-41XX v2"),
            DeviceModel.of("HX-41XX", "UX-41XX v2 "),
        )
        assertEquals(DeviceModel("DX-91", "DX-91", title = "DX-91"), DeviceModel.of("DX-91", " DX-91 "))
    }

    @Test
    fun `title differing only in case is still shown with the system name`() {
        assertEquals(DeviceModel("DX-91", "dx-91 (DX-91)", title = "dx-91"), DeviceModel.of("DX-91", "dx-91"))
    }

    @Test
    fun `system name of one model shows its full name`() {
        assertEquals("Pro (DX-9X)", catalog.displayNameOf("DX-9X"))
        assertEquals("Mini (X-1000BT b64)", catalog.displayNameOf("X-1000BT b64"))
        assertEquals("DXL-3900", catalog.displayNameOf("DXL-3900"))
    }

    @Test
    fun `system name of several product names is shown as is`() {
        assertEquals("X-1000BT", catalog.displayNameOf("X-1000BT"))
    }

    @Test
    fun `value missing from the list is shown as is`() {
        assertEquals("Mini", catalog.displayNameOf("Mini"))
        assertEquals("DX-4GS", catalog.displayNameOf("DX-4GS"))
    }

    @Test
    fun `list not loaded - value is shown as is`() {
        assertEquals("DX-9X", emptyList<DeviceModel>().displayNameOf("DX-9X"))
    }

    @Test
    fun `full name or product title is not a system name`() {
        assertEquals("Pro (DX-9X)", catalog.displayNameOf("Pro (DX-9X)"))
        assertEquals("Pro", catalog.displayNameOf("Pro"))
    }

    @Test
    fun `shorter system name does not take a longer one`() {
        assertEquals("X-1000", catalog.displayNameOf("X-1000"))
        assertEquals("X-1000BT b6", catalog.displayNameOf("X-1000BT b6"))
    }

    @Test
    fun `system name matches ignoring case, like the model filter`() {
        assertEquals("Pro (DX-9X)", catalog.displayNameOf("dx-9x"))
        assertEquals("x-1000bt", catalog.displayNameOf("x-1000bt"))
    }

    @Test
    fun `same full name repeated is still one model`() {
        val repeated = catalog + DeviceModel("DX-9X", "Pro (DX-9X)")

        assertEquals("Pro (DX-9X)", repeated.displayNameOf("DX-9X"))
    }

    @Test
    fun `blank value stays blank`() {
        assertEquals("", catalog.displayNameOf(""))
        assertEquals(" ", (catalog + DeviceModel(" ", "Ghost ( )")).displayNameOf(" "))
    }

    @Test
    fun `model keeps its subsystem id and product title for saving`() {
        val model = DeviceModel.of("X-1000BT", " Mini ", subsystemId = 101)

        assertEquals(101L, model.subsystemId)
        assertEquals("Mini", model.title)
        assertEquals("Mini (X-1000BT)", model.name)
        assertEquals(null, DeviceModel.of("DX-91", "  ", subsystemId = 135).title)
    }

    @Test
    fun `saved product name is shown with the system name even when the list is ambiguous`() {
        assertEquals("Mini (X-1000BT)", catalog.displayNameOf("X-1000BT", productName = "Mini"))
        assertEquals("X-1000 BT (X-1000BT)", catalog.displayNameOf("X-1000BT", productName = "X-1000 BT"))
    }

    @Test
    fun `saved product name wins over the list`() {
        assertEquals("Pro old (DX-9X)", catalog.displayNameOf("DX-9X", productName = "Pro old"))
        assertEquals("Mini (DX-4GS)", catalog.displayNameOf("DX-4GS", productName = "Mini"))
        assertEquals("Mini (X-1000BT)", emptyList<DeviceModel>().displayNameOf("X-1000BT", productName = "Mini"))
    }

    @Test
    fun `saved product name equal to the system name is shown once`() {
        assertEquals("DXL-3900", catalog.displayNameOf("DXL-3900", productName = "DXL-3900"))
        assertEquals("DXL-3900", catalog.displayNameOf("DXL-3900", productName = " DXL-3900 "))
        assertEquals("dxl-3900 (DXL-3900)", catalog.displayNameOf("DXL-3900", productName = "dxl-3900"))
    }

    @Test
    fun `no saved product name falls back to the list`() {
        assertEquals("Pro (DX-9X)", catalog.displayNameOf("DX-9X", productName = null))
        assertEquals("Pro (DX-9X)", catalog.displayNameOf("DX-9X", productName = "   "))
        assertEquals("X-1000BT", catalog.displayNameOf("X-1000BT", productName = ""))
    }
}
