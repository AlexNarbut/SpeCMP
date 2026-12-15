package ru.alarmtrade.specmp.feature.device.diagnostics.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.idlespeed.IdleSpeedDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.idlespeed.SpecialistIdleSpeedDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.idlespeed.SpecialistIdleSpeedRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.idlespeed.IdleSpeedRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed.IdleSpeedViewModel

internal val idleSpeedModule = module {
    // Ленивый провайдер: недоступный на платформе интерактор не должен ронять создание источника.
    single<IdleSpeedDataSource> { SpecialistIdleSpeedDataSource(alarmDevice = { get() }) }
    singleOf(::SpecialistIdleSpeedRepository) bind IdleSpeedRepository::class
    viewModelOf(::IdleSpeedViewModel)
}
