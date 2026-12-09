package ru.alarmtrade.specmp.feature.device.diagnostics.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.can.CanDiagnosticsDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.can.SpecialistCanDiagnosticsDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.can.SpecialistCanDiagnosticsRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanDiagnosticsRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanViewModel

internal val canModule = module {
    // Ленивый провайдер: недоступный на платформе интерактор не должен ронять создание источника.
    single<CanDiagnosticsDataSource> { SpecialistCanDiagnosticsDataSource(alarmDevice = { get() }) }
    singleOf(::SpecialistCanDiagnosticsRepository) bind CanDiagnosticsRepository::class
    viewModelOf(::CanViewModel)
}
