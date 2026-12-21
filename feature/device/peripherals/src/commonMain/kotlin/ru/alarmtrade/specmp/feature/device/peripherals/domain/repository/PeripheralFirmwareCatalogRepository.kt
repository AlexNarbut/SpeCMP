package ru.alarmtrade.specmp.feature.device.peripherals.domain.repository

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralFirmwareRelease

/** Каталог прошивок сервера; реализация — в корне приложения (фича прошивок от периферии не зависит). */
interface PeripheralFirmwareCatalogRepository {
    /** Свежая прошивка по модели из ответа устройства; `null` — модели нет в каталоге или прошивок у неё нет. */
    suspend fun latest(model: String): Response<PeripheralFirmwareRelease?>
}
