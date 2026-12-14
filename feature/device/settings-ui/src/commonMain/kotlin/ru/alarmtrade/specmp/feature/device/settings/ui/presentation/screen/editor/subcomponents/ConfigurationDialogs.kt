package ru.alarmtrade.specmp.feature.device.settings.ui.presentation.screen.editor.subcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.settings_apply_msg
import ru.alarmtrade.specmp.core.localization.resources.settings_apply_title
import ru.alarmtrade.specmp.core.localization.resources.settings_common_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.settings_common_btn_close
import ru.alarmtrade.specmp.core.localization.resources.settings_common_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.settings_common_value_source_cloud
import ru.alarmtrade.specmp.core.localization.resources.settings_common_value_source_file
import ru.alarmtrade.specmp.core.localization.resources.settings_common_value_source_mine
import ru.alarmtrade.specmp.core.localization.resources.settings_editor_btn_save
import ru.alarmtrade.specmp.core.localization.resources.settings_exit_btn_dont_save
import ru.alarmtrade.specmp.core.localization.resources.settings_exit_msg_save
import ru.alarmtrade.specmp.core.localization.resources.settings_exit_msg_save_as
import ru.alarmtrade.specmp.core.localization.resources.settings_exit_title_save
import ru.alarmtrade.specmp.core.localization.resources.settings_form_title_new
import ru.alarmtrade.specmp.core.localization.resources.settings_load_btn_other
import ru.alarmtrade.specmp.core.localization.resources.settings_load_error_file
import ru.alarmtrade.specmp.core.localization.resources.settings_load_error_file_title
import ru.alarmtrade.specmp.core.localization.resources.settings_load_error_mismatch
import ru.alarmtrade.specmp.core.localization.resources.settings_load_error_mismatch_title
import ru.alarmtrade.specmp.core.localization.resources.settings_load_error_other
import ru.alarmtrade.specmp.core.localization.resources.settings_load_error_other_title
import ru.alarmtrade.specmp.core.localization.resources.settings_load_hint
import ru.alarmtrade.specmp.core.localization.resources.settings_load_subtitle_cloud
import ru.alarmtrade.specmp.core.localization.resources.settings_load_subtitle_defaults
import ru.alarmtrade.specmp.core.localization.resources.settings_load_subtitle_file
import ru.alarmtrade.specmp.core.localization.resources.settings_load_subtitle_mine
import ru.alarmtrade.specmp.core.localization.resources.settings_load_title
import ru.alarmtrade.specmp.core.localization.resources.settings_load_title_defaults
import ru.alarmtrade.specmp.core.localization.resources.settings_menu_item_save_mine
import ru.alarmtrade.specmp.core.localization.resources.settings_mismatch_btn_continue
import ru.alarmtrade.specmp.core.localization.resources.settings_mismatch_msg
import ru.alarmtrade.specmp.core.localization.resources.settings_mismatch_title
import ru.alarmtrade.specmp.core.localization.resources.settings_overwrite_btn
import ru.alarmtrade.specmp.core.localization.resources.settings_overwrite_msg
import ru.alarmtrade.specmp.core.localization.resources.settings_overwrite_title
import ru.alarmtrade.specmp.core.localization.resources.settings_save_error_msg
import ru.alarmtrade.specmp.core.localization.resources.settings_save_error_title
import ru.alarmtrade.specmp.core.localization.resources.settings_save_subtitle_file
import ru.alarmtrade.specmp.core.localization.resources.settings_save_subtitle_mine
import ru.alarmtrade.specmp.core.localization.resources.settings_save_title
import ru.alarmtrade.specmp.core.localization.resources.settings_savewrite_btn_save
import ru.alarmtrade.specmp.core.localization.resources.settings_savewrite_btn_write
import ru.alarmtrade.specmp.core.localization.resources.settings_savewrite_msg
import ru.alarmtrade.specmp.core.localization.resources.settings_savewrite_title
import ru.alarmtrade.specmp.core.localization.resources.settings_saving_title
import ru.alarmtrade.specmp.core.localization.resources.settings_writeunit_btn_write
import ru.alarmtrade.specmp.core.localization.resources.settings_writeunit_msg
import ru.alarmtrade.specmp.core.localization.resources.settings_writeunit_title
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.progress.CmpLinearProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.presentation.core.components.ConfigurationInfoDialog
import ru.alarmtrade.specmp.feature.device.presentation.core.components.ConfigurationOptionRow
import ru.alarmtrade.specmp.feature.device.presentation.core.components.ConfigurationOptionsPanel
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.SettingsTestTags
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.screen.editor.LoadErrorKind
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.screen.editor.LoadSourceKind
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.screen.editor.SaveForm
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.screen.editor.SaveTarget

@Composable
internal fun LoadSourcesPanel(
    deviceName: String,
    wide: Boolean,
    onPick: (LoadSourceKind) -> Unit,
    onDismiss: () -> Unit,
) {
    ConfigurationOptionsPanel(
        title = stringResource(Strings.string.settings_load_title),
        wide = wide,
        onDismiss = onDismiss,
        footer = stringResource(Strings.string.settings_load_hint),
    ) {
        ConfigurationOptionRow(
            icon = CmpIcons.Inventory2,
            title = stringResource(Strings.string.settings_common_value_source_mine),
            subtitle = stringResource(Strings.string.settings_load_subtitle_mine, deviceName),
            onClick = { onPick(LoadSourceKind.MINE) },
            modifier = Modifier.testTag(SettingsTestTags.loadSource(LoadSourceKind.MINE)),
        )
        ConfigurationOptionRow(
            icon = CmpIcons.Cloud,
            title = stringResource(Strings.string.settings_common_value_source_cloud),
            subtitle = stringResource(Strings.string.settings_load_subtitle_cloud),
            onClick = { onPick(LoadSourceKind.CLOUD) },
            modifier = Modifier.testTag(SettingsTestTags.loadSource(LoadSourceKind.CLOUD)),
        )
        ConfigurationOptionRow(
            icon = CmpIcons.Description,
            title = stringResource(Strings.string.settings_common_value_source_file),
            subtitle = stringResource(Strings.string.settings_load_subtitle_file),
            onClick = { onPick(LoadSourceKind.FILE) },
            modifier = Modifier.testTag(SettingsTestTags.loadSource(LoadSourceKind.FILE)),
        )
        ConfigurationOptionRow(
            icon = CmpIcons.Factory,
            title = stringResource(Strings.string.settings_load_title_defaults),
            subtitle = stringResource(Strings.string.settings_load_subtitle_defaults, deviceName),
            onClick = { onPick(LoadSourceKind.DEFAULTS) },
            modifier = Modifier.testTag(SettingsTestTags.loadSource(LoadSourceKind.DEFAULTS)),
        )
    }
}

@Composable
internal fun SaveTargetsPanel(deviceName: String, wide: Boolean, onPick: (SaveTarget) -> Unit, onDismiss: () -> Unit) {
    ConfigurationOptionsPanel(
        title = stringResource(Strings.string.settings_save_title),
        wide = wide,
        onDismiss = onDismiss,
    ) {
        ConfigurationOptionRow(
            icon = CmpIcons.Inventory2,
            title = stringResource(Strings.string.settings_common_value_source_mine),
            subtitle = stringResource(Strings.string.settings_save_subtitle_mine, deviceName),
            onClick = { onPick(SaveTarget.MINE) },
            modifier = Modifier.testTag(SettingsTestTags.saveTarget(SaveTarget.MINE)),
        )
        ConfigurationOptionRow(
            icon = CmpIcons.Description,
            title = stringResource(Strings.string.settings_common_value_source_file),
            subtitle = stringResource(Strings.string.settings_save_subtitle_file),
            onClick = { onPick(SaveTarget.FILE) },
            modifier = Modifier.testTag(SettingsTestTags.saveTarget(SaveTarget.FILE)),
        )
    }
}

@Composable
internal fun SaveFormDialog(form: SaveForm, actions: TransferActions) {
    ConfigurationInfoDialog(
        title = stringResource(Strings.string.settings_form_title_new),
        name = form.name,
        description = form.description,
        deviceName = form.deviceName,
        onChange = actions.onSaveFormChange,
        onConfirm = actions.onSaveFormSubmit,
        onDismiss = actions.onSaveFormDismiss,
    )
}

@Composable
internal fun ModelMismatchDialog(
    sourceDeviceName: String,
    deviceName: String,
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
) {
    CmpDialog(
        onDismissRequest = onDismiss,
        title = { DialogTitle(text = stringResource(Strings.string.settings_mismatch_title), onClose = onDismiss) },
        text = {
            CmpText(
                text = stringResource(Strings.string.settings_mismatch_msg, sourceDeviceName, deviceName),
                style = CmpTextStyle.Paragraph2,
            )
        },
        confirmButton = {
            CmpButton(
                text = stringResource(Strings.string.settings_mismatch_btn_continue),
                onClick = onContinue,
                modifier = Modifier.testTag(SettingsTestTags.MISMATCH_CONTINUE),
                type = CmpButtonType.Accent,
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
internal fun LoadErrorDialog(kind: LoadErrorKind, onOtherSource: () -> Unit, onDismiss: () -> Unit) {
    val (title, text) = when (kind) {
        LoadErrorKind.MISMATCH ->
            Strings.string.settings_load_error_mismatch_title to Strings.string.settings_load_error_mismatch

        LoadErrorKind.FILE -> Strings.string.settings_load_error_file_title to Strings.string.settings_load_error_file

        LoadErrorKind.OTHER ->
            Strings.string.settings_load_error_other_title to
                Strings.string.settings_load_error_other
    }
    CmpDialog(
        onDismissRequest = onDismiss,
        title = { DialogTitle(text = stringResource(title), onClose = onDismiss) },
        text = { CmpText(text = stringResource(text), style = CmpTextStyle.Paragraph2) },
        confirmButton = {
            CmpButton(
                text = stringResource(Strings.string.settings_load_btn_other),
                onClick = onOtherSource,
                type = CmpButtonType.Accent,
            )
        },
        dismissButton = {
            CmpButton(
                text = stringResource(Strings.string.settings_common_btn_close),
                onClick = onDismiss,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
            )
        },
    )
}

@Composable
internal fun SaveErrorDialog(onRetry: () -> Unit, onDismiss: () -> Unit) {
    CmpDialog(
        onDismissRequest = onDismiss,
        title = { DialogTitle(text = stringResource(Strings.string.settings_save_error_title), onClose = onDismiss) },
        text = {
            CmpText(text = stringResource(Strings.string.settings_save_error_msg), style = CmpTextStyle.Paragraph2)
        },
        confirmButton = {
            CmpButton(
                text = stringResource(Strings.string.settings_common_btn_retry),
                onClick = onRetry,
                type = CmpButtonType.Accent,
            )
        },
        dismissButton = {
            CmpButton(
                text = stringResource(Strings.string.settings_common_btn_close),
                onClick = onDismiss,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
            )
        },
    )
}

@Composable
internal fun OverwriteDialog(fileName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    CmpDialog(
        onDismissRequest = onDismiss,
        title = { DialogTitle(text = stringResource(Strings.string.settings_overwrite_title), onClose = onDismiss) },
        text = {
            CmpText(
                text = stringResource(Strings.string.settings_overwrite_msg, fileName),
                style = CmpTextStyle.Paragraph2,
            )
        },
        confirmButton = {
            CmpButton(
                text = stringResource(Strings.string.settings_overwrite_btn),
                onClick = onConfirm,
                modifier = Modifier.testTag(SettingsTestTags.OVERWRITE_CONFIRM),
                type = CmpButtonType.Accent,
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
internal fun SaveAndWriteDialog(deviceName: String, onChoice: (thenWrite: Boolean) -> Unit, onDismiss: () -> Unit) {
    CmpDialog(
        onDismissRequest = onDismiss,
        title = { DialogTitle(text = stringResource(Strings.string.settings_savewrite_title), onClose = onDismiss) },
        text = {
            CmpText(
                text = stringResource(Strings.string.settings_savewrite_msg, deviceName),
                style = CmpTextStyle.Paragraph2,
            )
        },
        confirmButton = {
            CmpColumn(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            ) {
                CmpButton(
                    text = stringResource(Strings.string.settings_savewrite_btn_write),
                    onClick = { onChoice(true) },
                    modifier = Modifier.fillMaxWidth().testTag(SettingsTestTags.SAVE_WRITE_CONFIRM),
                    type = CmpButtonType.Accent,
                )
                CmpButton(
                    text = stringResource(Strings.string.settings_savewrite_btn_save),
                    onClick = { onChoice(false) },
                    type = CmpButtonType.Secondary,
                    modifier = Modifier.fillMaxWidth().testTag(SettingsTestTags.SAVE_WRITE_ONLY),
                )
                CmpButton(
                    text = stringResource(Strings.string.settings_common_btn_cancel),
                    onClick = onDismiss,
                    type = CmpButtonType.Tertiary,
                    size = CmpButtonSize.S,
                    modifier = Modifier.testTag(SettingsTestTags.SAVE_WRITE_CANCEL),
                )
            }
        },
    )
}

@Composable
internal fun WriteUnchangedDialog(deviceName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    CmpDialog(
        onDismissRequest = onDismiss,
        title = { DialogTitle(text = stringResource(Strings.string.settings_writeunit_title), onClose = onDismiss) },
        text = {
            CmpText(
                text = stringResource(Strings.string.settings_writeunit_msg, deviceName),
                style = CmpTextStyle.Paragraph2,
            )
        },
        confirmButton = {
            CmpButton(
                text = stringResource(Strings.string.settings_writeunit_btn_write),
                onClick = onConfirm,
                modifier = Modifier.testTag(SettingsTestTags.WRITE_UNCHANGED_CONFIRM),
                type = CmpButtonType.Accent,
            )
        },
        dismissButton = {
            CmpButton(
                text = stringResource(Strings.string.settings_common_btn_cancel),
                onClick = onDismiss,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
                modifier = Modifier.testTag(SettingsTestTags.WRITE_UNCHANGED_CANCEL),
            )
        },
    )
}

@Composable
internal fun ExitSaveDialog(
    changed: Int,
    saveAs: Boolean,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
) {
    CmpDialog(
        onDismissRequest = onDismiss,
        title = { DialogTitle(text = stringResource(Strings.string.settings_exit_title_save), onClose = onDismiss) },
        text = {
            CmpText(
                text = stringResource(
                    if (saveAs) Strings.string.settings_exit_msg_save_as else Strings.string.settings_exit_msg_save,
                    changed,
                ),
                style = CmpTextStyle.Paragraph2,
            )
        },
        confirmButton = {
            CmpColumn(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            ) {
                CmpButton(
                    text = stringResource(
                        if (saveAs) {
                            Strings.string.settings_menu_item_save_mine
                        } else {
                            Strings.string.settings_editor_btn_save
                        },
                    ),
                    onClick = onSave,
                    icon = if (saveAs) CmpIcons.Inventory2 else null,
                    modifier = Modifier.fillMaxWidth().testTag(SettingsTestTags.EXIT_SAVE),
                    type = CmpButtonType.Accent,
                )
                CmpButton(
                    text = stringResource(Strings.string.settings_exit_btn_dont_save),
                    onClick = onDiscard,
                    type = CmpButtonType.Secondary,
                    modifier = Modifier.fillMaxWidth().testTag(SettingsTestTags.EXIT_DISCARD),
                )
                CmpButton(
                    text = stringResource(Strings.string.settings_common_btn_cancel),
                    onClick = onDismiss,
                    type = CmpButtonType.Tertiary,
                    size = CmpButtonSize.S,
                )
            }
        },
    )
}

@Composable
internal fun TransferProgressDialog(applying: Boolean) {
    CmpDialog(
        onDismissRequest = {},
        title = {
            CmpText(
                text = stringResource(
                    if (applying) Strings.string.settings_apply_title else Strings.string.settings_saving_title,
                ),
                style = CmpTextStyle.Headline1,
            )
        },
        text = {
            CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
                CmpLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                if (applying) {
                    CmpText(
                        text = stringResource(Strings.string.settings_apply_msg),
                        style = CmpTextStyle.Paragraph2,
                    )
                }
            }
        },
        confirmButton = {},
    )
}
