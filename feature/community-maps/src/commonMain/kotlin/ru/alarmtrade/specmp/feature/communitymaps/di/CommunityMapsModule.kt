package ru.alarmtrade.specmp.feature.communitymaps.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.specmp.core.common.settings.AppSettingsFactory
import ru.alarmtrade.specmp.feature.communitymaps.data.datasource.CommunityMapsDataSource
import ru.alarmtrade.specmp.feature.communitymaps.data.datasource.SpecialistCommunityMapsDataSource
import ru.alarmtrade.specmp.feature.communitymaps.data.repository.SettingsCommunityMapsVehicleRepository
import ru.alarmtrade.specmp.feature.communitymaps.data.repository.SpecialistCommunityMapsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.CommunityMapsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.CommunityMapsVehicleRepository
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsViewModel

private const val COMMUNITY_MAPS_PREFERENCES = "community_maps"

val communityMapsModule = module {
    singleOf(::SpecialistCommunityMapsDataSource) bind CommunityMapsDataSource::class
    singleOf(::SpecialistCommunityMapsRepository) bind CommunityMapsRepository::class
    single<CommunityMapsVehicleRepository> {
        SettingsCommunityMapsVehicleRepository(get<AppSettingsFactory>().create(COMMUNITY_MAPS_PREFERENCES))
    }
    viewModel { params ->
        CommunityMapsViewModel(
            deviceSession = get(),
            repository = get(),
            vehicles = get(),
            dispatchers = get(),
            target = params.get(),
        )
    }
    viewModel { params -> CommunityMapViewModel(repository = get(), dispatchers = get(), id = params.get()) }
}
