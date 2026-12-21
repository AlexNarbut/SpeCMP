package ru.alarmtrade.specmp.di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.specmp.feature.device.peripherals.domain.repository.PeripheralFirmwareCatalogRepository
import ru.alarmtrade.specmp.peripherals.AppPeripheralFirmwareCatalogRepository

/** «Устройства системы» не зависят от фичи прошивок: каталог прошивок для них связывает корень. */
val peripheralsPortsModule = module {
    singleOf(::AppPeripheralFirmwareCatalogRepository) bind PeripheralFirmwareCatalogRepository::class
}
