package ru.alarmtrade.specmp.feature.device.selection.ui.gallery

import java.io.File
import kotlin.test.Test
import ru.alarmtrade.specmp.core.permissions.DeviceAccessRequirement
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.device.selection.domain.model.DeviceKind
import ru.alarmtrade.specmp.feature.device.selection.domain.model.DeviceTransport
import ru.alarmtrade.specmp.feature.device.selection.domain.model.ScannedDevice
import ru.alarmtrade.specmp.feature.device.selection.domain.model.ScannedDeviceMode
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.model.DeviceUiItem
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.model.toUiItem
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.screen.scan.BluetoothIssue
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.screen.scan.DeviceSelectionActions
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.screen.scan.DeviceSelectionContent
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.screen.scan.RemovePhoneBondConfirmDialog
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.screen.scan.ScanDeviceState
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.screen.scan.ScanStep

/** Все состояния экрана поиска устройства; PNG — в `build/state-gallery/selection`. */
class DeviceSelectionGallery {

    private val outDir = File("build/state-gallery/selection")

    private val devices = listOf(
        ScannedDevice.Ble(
            "AC:23:3F:A1:0C:7D",
            "Pandora DX-4GS",
            DeviceKind.ALARM,
            ScannedDeviceMode.BASE,
            -48,
            hasDeviceBond = true,
            hasPhoneBond = true,
        ),
        ScannedDevice.Ble(
            "C8:FD:19:22:8B:04",
            "Pandora DXL-5000",
            DeviceKind.ALARM,
            ScannedDeviceMode.PAIRING,
            -67,
            hasDeviceBond = false,
            hasPhoneBond = false,
        ),
        ScannedDevice.Usb(
            "usb-1",
            "DX4G",
            "NPO Telemetry",
            0x0483,
            0x5710,
            systemId = 1076884189,
            firmwareVersion = "VER3.57",
            isBootMode = false,
        ),
        ScannedDevice.Usb(
            "usb-2",
            "Pandora RMD-4",
            "NPO Telemetry",
            0x0483,
            0x5751,
            systemId = null,
            firmwareVersion = "VER3.42",
            isBootMode = true,
        ),
        ScannedDevice.Ble(
            "7A:11:0D:5E:C3:90",
            "Pandora D-032",
            DeviceKind.TAG,
            ScannedDeviceMode.BASE,
            -75,
            hasDeviceBond = false,
            hasPhoneBond = false,
        ),
        ScannedDevice.Ble(
            "3C:2E:FF:90:11:AA",
            "Pandora VX-4G",
            DeviceKind.ALARM,
            ScannedDeviceMode.BOOT,
            -83,
            hasDeviceBond = true,
            hasPhoneBond = true,
        ),
        ScannedDevice.Ble(
            "A0:B7:65:04:5C:F2",
            "Pandora VX-4G GPS",
            DeviceKind.ALARM,
            ScannedDeviceMode.BASE,
            -80,
            hasDeviceBond = true,
            hasPhoneBond = false,
        ),
        ScannedDevice.Ble(
            "5C:8A:21:F0:3E:47",
            "Pandora DX-4GS",
            DeviceKind.ALARM,
            ScannedDeviceMode.BASE,
            -75,
            hasDeviceBond = false,
            hasPhoneBond = false,
        ),
        ScannedDevice.Serial("/dev/cu.usbserial-1420", "USB-Serial CH340", vendorId = 0x1A86, productId = 0x7523),
    ).map { it.toUiItem() }

    private val iosDevices = listOf(
        ScannedDevice.Ble(
            "6F1A2B9C-4D3E-4F21-9A7B-0C5D8E2F1A34",
            "Pandora DXL-4970",
            DeviceKind.ALARM,
            ScannedDeviceMode.PAIRING,
            -55,
            hasDeviceBond = false,
            hasPhoneBond = null,
        ),
        ScannedDevice.Ble(
            "1C3E5A7B-90DF-4E12-8B34-56C7D8E9F012",
            "Pandora DX-4GS",
            DeviceKind.ALARM,
            ScannedDeviceMode.BASE,
            -75,
            hasDeviceBond = false,
            hasPhoneBond = null,
        ),
    ).map { it.toUiItem() }

    private val restrictedBondedId = "7A:11:0D:5E:C3:91"

    private val alarmsOnlyDevices = devices + ScannedDevice.Ble(
        restrictedBondedId,
        "Pandora BT-760",
        DeviceKind.TAG,
        ScannedDeviceMode.BASE,
        -65,
        hasDeviceBond = true,
        hasPhoneBond = true,
    ).toUiItem()

    private val base = ScanDeviceState(
        step = ScanStep.Scanning,
        requirements = listOf(DeviceAccessRequirement.BLUETOOTH, DeviceAccessRequirement.USB),
        supportedTransports = setOf(DeviceTransport.BLE, DeviceTransport.USB),
    )
    private val list = base.copy(devices = LCEState.Content(devices))

    private fun render(name: String, state: ScanDeviceState, infoId: String? = null, menuId: String? = null) =
        StateGallery.render(outDir, name) {
            DeviceSelectionContent(state, DeviceSelectionActions(), initialInfoId = infoId, initialMenuId = menuId)
        }

    @Test
    fun permissionCheck() = render("01_permission_check", base.copy(step = ScanStep.PermissionCheck))

    @Test
    fun deniedSettings() = render("02_denied_open_settings", base.copy(step = ScanStep.Denied(canOpenSettings = true)))

    @Test
    fun deniedRetry() = render("03_denied_retry", base.copy(step = ScanStep.Denied(canOpenSettings = false)))

    @Test
    fun adapterOff() = render("04_bluetooth_off", base.copy(step = ScanStep.AdapterOff))

    @Test
    fun bluetoothOffUsbScanning() =
        render("04b_bluetooth_off_usb_scanning", base.copy(bluetoothIssue = BluetoothIssue.AdapterOff))

    @Test
    fun bluetoothOffUsbList() = render(
        "04c_bluetooth_off_usb_list",
        base.copy(
            bluetoothIssue = BluetoothIssue.AdapterOff,
            devices = LCEState.Content(devices.filterIsInstance<DeviceUiItem.Usb>()),
        ),
    )

    @Test
    fun deniedUsbList() = render(
        "04d_denied_usb_list",
        base.copy(
            bluetoothIssue = BluetoothIssue.Denied(canOpenSettings = true),
            devices = LCEState.Content(devices.filterIsInstance<DeviceUiItem.Usb>()),
            selectedId = "usb-1",
        ),
    )

    @Test
    fun locationOff() = render("05_location_off", base.copy(step = ScanStep.LocationOff))

    @Test
    fun scanning() = render("06_scanning", base)

    @Test
    fun scanningBleOnly() = render("06b_scanning_ble_only", base.copy(supportedTransports = setOf(DeviceTransport.BLE)))

    @Test
    fun scanningUsbOnly() = render("06c_scanning_usb_only", base.copy(supportedTransports = setOf(DeviceTransport.USB)))

    @Test
    fun empty() = render("07_empty", base.copy(devices = LCEState.Content(emptyList()), searchedLongEnough = true))

    @Test
    fun listNothingSelected() = render("08_list", list)

    @Test
    fun splitBleSelected() = render("09_split_ble_selected", list.copy(selectedId = "C8:FD:19:22:8B:04"))

    @Test
    fun splitUsbBootSelected() = render("10_split_usb_boot_no_system_id", list.copy(selectedId = "usb-2"))

    @Test
    fun infoDialogBle() = render("11_info_dialog_ble", list, infoId = "AC:23:3F:A1:0C:7D")

    @Test
    fun rowMenuBondedBle() = render("11b_row_menu_ble_bonded", list, menuId = "AC:23:3F:A1:0C:7D")

    @Test
    fun rowMenuUsb() = render("11c_row_menu_usb", list, menuId = "usb-1")

    @Test
    fun splitBondedBleSelected() = render("09b_split_ble_bonded_selected", list.copy(selectedId = "AC:23:3F:A1:0C:7D"))

    @Test
    fun removeBondConfirm() = StateGallery.render(outDir, "11d_remove_bond_confirm") {
        DeviceSelectionContent(list, DeviceSelectionActions())
        RemovePhoneBondConfirmDialog(deviceName = "Pandora DX-4GS", onConfirm = {}, onDismiss = {})
    }

    @Test
    fun infoDialogUsb() = render("12_info_dialog_usb", list, infoId = "usb-1")

    private val alarmsOnlyList = list.copy(
        devices = LCEState.Content(
            alarmsOnlyDevices.map { item ->
                if (item is DeviceUiItem.Ble && item.kind != DeviceKind.ALARM) item.copy(restricted = true) else item
            },
        ),
    )

    /** Быстрый монтаж: только сигнализации, остальные — неактивны с пометкой (макет F1). */
    @Test
    fun alarmsOnly() = render("14_alarms_only", alarmsOnlyList)

    /** Недоступное устройство, сопряжённое с телефоном: в меню только «Удалить контекст». */
    @Test
    fun alarmsOnlyRestrictedMenu() =
        render("14b_alarms_only_restricted_menu", alarmsOnlyList, menuId = restrictedBondedId)

    /** Каталог карточек: сопряжение группой сверху, остальные — в порядке появления. */
    @Test
    fun cardCatalogGroups() = render("15_card_catalog_groups", list)

    /** Никого в сопряжении — список без заголовков групп. */
    @Test
    fun noPairingNoHeaders() = render(
        "16_no_pairing_no_headers",
        list.copy(
            devices = LCEState.Content(
                devices.filterNot { it is DeviceUiItem.Ble && it.mode == ScannedDeviceMode.PAIRING },
            ),
        ),
    )

    @Test
    fun iosUuid() = render("17_ios_uuid", base.copy(devices = LCEState.Content(iosDevices)))

    @Test
    fun splitComSelected() = render("18_split_com_selected", list.copy(selectedId = "/dev/cu.usbserial-1420"))

    @Test
    fun connecting() = render("13_connecting", list.copy(step = ScanStep.Connecting(devices[2])))
}
