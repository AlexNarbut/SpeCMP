package ru.alarmtrade.specmp.feature.vehicle.domain.model

enum class VehicleCatalog { ALL, WITH_CONFIGURATIONS }

/** Тип устройства, под который фильтруется каталог, когда блок не подключён. */
enum class VehicleDeviceType { ALARM, MICROBOT }

sealed interface VehicleDeviceFilter {
    data class Type(val type: VehicleDeviceType) : VehicleDeviceFilter

    /** Модель блока (`systemName`, например `DX-9X`): подсистемы берутся по ней с сервера. */
    data class Device(val deviceName: String) : VehicleDeviceFilter
}

/**
 * [groups] пустой — без фильтра функций. [canCode] — CAN-код блока (`0213`): сервер отдаёт марки, модели и
 * комплектации только с этим кодом; `null` или пустой — без фильтра.
 */
data class CatalogQuery(
    val catalog: VehicleCatalog,
    val device: VehicleDeviceFilter?,
    val groups: Set<CarFeatureGroup> = emptySet(),
    val canCode: String? = null,
)
