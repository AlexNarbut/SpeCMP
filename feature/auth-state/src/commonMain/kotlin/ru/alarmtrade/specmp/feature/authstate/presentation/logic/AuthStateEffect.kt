package ru.alarmtrade.specmp.feature.authstate.presentation.logic

sealed interface AuthStateEffect {
    data object AccountDeleted : AuthStateEffect
}
