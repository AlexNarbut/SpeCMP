package ru.alarmtrade.specmp.feature.device.presentation.core.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.settings_common_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.settings_common_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.settings_unit_btn_replace
import ru.alarmtrade.specmp.core.localization.resources.settings_unit_msg_progress
import ru.alarmtrade.specmp.core.localization.resources.settings_unit_msg_read_error
import ru.alarmtrade.specmp.core.localization.resources.settings_unit_msg_replace
import ru.alarmtrade.specmp.core.localization.resources.settings_unit_title_progress
import ru.alarmtrade.specmp.core.localization.resources.settings_unit_title_read_error
import ru.alarmtrade.specmp.core.localization.resources.settings_unit_title_replace
import ru.alarmtrade.specmp.core.localization.resources.settings_unit_title_replacing
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.progress.CmpLinearProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/** Чтение настроек блока ([replacing] — чтение и замена ими конфигурации); [onCancel] `null` — без отмены. */
@Composable
fun UnitSettingsProgressDialog(deviceName: String, replacing: Boolean, onCancel: (() -> Unit)?) {
    val title = if (replacing) {
        Strings.string.settings_unit_title_replacing
    } else {
        Strings.string.settings_unit_title_progress
    }
    CmpDialog(
        onDismissRequest = {},
        title = { CmpText(text = stringResource(title), style = CmpTextStyle.Headline1) },
        text = {
            CmpColumn(
                modifier = Modifier.testTag(ConfigurationTestTags.UNIT_PROGRESS),
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
            ) {
                CmpLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                CmpText(
                    text = stringResource(Strings.string.settings_unit_msg_progress, deviceName),
                    style = CmpTextStyle.Paragraph2,
                )
            }
        },
        confirmButton = {
            onCancel?.let {
                CmpButton(
                    text = stringResource(Strings.string.settings_common_btn_cancel),
                    onClick = it,
                    type = CmpButtonType.Tertiary,
                    size = CmpButtonSize.S,
                    modifier = Modifier.testTag(ConfigurationTestTags.UNIT_CANCEL),
                )
            }
        },
    )
}

@Composable
fun UnitSettingsReadErrorDialog(deviceName: String, onRetry: () -> Unit, onDismiss: () -> Unit) {
    CmpDialog(
        onDismissRequest = onDismiss,
        title = {
            CmpText(
                text = stringResource(Strings.string.settings_unit_title_read_error),
                style = CmpTextStyle.Headline1,
            )
        },
        text = {
            CmpText(
                text = stringResource(Strings.string.settings_unit_msg_read_error, deviceName),
                style = CmpTextStyle.Paragraph2,
            )
        },
        confirmButton = {
            CmpButton(
                text = stringResource(Strings.string.settings_common_btn_retry),
                onClick = onRetry,
                type = CmpButtonType.Accent,
                size = CmpButtonSize.S,
                modifier = Modifier.testTag(ConfigurationTestTags.UNIT_RETRY),
            )
        },
        dismissButton = {
            CmpButton(
                text = stringResource(Strings.string.settings_common_btn_cancel),
                onClick = onDismiss,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
            )
        },
    )
}

@Composable
fun ReplaceWithUnitDialog(name: String, deviceName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    CmpDialog(
        onDismissRequest = onDismiss,
        title = {
            CmpText(text = stringResource(Strings.string.settings_unit_title_replace), style = CmpTextStyle.Headline1)
        },
        text = {
            CmpText(
                text = stringResource(Strings.string.settings_unit_msg_replace, name, deviceName),
                style = CmpTextStyle.Paragraph2,
            )
        },
        confirmButton = {
            CmpButton(
                text = stringResource(Strings.string.settings_unit_btn_replace),
                onClick = onConfirm,
                type = CmpButtonType.Danger,
                size = CmpButtonSize.S,
                modifier = Modifier.testTag(ConfigurationTestTags.UNIT_REPLACE_CONFIRM),
            )
        },
        dismissButton = {
            CmpButton(
                text = stringResource(Strings.string.settings_common_btn_cancel),
                onClick = onDismiss,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
            )
        },
    )
}
