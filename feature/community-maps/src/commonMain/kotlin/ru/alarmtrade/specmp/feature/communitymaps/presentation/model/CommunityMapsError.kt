package ru.alarmtrade.specmp.feature.communitymaps.presentation.model

import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.AppError
import ru.alarmtrade.specmp.core.common.appError

internal sealed interface CommunityMapsError {
    data class Common(val error: AppError) : CommunityMapsError

    data object Unknown : CommunityMapsError

    /** Нет связи с сервером, а не ответ сервера с ошибкой. */
    val isOffline: Boolean
        get() = this is Common && (error == ApiError.NoConnection || error == ApiError.Timeout)

    companion object {
        fun from(error: Throwable): CommunityMapsError = error.appError?.let(::Common) ?: Unknown
    }
}
