package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account

import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure

internal sealed interface AccountEffect {
    data object Saved : AccountEffect

    data class RefreshFailed(val failure: AccountFailure) : AccountEffect
}
