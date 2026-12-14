package ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.vehicle_common_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.vehicle_common_btn_close
import ru.alarmtrade.specmp.core.localization.resources.vehicle_mismatch_btn_confirm
import ru.alarmtrade.specmp.core.localization.resources.vehicle_mismatch_msg_text
import ru.alarmtrade.specmp.core.localization.resources.vehicle_mismatch_title_dialog
import ru.alarmtrade.specmp.core.localization.resources.vehicle_notes_item_title_details_num
import ru.alarmtrade.specmp.core.localization.resources.vehicle_notes_title_important
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.sheet.CmpBottomSheet
import ru.alarmtrade.specmp.core.ui.view.text.CmpHtmlText
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.core.ui.view.text.isCmpSimpleHtml
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.VehicleTestTags
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.CardActions
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.HtmlSource
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.VehicleDialog

@Composable
internal fun VehicleDialogs(dialog: VehicleDialog, notes: List<String>, wide: Boolean, actions: CardActions) {
    when (dialog) {
        is VehicleDialog.CapabilityNote -> CapabilityNote(dialog, wide, actions.onDialogDismiss, actions.onHtmlOpen)

        VehicleDialog.Notes -> NotesSheet(notes, wide, actions.onDialogDismiss, actions.onHtmlOpen)

        is VehicleDialog.CanMismatch -> CmpDialog(
            onDismissRequest = actions.onDialogDismiss,
            icon = CmpIcons.Warning.imageVector(),
            title = {
                CmpText(
                    text = stringResource(Strings.string.vehicle_mismatch_title_dialog),
                    style = CmpTextStyle.Headline1,
                )
            },
            text = {
                CmpText(
                    text = stringResource(
                        Strings.string.vehicle_mismatch_msg_text,
                        dialog.car.canCode,
                        dialog.firmwareCanCode,
                    ),
                    style = CmpTextStyle.Paragraph2,
                )
            },
            dismissButton = {
                CmpButton(
                    text = stringResource(Strings.string.vehicle_common_btn_cancel),
                    onClick = actions.onDialogDismiss,
                    type = CmpButtonType.Tertiary,
                )
            },
            confirmButton = {
                CmpButton(
                    text = stringResource(Strings.string.vehicle_mismatch_btn_confirm),
                    onClick = actions.onMismatchConfirm,
                    modifier = Modifier.testTag(VehicleTestTags.MISMATCH_CONFIRM),
                    type = CmpButtonType.Accent,
                )
            },
        )
    }
}

@Composable
private fun CapabilityNote(
    dialog: VehicleDialog.CapabilityNote,
    wide: Boolean,
    onDismiss: () -> Unit,
    onOpenDetails: (HtmlSource) -> Unit,
) {
    val note = dialog.capability.note.orEmpty()
    val simple = remember(note) { isCmpSimpleHtml(note) }
    NoteSheet(title = capabilityTitle(dialog.kind), wide = wide, onDismiss = onDismiss) {
        if (simple) {
            CmpHtmlText(html = note, style = CmpTextStyle.Paragraph2)
        } else {
            HtmlDetailsItem(
                onClick = { onOpenDetails(HtmlSource.Capability(dialog.kind)) },
                modifier = Modifier.testTag(VehicleTestTags.capabilityDetails(dialog.kind.name.lowercase())),
            )
        }
    }
}

@Composable
private fun NotesSheet(notes: List<String>, wide: Boolean, onDismiss: () -> Unit, onOpenDetails: (HtmlSource) -> Unit) {
    val simple = remember(notes) { notes.map(::isCmpSimpleHtml) }
    val detailedCount = simple.count { !it }
    NoteSheet(
        title = stringResource(Strings.string.vehicle_notes_title_important),
        wide = wide,
        onDismiss = onDismiss,
        icon = CmpIcons.PriorityHigh,
    ) {
        var detailedPosition = 0
        notes.forEachIndexed { index, note ->
            if (simple[index]) {
                CmpHtmlText(html = note, style = CmpTextStyle.Paragraph2)
            } else {
                detailedPosition++
                HtmlDetailsItem(
                    onClick = { onOpenDetails(HtmlSource.Note(index)) },
                    title = if (detailedCount > 1) {
                        stringResource(Strings.string.vehicle_notes_item_title_details_num, detailedPosition)
                    } else {
                        null
                    },
                    modifier = Modifier.testTag(VehicleTestTags.noteDetails(index)),
                )
            }
        }
    }
}

/** Примечание целиком: на узком окне — лист снизу, на широком — диалог. */
@Composable
private fun NoteSheet(
    title: String,
    wide: Boolean,
    onDismiss: () -> Unit,
    icon: CmpIcons? = null,
    body: @Composable () -> Unit,
) {
    val heading: @Composable () -> Unit = {
        CmpRow(
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let { CmpIcon(icon = it, contentDescription = null, tint = CmpTheme.colors.warningDefault) }
            CmpText(text = title, style = CmpTextStyle.Headline1)
        }
    }
    val content: @Composable () -> Unit = {
        CmpColumn(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) { body() }
    }
    if (wide) {
        CmpDialog(
            onDismissRequest = onDismiss,
            title = heading,
            text = content,
            confirmButton = {
                CmpButton(
                    text = stringResource(Strings.string.vehicle_common_btn_close),
                    onClick = onDismiss,
                    type = CmpButtonType.Tertiary,
                )
            },
        )
    } else {
        CmpBottomSheet(onDismissRequest = onDismiss) {
            CmpColumn(
                modifier = Modifier.fillMaxWidth().padding(
                    start = CmpSpacing.screenPaddingH,
                    end = CmpSpacing.screenPaddingH,
                    bottom = CmpSpacing.screenPaddingBottom,
                ),
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            ) {
                heading()
                CmpBox(modifier = Modifier.weight(1f, fill = false)) { content() }
                CmpButton(
                    text = stringResource(Strings.string.vehicle_common_btn_close),
                    onClick = onDismiss,
                    fullWidth = true,
                    type = CmpButtonType.Primary,
                )
            }
        }
    }
}
