package ru.alarmtrade.specmp.feature.feedback.presentation.model

import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.appError

internal enum class FeedbackFailure {
    Network,
    Send,
    ;

    companion object {
        fun from(error: Throwable): FeedbackFailure = when (error.appError) {
            ApiError.NoConnection, ApiError.Timeout -> Network
            else -> Send
        }
    }
}
