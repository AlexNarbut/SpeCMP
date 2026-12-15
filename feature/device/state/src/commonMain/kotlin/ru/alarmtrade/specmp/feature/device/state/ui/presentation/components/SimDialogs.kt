package ru.alarmtrade.specmp.feature.device.state.ui.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.devicestate_sim_btn_ok
import ru.alarmtrade.specmp.core.localization.resources.devicestate_sim_format_balance_title
import ru.alarmtrade.specmp.core.localization.resources.devicestate_sim_format_item
import ru.alarmtrade.specmp.core.localization.resources.devicestate_sim_title_select
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.input.CmpRadioButton
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.state.domain.model.SimBalance
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateDialog

internal const val SIM_ITEM_TAG_PREFIX = "devicestate_sim_"
internal const val SIM_BALANCE_OK_TAG = "devicestate_sim_balance_ok"

/** Ответ о балансе ждёт, пока закрыт другой диалог экрана. */
@Composable
internal fun SimDialogs(
    dialog: CheckStateDialog?,
    balance: SimBalance?,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
    onBalanceDismiss: () -> Unit,
) {
    when {
        dialog is CheckStateDialog.SelectSim -> SelectSimSheet(dialog.count, dialog.active, onSelect, onDismiss)
        dialog == null && balance != null -> SimBalanceDialog(balance, onBalanceDismiss)
    }
}

@Composable
private fun SelectSimSheet(count: Int, active: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    PanelSheet(title = stringResource(Strings.string.devicestate_sim_title_select), onDismiss = onDismiss) {
        repeat(count) { index ->
            CmpRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = CmpSize.buttonL)
                    .selectable(selected = index == active, role = Role.RadioButton, onClick = { onSelect(index) })
                    .testTag(SIM_ITEM_TAG_PREFIX + index),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            ) {
                CmpRadioButton(selected = index == active, onClick = null)
                CmpText(
                    text = stringResource(Strings.string.devicestate_sim_format_item, index + 1),
                    style = CmpTextStyle.Paragraph1,
                )
            }
        }
    }
}

@Composable
private fun SimBalanceDialog(balance: SimBalance, onDismiss: () -> Unit) {
    CmpDialog(
        onDismissRequest = onDismiss,
        title = {
            CmpText(
                text = stringResource(Strings.string.devicestate_sim_format_balance_title, balance.simNumber),
                style = CmpTextStyle.Headline2,
            )
        },
        text = { CmpText(text = balance.text, style = CmpTextStyle.Paragraph2) },
        confirmButton = {
            CmpButton(
                text = stringResource(Strings.string.devicestate_sim_btn_ok),
                onClick = onDismiss,
                modifier = Modifier.testTag(SIM_BALANCE_OK_TAG),
                type = CmpButtonType.Accent,
            )
        },
    )
}
