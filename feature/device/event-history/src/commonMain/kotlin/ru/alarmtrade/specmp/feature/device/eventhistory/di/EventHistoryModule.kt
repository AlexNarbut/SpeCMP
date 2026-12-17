package ru.alarmtrade.specmp.feature.device.eventhistory.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.specmp.feature.device.eventhistory.data.datasource.EventHistoryDataSource
import ru.alarmtrade.specmp.feature.device.eventhistory.data.datasource.SpecialistEventHistoryDataSource
import ru.alarmtrade.specmp.feature.device.eventhistory.data.repository.SpecialistEventHistoryRepository
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.repository.EventHistoryRepository
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryViewModel

val eventHistoryModule = module {
    // Ленивый провайдер: недоступный на платформе интерактор не должен ронять создание источника.
    single<EventHistoryDataSource> { SpecialistEventHistoryDataSource(alarmDevice = { get() }) }
    singleOf(::SpecialistEventHistoryRepository) bind EventHistoryRepository::class
    viewModelOf(::EventHistoryViewModel)
}
