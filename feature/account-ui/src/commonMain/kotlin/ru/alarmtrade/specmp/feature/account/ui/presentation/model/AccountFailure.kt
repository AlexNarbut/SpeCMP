package ru.alarmtrade.specmp.feature.account.ui.presentation.model

import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.appError

internal enum class AccountFailure {
    Network,
    Failed,
    ;

    companion object {
        fun from(error: Throwable): AccountFailure = when (error.appError) {
            ApiError.NoConnection, ApiError.Timeout -> Network
            else -> Failed
        }
    }
}
