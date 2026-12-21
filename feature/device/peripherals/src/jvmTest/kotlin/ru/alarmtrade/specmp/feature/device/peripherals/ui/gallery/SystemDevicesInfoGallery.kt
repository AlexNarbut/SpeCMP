package ru.alarmtrade.specmp.feature.device.peripherals.ui.gallery

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralDetails
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralFirmwareRelease
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralInfo
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralLink
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralType
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.SystemPeripheral
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.SystemPeripheralTypes
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system.CatalogCheck
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system.DeviceGroup
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system.DeviceInfoState
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system.FirmwareStep
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system.SystemDevicesActions
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system.SystemDevicesContent
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system.SystemDevicesState
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system.key
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system.summaryOf

/** «Подробнее» после запроса по адресу (макет system-devices); PNG — в `build/state-gallery/peripherals/info`. */
class SystemDevicesInfoGallery {

    private val outDir = File("build/state-gallery/peripherals/info")

    private val tag = device(PeripheralType.TAG, "F6188313125D", PeripheralLink.NEAR, -52, 2.9f)
    private val fob = device(PeripheralType.KEYFOB, "E19428CD0C15", PeripheralLink.NEAR, -61, null)
    private val relay = device(
        PeripheralType.RELAY,
        "D40E6A71B208",
        PeripheralLink.ONLINE,
        -58,
        12.4f,
        PeripheralDetails.Relay(blocked = false, serviceMode = false),
    )
    private val siren = device(
        PeripheralType.RHM,
        "CB31F09A4E77",
        PeripheralLink.ONLINE,
        -64,
        null,
        PeripheralDetails.EngineTemperature(24),
    )
    private val pir = device(
        PeripheralType.PIR_SENSOR,
        "EE7A21C3905B",
        PeripheralLink.ONLINE,
        -55,
        3.01f,
        PeripheralDetails.Pir(index = 2, temperature = 21),
    )
    private val door = device(PeripheralType.DOOR_SENSOR, "F0A3C2185D9E", PeripheralLink.ONLINE, -57, 3.05f)
    private val all = listOf(tag, fob, relay, siren, pir, door)

    private val infos = mapOf(
        tag to info(tag, "BT-760", "2207150042", "2.14"),
        fob to info(fob, "D-030", "2104020871", "1.06"),
        relay to info(relay, "BTR-101", "2301110254", "2.05").copy(voltage = 12.4f),
        siren to info(siren, "RHM-03BT", "2208300119", "1.12").copy(temperature = 24),
        pir to info(pir, "PIR-100", "2302170066", "1.30").copy(voltage = 3.01f, temperature = 21, pirIndex = 2),
        door to info(door, "DMS-100BT", "2210050731", "3.01").copy(voltage = 3.05f, temperature = 19),
    )

    private val latest = mapOf(
        "BT-760" to "2.20",
        "D-030" to "1.08",
        "BTR-101" to "2.05",
        "RHM-03BT" to "1.15",
        "PIR-100" to "1.30",
        "DMS-100BT" to "3.02",
    )

    private val done: SystemDevicesState = run {
        val groups = SystemPeripheralTypes.mapNotNull { type ->
            all.filter { it.type == type }.takeIf { it.isNotEmpty() }?.let { DeviceGroup(type, it) }
        }
        val flat = groups.flatMap { it.devices }
        SystemDevicesState(
            deviceName = "Pandora DX-4GS",
            systemId = 107131,
            firmwareVersion = "3.57",
            bluetoothVersion = "4.35",
            canOpenPairing = true,
            groups = groups,
            devices = flat,
            summary = summaryOf(flat),
            polled = SystemPeripheralTypes.size,
            firstPassDone = true,
        )
    }

    private val found: Map<String, CatalogCheck> =
        latest.mapValues { (_, version) -> CatalogCheck.Found(release(version)) }

    private fun open(
        device: SystemPeripheral,
        info: PeripheralInfo = infos.getValue(device),
        catalog: Map<String, CatalogCheck> = found,
        base: SystemDevicesState = done,
    ) = base.copy(
        selected = device.key,
        detailsOpen = true,
        info = DeviceInfoState.Loaded(device.key, info),
        catalog = catalog,
    )

    private fun render(name: String, state: SystemDevicesState) = StateGallery.render(outDir, name) {
        SystemDevicesContent(state = state, actions = SystemDevicesActions())
    }

    @Test
    fun infoLoading() = render("info_loading", done.copy(selected = tag.key, info = DeviceInfoState.Loading(tag.key)))

    @Test
    fun tagUpdate() = render("sheet_tag_update", open(tag))

    @Test
    fun tagActual() = render("sheet_tag_normal", open(tag, infos.getValue(tag).copy(firmwareVersion = "2.20")))

    @Test
    fun tagChecking() = render("sheet_tag_checking", open(tag, catalog = mapOf("BT-760" to CatalogCheck.Loading)))

    @Test
    fun tagCheckFailed() = render("sheet_tag_check_failed", open(tag, catalog = mapOf("BT-760" to CatalogCheck.Failed)))

    @Test
    fun tagNotFound() = render("sheet_tag_not_found", open(tag, catalog = mapOf("BT-760" to CatalogCheck.NotFound)))

    @Test
    fun tagUnknownVersion() =
        render("sheet_tag_unknown_version", open(tag, infos.getValue(tag).copy(firmwareVersion = null)))

    @Test
    fun tagOffline() {
        val offline = tag.copy(link = PeripheralLink.OFFLINE, signalDbm = null, voltage = null)
        val list = done.copy(devices = done.devices.map { if (it.key == tag.key) offline else it })
            .let { state ->
                state.copy(
                    groups = state.groups.map { g ->
                        g.copy(
                            devices = g.devices.map {
                                if (it.key ==
                                    tag.key
                                ) {
                                    offline
                                } else {
                                    it
                                }
                            },
                        )
                    },
                )
            }
        render(
            "sheet_tag_offline",
            open(offline, PeripheralInfo(tag.address, PeripheralType.TAG, online = false), base = list),
        )
    }

    @Test
    fun tagLargeFont() = StateGallery.render(outDir, "sheet_tag_large") {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = LARGE_FONT)) {
            SystemDevicesContent(state = open(tag), actions = SystemDevicesActions())
        }
    }

    @Test
    fun fob() = render("sheet_fob", open(fob))

    @Test
    fun relay() = render("sheet_relay", open(relay))

    @Test
    fun siren() = render("sheet_siren", open(siren))

    @Test
    fun pir() = render("sheet_pir", open(pir))

    @Test
    fun door() = render("sheet_door", open(door))

    @Test
    fun confirm() = render("confirm_versions", open(tag).copy(firmware = FirmwareStep.Confirm(tag.key)))

    private fun device(
        type: PeripheralType,
        address: String,
        link: PeripheralLink,
        signal: Int?,
        voltage: Float?,
        details: PeripheralDetails? = null,
    ) = SystemPeripheral(type, 1, address, link, signal, voltage, false, details)

    private fun info(device: SystemPeripheral, model: String, serial: String, version: String) =
        PeripheralInfo(device.address, device.type, true, model, serial, version)

    private fun release(version: String) = PeripheralFirmwareRelease(version) { installed -> version > installed }

    private companion object {
        const val LARGE_FONT = 1.6f
    }
}
