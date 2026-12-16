package ru.alarmtrade.specmp.feature.appsettings.presentation.screen.settings

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.core.common.ConfigurationLanguage
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.core.localization.AppLocale
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerChoice

/**
 * [current] — язык этого запуска, [selected] — выбранный в списке (применяется перезапуском).
 * [configurationLanguage] `null` — ещё читается или не прочитался. [canVibrate] — устройство умеет вибрировать.
 * [voiceServer] `null` — отладочного выбора сервера голоса нет; [voiceServerUrl] — поле адреса тестового бэкенда.
 * [bleTransferAvailable] — на платформе есть подключение по Bluetooth (раздел «Обмен данными»
 * и карточка «Удержание кнопок»).
 */
@Immutable
internal data class AppSettingsState(
    val current: AppLocale,
    val selected: AppLocale = current,
    val dialog: AppSettingsDialog? = null,
    val configurationLanguage: ConfigurationLanguage? = null,
    val configurationLanguageError: Boolean = false,
    val assistantSound: Boolean = true,
    val assistantVibration: Boolean = true,
    val canVibrate: Boolean = false,
    val voiceServer: VoiceServerChoice? = null,
    val voiceServerUrl: String = "",
    val bleTransferAvailable: Boolean = false,
    val bleSafeTransfer: Boolean = false,
    val holdDuration: HoldDuration = HoldDuration.NORMAL,
) {
    val canApply: Boolean get() = selected != current
}

internal enum class AppSettingsDialog {
    CONFIRM,

    /** Язык сохранён и применится, когда пользователь сам перезапустит приложение. */
    RESTART_MANUALLY,

    BLE_SAFE_TRANSFER_CONFIRM,
}
