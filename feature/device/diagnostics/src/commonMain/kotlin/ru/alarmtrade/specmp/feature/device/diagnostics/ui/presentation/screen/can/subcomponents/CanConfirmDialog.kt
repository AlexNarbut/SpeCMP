package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.subcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_send
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_format_confirm_title
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_msg_confirm_move
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_msg_confirm_noise
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanCaution
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.caution

/** Подтверждение команды, которая двигает стёкла, люк, зеркала или громко звучит. */
@Composable
internal fun CanConfirmDialog(command: CanCommand, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val noise = command.caution() == CanCaution.NOISE
    CmpDialog(
        onDismissRequest = onDismiss,
        icon = (if (noise) CmpIcons.VolumeUp else CmpIcons.Warning).imageVector(),
        title = {
            CmpText(
                text = stringResource(
                    Strings.string.diagnostics_can_format_confirm_title,
                    stringResource(command.fullName()),
                ),
                style = CmpTextStyle.Headline2,
            )
        },
        text = {
            CmpText(
                text = stringResource(
                    if (noise) {
                        Strings.string.diagnostics_can_msg_confirm_noise
                    } else {
                        Strings.string.diagnostics_can_msg_confirm_move
                    },
                ),
                style = CmpTextStyle.Paragraph2,
            )
        },
        confirmButton = {
            CmpRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            ) {
                CmpButton(
                    text = stringResource(Strings.string.diagnostics_can_btn_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    type = CmpButtonType.Secondary,
                )
                CmpButton(
                    text = stringResource(Strings.string.diagnostics_can_btn_send),
                    onClick = onConfirm,
                    modifier = Modifier.weight(1f),
                    type = CmpButtonType.Accent,
                )
            }
        },
    )
}
