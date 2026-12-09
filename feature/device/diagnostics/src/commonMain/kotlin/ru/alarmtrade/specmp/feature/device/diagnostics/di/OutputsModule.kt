package ru.alarmtrade.specmp.feature.device.diagnostics.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.outputs.OutputsDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.outputs.SpecialistOutputsDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.outputs.SpecialistOutputsDiagnosticsRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputsDiagnosticsRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputsViewModel

internal val outputsModule = module {
    single<OutputsDataSource> { SpecialistOutputsDataSource(alarmDevice = { get() }) }
    singleOf(::SpecialistOutputsDiagnosticsRepository) bind OutputsDiagnosticsRepository::class
    viewModelOf(::OutputsViewModel)
}
