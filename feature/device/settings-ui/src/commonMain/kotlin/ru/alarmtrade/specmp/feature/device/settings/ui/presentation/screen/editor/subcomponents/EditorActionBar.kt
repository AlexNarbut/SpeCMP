package ru.alarmtrade.specmp.feature.device.settings.ui.presentation.screen.editor.subcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.settings_discard_btn_keep
import ru.alarmtrade.specmp.core.localization.resources.settings_discard_msg
import ru.alarmtrade.specmp.core.localization.resources.settings_discard_title
import ru.alarmtrade.specmp.core.localization.resources.settings_editor_btn_discard
import ru.alarmtrade.specmp.core.localization.resources.settings_editor_btn_save
import ru.alarmtrade.specmp.core.localization.resources.settings_editor_btn_write
import ru.alarmtrade.specmp.core.localization.resources.settings_editor_label_changed
import ru.alarmtrade.specmp.core.localization.resources.settings_editor_label_changed_as_new
import ru.alarmtrade.specmp.core.localization.resources.settings_menu_item_save_mine
import ru.alarmtrade.specmp.core.localization.resources.settings_menu_item_write_device
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.badge.CmpDot
import ru.alarmtrade.specmp.core.ui.view.banner.CmpActionBar
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.SettingsTestTags
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.screen.editor.BarMain
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.screen.editor.BarState

/**
 * Нижняя панель редактора: при правках — строка «Изменено: N» с «Отменить изменения»; под ней главная кнопка (на узком
 * экране тянется, «Записать в блок» — кнопкой-иконкой) или, на широком, кнопки с подписями справа.
 */
@Composable
internal fun EditorActionBar(
    bar: BarState,
    changedCount: Int,
    readOnly: Boolean,
    wide: Boolean,
    actions: TransferActions,
) {
    CmpActionBar(navigationBarPadding = false) {
        CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
            if (bar.changed) ChangesLine(changedCount, readOnly, actions.onDiscardRequest)
            CmpRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val main = bar.main.label()
                val mainIcon = bar.main.icon()
                val writeLabel = stringResource(Strings.string.settings_menu_item_write_device)
                if (wide) {
                    if (bar.writeToDevice) {
                        CmpButton(
                            text = writeLabel,
                            onClick = actions.onWriteToDevice,
                            type = CmpButtonType.Secondary,
                            icon = CmpIcons.Upload,
                            size = CmpButtonSize.M,
                            modifier = Modifier.testTag(SettingsTestTags.BAR_WRITE_DEVICE),
                        )
                    }
                    CmpButton(
                        text = stringResource(main),
                        onClick = actions.onBarAction,
                        type = CmpButtonType.Accent,
                        icon = mainIcon,
                        size = CmpButtonSize.M,
                        modifier = Modifier.testTag(SettingsTestTags.WRITE),
                    )
                } else {
                    CmpButton(
                        text = stringResource(main),
                        onClick = actions.onBarAction,
                        type = CmpButtonType.Accent,
                        icon = mainIcon,
                        size = CmpButtonSize.M,
                        fullWidth = true,
                        modifier = Modifier.weight(1f).testTag(SettingsTestTags.WRITE),
                    )
                    if (bar.writeToDevice) {
                        CmpButton(
                            icon = CmpIcons.Upload,
                            contentDescription = writeLabel,
                            onClick = actions.onWriteToDevice,
                            type = CmpButtonType.Secondary,
                            size = CmpButtonSize.M,
                            modifier = Modifier.testTag(SettingsTestTags.BAR_WRITE_DEVICE),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangesLine(changedCount: Int, readOnly: Boolean, onDiscard: () -> Unit) {
    val colors = CmpTheme.colors
    val changed = stringResource(Strings.string.settings_editor_label_changed, changedCount)
    val line = if (readOnly) {
        stringResource(Strings.string.settings_editor_label_changed_as_new, changedCount)
    } else {
        changed
    }
    // Счётчик выделяется в переведённой фразе целиком: порядок частей фразы задаёт перевод.
    val text = buildAnnotatedString {
        val start = line.indexOf(changed)
        if (start < 0) {
            append(line)
        } else {
            append(line.substring(0, start))
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.foregroundOnDarkPrimaryDefault)) {
                append(changed)
            }
            append(line.substring(start + changed.length))
        }
    }
    CmpRow(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        CmpDot()
        CmpText(
            text = text,
            style = CmpTextStyle.Paragraph3,
            color = colors.foregroundOnDarkSecondaryDefault,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        CmpButton(
            icon = CmpIcons.Replay,
            contentDescription = stringResource(Strings.string.settings_editor_btn_discard),
            onClick = onDiscard,
            type = CmpButtonType.Tertiary,
            size = CmpButtonSize.S,
            modifier = Modifier.testTag(SettingsTestTags.BAR_DISCARD),
        )
    }
}

private fun BarMain.label(): StringResource = when (this) {
    BarMain.WRITE -> Strings.string.settings_editor_btn_write
    BarMain.SAVE -> Strings.string.settings_editor_btn_save
    BarMain.SAVE_TO_MINE -> Strings.string.settings_menu_item_save_mine
    BarMain.WRITE_TO_DEVICE -> Strings.string.settings_menu_item_write_device
}

private fun BarMain.icon(): CmpIcons = when (this) {
    BarMain.WRITE, BarMain.WRITE_TO_DEVICE -> CmpIcons.Upload
    BarMain.SAVE -> CmpIcons.Save
    BarMain.SAVE_TO_MINE -> CmpIcons.Inventory2
}

@Composable
internal fun DiscardChangesDialog(changed: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    CmpDialog(
        onDismissRequest = onDismiss,
        title = { DialogTitle(text = stringResource(Strings.string.settings_discard_title), onClose = onDismiss) },
        text = {
            CmpText(
                text = pluralStringResource(Strings.plurals.settings_discard_msg, changed, changed),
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
                    text = stringResource(Strings.string.settings_editor_btn_discard),
                    onClick = onConfirm,
                    type = CmpButtonType.Accent,
                    modifier = Modifier.fillMaxWidth().testTag(SettingsTestTags.DISCARD_CONFIRM),
                )
                CmpButton(
                    text = stringResource(Strings.string.settings_discard_btn_keep),
                    onClick = onDismiss,
                    type = CmpButtonType.Tertiary,
                    size = CmpButtonSize.S,
                    modifier = Modifier.testTag(SettingsTestTags.DISCARD_KEEP),
                )
            }
        },
    )
}
