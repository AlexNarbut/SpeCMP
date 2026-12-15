package ru.alarmtrade.specmp.feature.device.diagnostics.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.ClimateTemperatureDiagnosticCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.climate.ClimateDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.climate.SpecialistClimateDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.climate.SpecialistClimateRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.ClimateViewModel

internal val climateModule = module {
    // Ленивый провайдер: недоступный на платформе интерактор не должен ронять создание источника.
    single<ClimateDataSource> { SpecialistClimateDataSource(alarmDevice = { get() }) }
    singleOf(::SpecialistClimateRepository) bind ClimateRepository::class
    viewModel {
        ClimateViewModel(
            deviceSession = get(),
            repository = get(),
            dispatchers = get(),
            temperatureRange = ClimateTemperatureDiagnosticCommand.TEMPERATURE_RANGE,
        )
    }
}
