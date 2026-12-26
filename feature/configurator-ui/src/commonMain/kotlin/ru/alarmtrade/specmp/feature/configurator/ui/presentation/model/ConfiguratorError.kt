package ru.alarmtrade.specmp.feature.configurator.ui.presentation.model

import androidx.compose.runtime.Composable
import ru.alarmtrade.specmp.core.common.AppError
import ru.alarmtrade.specmp.core.common.appError
import ru.alarmtrade.specmp.core.ui.error.message

internal sealed interface ConfiguratorError {
    data class Common(val error: AppError) : ConfiguratorError

    data object LoadFailed : ConfiguratorError

    companion object {
        fun from(error: Throwable): ConfiguratorError = error.appError?.let(::Common) ?: LoadFailed
    }
}

/** Причина отказа для пояснения плашки; `null` — своя фраза экрана. */
@Composable
internal fun ConfiguratorError.reason(): String? = (this as? ConfiguratorError.Common)?.error?.message()
