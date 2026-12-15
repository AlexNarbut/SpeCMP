package ru.alarmtrade.specmp.feature.communitymaps.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.specmp.core.common.di.appScopeQualifier
import ru.alarmtrade.specmp.core.common.settings.AppSettingsFactory
import ru.alarmtrade.specmp.feature.communitymaps.data.datasource.CommunityMapsDataSource
import ru.alarmtrade.specmp.feature.communitymaps.data.datasource.MapRequestsDataSource
import ru.alarmtrade.specmp.feature.communitymaps.data.datasource.SpecialistCommunityMapsDataSource
import ru.alarmtrade.specmp.feature.communitymaps.data.datasource.SpecialistMapRequestsDataSource
import ru.alarmtrade.specmp.feature.communitymaps.data.repository.SettingsCommunityMapsVehicleRepository
import ru.alarmtrade.specmp.feature.communitymaps.data.repository.SpecialistCommunityMapsRepository
import ru.alarmtrade.specmp.feature.communitymaps.data.repository.SpecialistMapRequestsRepository
import ru.alarmtrade.specmp.feature.communitymaps.data.service.MapRequestDraftControllerImpl
import ru.alarmtrade.specmp.feature.communitymaps.data.service.MapRequestPhotoControllerImpl
import ru.alarmtrade.specmp.feature.communitymaps.data.service.MapRequestWrites
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.CommunityMapsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.CommunityMapsVehicleRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.MapRequestsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestDraftController
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestPhotoController
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestStart
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsViewModel

private const val COMMUNITY_MAPS_PREFERENCES = "community_maps"

val communityMapsModule = module {
    singleOf(::SpecialistCommunityMapsDataSource) bind CommunityMapsDataSource::class
    singleOf(::SpecialistCommunityMapsRepository) bind CommunityMapsRepository::class
    singleOf(::SpecialistMapRequestsDataSource) bind MapRequestsDataSource::class
    singleOf(::SpecialistMapRequestsRepository) bind MapRequestsRepository::class
    single { MapRequestWrites() }
    single<MapRequestDraftController> {
        MapRequestDraftControllerImpl(
            repository = get(),
            writes = get(),
            appScope = get(appScopeQualifier),
            dispatchers = get(),
        )
    }
    single<MapRequestPhotoController> {
        MapRequestPhotoControllerImpl(
            repository = get(),
            writes = get(),
            appScope = get(appScopeQualifier),
            dispatchers = get(),
        )
    }
    single<CommunityMapsVehicleRepository> {
        SettingsCommunityMapsVehicleRepository(get<AppSettingsFactory>().create(COMMUNITY_MAPS_PREFERENCES))
    }
    viewModel { params ->
        CommunityMapsViewModel(
            repository = get(),
            vehicles = get(),
            dispatchers = get(),
            target = params.get(),
        )
    }
    viewModel { MapRequestsViewModel(repository = get(), dispatchers = get()) }
    viewModel { params ->
        val start = params.get<MapRequestStart>()
        MapRequestViewModel(
            repository = get(),
            drafts = get(),
            photos = get(),
            blockCode = get(),
            account = get(),
            clock = get(),
            dispatchers = get(),
            imagePicker = params.get(),
            permissions = get(),
            id = start.id,
            car = start.car,
        )
    }
    viewModel { params -> CommunityMapViewModel(repository = get(), dispatchers = get(), id = params.get()) }
}
