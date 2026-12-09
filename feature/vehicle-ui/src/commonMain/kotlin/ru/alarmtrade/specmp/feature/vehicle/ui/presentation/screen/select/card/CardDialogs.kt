package ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.card

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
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
internal fun VehicleDialogs(dialog: VehicleDialog, wide: Boolean, actions: CardActions) {
    when (dialog) {
        is VehicleDialog.CapabilityNote -> CapabilityNote(dialog, wide, actions.onDialogDismiss, actions.onHtmlOpen)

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
    val title = capabilityTitle(dialog.kind)
    val note = dialog.capability.note.orEmpty()
    val simple = remember(note) { isCmpSimpleHtml(note) }
    val body: @Composable () -> Unit = {
        if (simple) {
            CmpHtmlText(html = note, style = CmpTextStyle.Paragraph2)
        } else {
            HtmlDetailsItem(
                onClick = { onOpenDetails(HtmlSource.Capability(dialog.kind)) },
                modifier = Modifier.testTag(VehicleTestTags.capabilityDetails(dialog.kind.name.lowercase())),
            )
        }
    }
    if (wide) {
        CmpDialog(
            onDismissRequest = onDismiss,
            title = { CmpText(text = title, style = CmpTextStyle.Headline1) },
            text = body,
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
                CmpText(text = title, style = CmpTextStyle.Headline1)
                body()
                CmpRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CmpButton(
                        text = stringResource(Strings.string.vehicle_common_btn_close),
                        onClick = onDismiss,
                        fullWidth = true,
                    )
                }
            }
        }
    }
}
