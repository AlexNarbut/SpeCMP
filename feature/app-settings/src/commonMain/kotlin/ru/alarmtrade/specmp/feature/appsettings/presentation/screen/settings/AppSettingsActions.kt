package ru.alarmtrade.specmp.feature.appsettings.presentation.screen.settings

import ru.alarmtrade.specmp.core.common.ConfigurationLanguage
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.core.localization.AppLocale
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerKind

internal class AppSettingsActions(
    val onBack: () -> Unit,
    val onLocaleSelect: (AppLocale) -> Unit,
    val onApply: () -> Unit,
    val onConfirm: () -> Unit,
    val onDialogDismiss: () -> Unit,
    val onConfigurationLanguageSelect: (ConfigurationLanguage) -> Unit,
    val onPushRules: () -> Unit,
    val onAssistantSoundToggle: (Boolean) -> Unit,
    val onAssistantVibrationToggle: (Boolean) -> Unit,
    val onVoiceServerSelect: (VoiceServerKind) -> Unit,
    val onVoiceServerUrlChange: (String) -> Unit,
    val onBleSafeTransferChange: (Boolean) -> Unit,
    val onBleSafeTransferConfirm: () -> Unit,
    val onHoldDurationSelect: (HoldDuration) -> Unit,
)
