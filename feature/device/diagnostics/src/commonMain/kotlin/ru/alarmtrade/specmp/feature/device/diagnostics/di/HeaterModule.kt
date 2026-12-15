package ru.alarmtrade.specmp.feature.device.diagnostics.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.heater.HeaterDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.heater.SpecialistHeaterDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.heater.SpecialistHeaterRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.HeaterViewModel

internal val heaterModule = module {
    // Ленивый провайдер: недоступный на платформе интерактор не должен ронять создание источника.
    single<HeaterDataSource> { SpecialistHeaterDataSource(alarmDevice = { get() }) }
    singleOf(::SpecialistHeaterRepository) bind HeaterRepository::class
    viewModelOf(::HeaterViewModel)
}
