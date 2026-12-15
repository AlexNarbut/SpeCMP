package ru.alarmtrade.specmp.feature.fastmount.di

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.specmp.core.common.ServerBaseUrl
import ru.alarmtrade.specmp.feature.fastmount.data.datasource.FastMountDataSource
import ru.alarmtrade.specmp.feature.fastmount.data.datasource.SpecialistFastMountDataSource
import ru.alarmtrade.specmp.feature.fastmount.data.repository.SpecialistFastMountRepository
import ru.alarmtrade.specmp.feature.fastmount.domain.repository.FastMountRepository
import ru.alarmtrade.specmp.feature.fastmount.ui.presentation.screen.master.FastMountViewModel

val fastMountModule = module {
    // Ленивые провайдеры: недоступный на платформе интерактор не должен ронять создание источника.
    single<FastMountDataSource> {
        SpecialistFastMountDataSource(
            fastMount = { get() },
            configurations = { get() },
            deviceInformation = { get() },
            verification = { get() },
            firmwareFiles = { get() },
            files = { get() },
        )
    }
    singleOf(::SpecialistFastMountRepository) bind FastMountRepository::class

    viewModel {
        FastMountViewModel(
            deviceSession = get(),
            repository = get(),
            passports = get(),
            programMode = get(),
            disarm = get(),
            dispatchers = get(),
            speaker = get(),
            handsFree = get(),
            htmlBaseUrl = get<ServerBaseUrl>().value,
        )
    }
}
