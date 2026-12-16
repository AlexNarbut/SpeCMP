package ru.alarmtrade.specmp.feature.appsettings.presentation.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.common.ConfigurationLanguage
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.core.localization.AppLocale
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_btn_apply
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_btn_change
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_btn_ok
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_btn_push_rules
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_btn_turn_on
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_error_conf_language
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_hint_conf_language
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_hint_hold
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_hint_secure_ble
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_hint_voice_server
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_hint_voice_server_url
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_label_assistant
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_label_assistant_sound
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_label_assistant_vibration
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_label_conf_language
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_label_hold
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_label_language
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_label_push
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_label_secure_ble
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_label_voice_server
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_label_voice_server_url
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_msg_confirm
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_msg_restart
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_msg_secure_ble_confirm
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_subtitle_secure_ble
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_title
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_title_confirm
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_title_data
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_title_general
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_title_restart
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_title_secure_ble_confirm
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_value_hold_long
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_value_hold_normal
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_value_hold_short
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_value_language_en
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_value_language_ru
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_value_voice_server_sdk
import ru.alarmtrade.specmp.core.localization.resources.appsettings_main_value_voice_server_test
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.input.CmpRadioButton
import ru.alarmtrade.specmp.core.ui.view.input.CmpSwitch
import ru.alarmtrade.specmp.core.ui.view.input.CmpTextField
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListItem
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerKind

private val ContentMaxWidth = 720.dp

@Composable
internal fun AppSettingsScreen(
    state: AppSettingsState,
    actions: AppSettingsActions,
    assistantTools: @Composable () -> Unit = {},
) {
    CmpScaffold(
        topBar = {
            CmpTopAppBar(
                title = stringResource(Strings.string.appsettings_main_title),
                navigationIcon = {
                    CmpIconButton(
                        onClick = actions.onBack,
                        icon = CmpIcons.ArrowBack,
                        contentDescription = stringResource(Strings.string.appsettings_main_a11y_back),
                    )
                },
            )
        },
    ) { padding ->
        val direction = LocalLayoutDirection.current
        CmpAdaptiveBox(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = padding.calculateStartPadding(direction),
                    end = padding.calculateEndPadding(direction),
                ),
        ) { window ->
            val horizontal = if (window.isCompact) CmpSpacing.screenPaddingH else CmpSpacing.screenPaddingHMedium
            Box(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter,
            ) {
                SettingsContent(
                    assistantTools = assistantTools,
                    state = state,
                    actions = actions,
                    modifier = Modifier
                        .widthIn(max = ContentMaxWidth)
                        .fillMaxWidth()
                        .padding(
                            start = horizontal,
                            end = horizontal,
                            top = padding.calculateTopPadding() + CmpSpacing.screenPaddingTop,
                            bottom = padding.calculateBottomPadding() + CmpSpacing.screenPaddingBottom,
                        ),
                )
            }
        }
    }
    AppSettingsDialogs(state.dialog, actions)
}

@Composable
private fun SettingsContent(
    state: AppSettingsState,
    actions: AppSettingsActions,
    modifier: Modifier = Modifier,
    assistantTools: @Composable () -> Unit,
) {
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space32)) {
        SettingsSection(stringResource(Strings.string.appsettings_main_title_general)) {
            LanguageCard(state, actions)
            ConfigurationLanguageCard(state, actions.onConfigurationLanguageSelect)
            if (state.bleTransferAvailable) HoldDurationCard(state.holdDuration, actions.onHoldDurationSelect)
        }
        if (state.bleTransferAvailable) {
            SettingsSection(stringResource(Strings.string.appsettings_main_title_data)) {
                SafeTransferRow(state.bleSafeTransfer, actions.onBleSafeTransferChange)
            }
        }
        SettingsSection(stringResource(Strings.string.appsettings_main_label_push)) {
            CmpListItem(
                title = stringResource(Strings.string.appsettings_main_btn_push_rules),
                onClick = actions.onPushRules,
                modifier = Modifier.fillMaxWidth().testTag("appsettings_push_rules"),
            )
        }
        SettingsSection(stringResource(Strings.string.appsettings_main_label_assistant)) {
            AssistantRows(state, actions)
            assistantTools()
        }
        state.voiceServer?.let { server ->
            SettingsSection(stringResource(Strings.string.appsettings_main_label_voice_server)) {
                VoiceServerCard(server.kind, state.voiceServerUrl, actions)
            }
        }
    }
}

@Composable
private fun VoiceServerCard(kind: VoiceServerKind, url: String, actions: AppSettingsActions) {
    SettingsCard {
        CmpText(
            text = stringResource(Strings.string.appsettings_main_hint_voice_server),
            style = CmpTextStyle.Paragraph2,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            modifier = Modifier.padding(bottom = CmpSpacing.space8),
        )
        VoiceServerKind.entries.forEach { option ->
            OptionRow(
                name = stringResource(
                    when (option) {
                        VoiceServerKind.SDK_STUB -> Strings.string.appsettings_main_value_voice_server_sdk
                        VoiceServerKind.TEST_BACKEND -> Strings.string.appsettings_main_value_voice_server_test
                    },
                ),
                selected = option == kind,
                onClick = { actions.onVoiceServerSelect(option) },
                modifier = Modifier.testTag("appsettings_voice_server_${option.name.lowercase()}"),
            )
        }
        if (kind == VoiceServerKind.TEST_BACKEND) {
            CmpTextField(
                value = url,
                onValueChange = actions.onVoiceServerUrlChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = CmpSpacing.space8)
                    .testTag("appsettings_voice_server_url"),
                label = stringResource(Strings.string.appsettings_main_label_voice_server_url),
                supportingText = {
                    CmpText(
                        text = stringResource(Strings.string.appsettings_main_hint_voice_server_url),
                        style = CmpTextStyle.Additional1,
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
        }
    }
}

@Composable
private fun AssistantRows(state: AppSettingsState, actions: AppSettingsActions) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        SwitchRow(
            name = stringResource(Strings.string.appsettings_main_label_assistant_sound),
            checked = state.assistantSound,
            onToggle = actions.onAssistantSoundToggle,
            modifier = Modifier.testTag("appsettings_assistant_sound"),
        )
        if (state.canVibrate) {
            SwitchRow(
                name = stringResource(Strings.string.appsettings_main_label_assistant_vibration),
                checked = state.assistantVibration,
                onToggle = actions.onAssistantVibrationToggle,
                modifier = Modifier.testTag("appsettings_assistant_vibration"),
            )
        }
    }
}

@Composable
private fun SwitchRow(name: String, checked: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    CmpListItem(
        title = name,
        onClick = { onToggle(!checked) },
        modifier = modifier.fillMaxWidth(),
        trailing = { CmpSwitch(checked = checked, onCheckedChange = onToggle) },
    )
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        CmpText(
            text = title,
            style = CmpTextStyle.Headline1,
            color = CmpTheme.colors.foregroundOnDarkPrimaryDefault,
            modifier = Modifier.padding(bottom = CmpSpacing.space4),
        )
        content()
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    CmpCard(modifier = Modifier.fillMaxWidth()) {
        CmpColumn(modifier = Modifier.fillMaxWidth().padding(CmpSpacing.space16), content = content)
    }
}

@Composable
private fun CardTitle(text: String) {
    CmpText(text = text, style = CmpTextStyle.Headline2, color = CmpTheme.colors.foregroundOnDarkPrimaryDefault)
}

@Composable
private fun LanguageCard(state: AppSettingsState, actions: AppSettingsActions) {
    SettingsCard {
        CardTitle(stringResource(Strings.string.appsettings_main_label_language))
        CmpColumn(modifier = Modifier.padding(top = CmpSpacing.space8)) {
            AppLocale.entries.forEach { locale ->
                OptionRow(
                    name = localeName(locale),
                    selected = locale == state.selected,
                    onClick = { actions.onLocaleSelect(locale) },
                )
            }
        }
        CmpButton(
            text = stringResource(Strings.string.appsettings_main_btn_apply),
            onClick = actions.onApply,
            enabled = state.canApply,
            modifier = Modifier.padding(top = CmpSpacing.space8),
            fullWidth = true,
            type = CmpButtonType.Accent,
        )
    }
}

@Composable
private fun OptionRow(name: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    CmpRow(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CmpSize.buttonL)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
    ) {
        CmpRadioButton(selected = selected, onClick = null)
        CmpText(text = name, style = CmpTextStyle.Paragraph1)
    }
}

@Composable
private fun ConfigurationLanguageCard(state: AppSettingsState, onSelect: (ConfigurationLanguage) -> Unit) {
    SettingsCard {
        CardTitle(stringResource(Strings.string.appsettings_main_label_conf_language))
        CmpText(
            text = stringResource(Strings.string.appsettings_main_hint_conf_language),
            style = CmpTextStyle.Paragraph2,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            modifier = Modifier.padding(top = CmpSpacing.space4, bottom = CmpSpacing.space8),
        )
        ConfigurationLanguage.entries.forEach { language ->
            OptionRow(
                name = languageName(language),
                selected = language == state.configurationLanguage,
                onClick = { onSelect(language) },
                modifier = Modifier.testTag("appsettings_conf_language_${language.name.lowercase()}"),
            )
        }
        if (state.configurationLanguageError) {
            CmpText(
                text = stringResource(Strings.string.appsettings_main_error_conf_language),
                style = CmpTextStyle.Paragraph2,
                color = CmpTheme.colors.errorDefault,
            )
        }
    }
}

@Composable
private fun HoldDurationCard(selected: HoldDuration, onSelect: (HoldDuration) -> Unit) {
    SettingsCard {
        CardTitle(stringResource(Strings.string.appsettings_main_label_hold))
        CmpText(
            text = stringResource(Strings.string.appsettings_main_hint_hold),
            style = CmpTextStyle.Paragraph2,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            modifier = Modifier.padding(top = CmpSpacing.space4, bottom = CmpSpacing.space8),
        )
        HoldDuration.entries.forEach { duration ->
            OptionRow(
                name = holdName(duration),
                selected = duration == selected,
                onClick = { onSelect(duration) },
                modifier = Modifier.testTag("appsettings_hold_${duration.name.lowercase()}"),
            )
        }
    }
}

@Composable
private fun holdName(duration: HoldDuration): String = stringResource(
    when (duration) {
        HoldDuration.SHORT -> Strings.string.appsettings_main_value_hold_short
        HoldDuration.NORMAL -> Strings.string.appsettings_main_value_hold_normal
        HoldDuration.LONG -> Strings.string.appsettings_main_value_hold_long
    },
)

@Composable
private fun SafeTransferRow(enabled: Boolean, onChange: (Boolean) -> Unit) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        CmpListItem(
            title = stringResource(Strings.string.appsettings_main_label_secure_ble),
            subtitle = stringResource(Strings.string.appsettings_main_subtitle_secure_ble),
            titleMaxLines = 2,
            onClick = { onChange(!enabled) },
            modifier = Modifier.fillMaxWidth().testTag("appsettings_secure_ble"),
            trailing = { CmpSwitch(checked = enabled, onCheckedChange = onChange) },
        )
        CmpText(
            text = stringResource(Strings.string.appsettings_main_hint_secure_ble),
            style = CmpTextStyle.Paragraph3,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            modifier = Modifier.padding(horizontal = CmpSpacing.space4),
        )
    }
}

/** Название языка — на нём самом (одинаково в любой локали). */
@Composable
private fun localeName(locale: AppLocale): String = stringResource(
    when (locale) {
        AppLocale.English -> Strings.string.appsettings_main_value_language_en
        AppLocale.Russian -> Strings.string.appsettings_main_value_language_ru
    },
)

@Composable
private fun languageName(language: ConfigurationLanguage): String = stringResource(
    when (language) {
        ConfigurationLanguage.EN -> Strings.string.appsettings_main_value_language_en
        ConfigurationLanguage.RU -> Strings.string.appsettings_main_value_language_ru
    },
)

@Composable
private fun AppSettingsDialogs(dialog: AppSettingsDialog?, actions: AppSettingsActions) {
    when (dialog) {
        null -> Unit

        AppSettingsDialog.CONFIRM -> SettingsDialog(
            title = Strings.string.appsettings_main_title_confirm,
            message = Strings.string.appsettings_main_msg_confirm,
            confirm = Strings.string.appsettings_main_btn_change,
            onConfirm = actions.onConfirm,
            onDismiss = actions.onDialogDismiss,
            dismiss = Strings.string.appsettings_main_btn_cancel,
        )

        AppSettingsDialog.RESTART_MANUALLY -> SettingsDialog(
            title = Strings.string.appsettings_main_title_restart,
            message = Strings.string.appsettings_main_msg_restart,
            confirm = Strings.string.appsettings_main_btn_ok,
            onConfirm = actions.onDialogDismiss,
            onDismiss = actions.onDialogDismiss,
        )

        AppSettingsDialog.BLE_SAFE_TRANSFER_CONFIRM -> SettingsDialog(
            title = Strings.string.appsettings_main_title_secure_ble_confirm,
            message = Strings.string.appsettings_main_msg_secure_ble_confirm,
            confirm = Strings.string.appsettings_main_btn_turn_on,
            onConfirm = actions.onBleSafeTransferConfirm,
            onDismiss = actions.onDialogDismiss,
            dismiss = Strings.string.appsettings_main_btn_cancel,
        )
    }
}

@Composable
private fun SettingsDialog(
    title: StringResource,
    message: StringResource,
    confirm: StringResource,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismiss: StringResource? = null,
) {
    CmpDialog(
        onDismissRequest = onDismiss,
        title = { CmpText(text = stringResource(title), style = CmpTextStyle.Headline1) },
        text = { CmpText(text = stringResource(message), style = CmpTextStyle.Paragraph2) },
        confirmButton = {
            CmpButton(
                text = stringResource(confirm),
                onClick = onConfirm,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
            )
        },
        dismissButton = dismiss?.let {
            {
                CmpButton(
                    text = stringResource(it),
                    onClick = onDismiss,
                    type = CmpButtonType.Tertiary,
                    size = CmpButtonSize.S,
                )
            }
        },
    )
}
