package ru.alarmtrade.specmp.feature.account.ui.di

import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import ru.alarmtrade.specmp.feature.account.ui.presentation.avatar.AvatarChangeViewModel
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountViewModel
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password.PasswordViewModel

val accountUiModule = module {
    viewModelOf(::AccountViewModel)
    viewModelOf(::PasswordViewModel)
    // Пикер изображения создаёт экран (rememberImagePicker) и передаёт параметром.
    viewModel { params -> AvatarChangeViewModel(get(), get(), get(), params.get()) }
}
