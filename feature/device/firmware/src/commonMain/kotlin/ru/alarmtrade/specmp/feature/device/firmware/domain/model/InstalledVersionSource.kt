package ru.alarmtrade.specmp.feature.device.firmware.domain.model

import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice

/** Откуда известна установленная версия модуля. */
enum class InstalledVersionSource { DEVICE, BLUETOOTH_MODULE, CAN, NONE }

val FirmwareModuleKind.installedVersionSource: InstalledVersionSource
    get() = when (this) {
        FirmwareModuleKind.AlarmMain,
        FirmwareModuleKind.WatchMain,
        FirmwareModuleKind.GpsTracker,
        FirmwareModuleKind.BmwBypass,
        FirmwareModuleKind.RemoteControlMain,
        FirmwareModuleKind.Microbot,
        FirmwareModuleKind.ChargingStationTester,
        -> InstalledVersionSource.DEVICE

        FirmwareModuleKind.BluetoothModule -> InstalledVersionSource.BLUETOOTH_MODULE

        FirmwareModuleKind.CanModule -> InstalledVersionSource.CAN

        FirmwareModuleKind.BatteryCharger,
        FirmwareModuleKind.WatchInterface,
        FirmwareModuleKind.WatchBluetooth,
        FirmwareModuleKind.FuelSensor,
        FirmwareModuleKind.Unknown,
        -> InstalledVersionSource.NONE
    }

/** Версия CAN-прошивки блока — установленная версия CAN-модуля; блок не сообщил — `null`. */
val AlarmDevice.installedCanVersion: String?
    get() = can?.firmwareVersion?.takeIf { it.isNotBlank() }

val FirmwareModuleKind.supportsCanFilter: Boolean
    get() = this == FirmwareModuleKind.AlarmMain || this == FirmwareModuleKind.Microbot ||
        this == FirmwareModuleKind.CanModule

/**
 * CAN-фильтр (CAN-код и версия блока) — у сигнализации, Микробота и CAN-модуля: прошивки остальных модулей к CAN-коду
 * не привязаны.
 */
fun FirmwareModuleKind.canFilter(deviceCan: FirmwareCan?): FirmwareCan? = deviceCan.takeIf { supportsCanFilter }

/** Версия на сервере — обновление, если она новее установленной или установленная неизвестна. */
fun FirmwareVersion.isUpdateFor(installed: String?): Boolean =
    installed == null || version.relationTo(installed) == VersionRelation.Newer
