package ru.alarmtrade.specmp.feature.appsettings.di

import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import ru.alarmtrade.specmp.feature.appsettings.presentation.screen.settings.AppSettingsViewModel

val appSettingsModule = module {
    viewModel { (bleTransferAvailable: Boolean) ->
        AppSettingsViewModel(get(), get(), get(), get(), get(), get(), get(), bleTransferAvailable)
    }
}
