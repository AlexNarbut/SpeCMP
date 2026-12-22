package ru.alarmtrade.specmp.feature.device.peripherals.domain.model

/**
 * Ответ блока «информация об устройстве по адресу» — снимок на момент запроса. Без связи ([online] `false`) блок
 * отвечает нулями: всё, кроме адреса и типа, — `null`.
 */
data class PeripheralInfo(
    val address: String,
    val type: PeripheralType,
    val online: Boolean,
    val model: String? = null,
    val serial: String? = null,
    val firmwareVersion: String? = null,
    val voltage: Float? = null,
    val temperature: Int? = null,
    val triggerCount: Long? = null,
    val fuelLiters: Int? = null,
    val fuelPercent: Int? = null,
    val pirIndex: Int? = null,
)

/** Свежая прошивка модели в каталоге сервера; [isNewerThan] сравнивает с установленной по правилам каталога. */
class PeripheralFirmwareRelease(val version: String, val isNewerThan: (installed: String) -> Boolean)
