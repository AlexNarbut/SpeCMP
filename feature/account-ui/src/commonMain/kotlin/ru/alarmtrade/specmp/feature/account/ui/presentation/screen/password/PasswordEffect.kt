package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password

internal sealed interface PasswordEffect {
    data object Close : PasswordEffect

    data object Changed : PasswordEffect
}
