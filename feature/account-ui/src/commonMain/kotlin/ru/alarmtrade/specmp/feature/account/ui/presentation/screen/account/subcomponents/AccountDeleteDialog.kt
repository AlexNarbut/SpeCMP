package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.subcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.account_delete_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.account_delete_btn_delete
import ru.alarmtrade.specmp.core.localization.resources.account_delete_error_failed
import ru.alarmtrade.specmp.core.localization.resources.account_delete_label_agree
import ru.alarmtrade.specmp.core.localization.resources.account_delete_loading_delete
import ru.alarmtrade.specmp.core.localization.resources.account_delete_msg
import ru.alarmtrade.specmp.core.localization.resources.account_delete_title
import ru.alarmtrade.specmp.core.localization.resources.common_error_no_connection
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.input.CmpCheckbox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.account.ui.presentation.AccountTags
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountActions
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountDelete

@Composable
internal fun AccountDeleteDialog(delete: AccountDelete, actions: AccountActions) {
    CmpDialog(
        onDismissRequest = actions.onDeleteDismiss,
        title = { CmpText(text = stringResource(Strings.string.account_delete_title), style = CmpTextStyle.Headline1) },
        text = { DeleteBody(delete, actions.onDeleteAgreeChange) },
        confirmButton = {
            CmpButton(
                text = stringResource(Strings.string.account_delete_btn_delete),
                onClick = actions.onDeleteConfirm,
                type = CmpButtonType.Danger,
                size = CmpButtonSize.S,
                enabled = delete.agreed,
                loading = delete.deleting,
                loadingText = stringResource(Strings.string.account_delete_loading_delete),
                modifier = Modifier.testTag(AccountTags.DELETE_CONFIRM),
            )
        },
        dismissButton = {
            CmpButton(
                text = stringResource(Strings.string.account_delete_btn_cancel),
                onClick = actions.onDeleteDismiss,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
                enabled = !delete.deleting,
                modifier = Modifier.testTag(AccountTags.DELETE_CANCEL),
            )
        },
    )
}

@Composable
private fun DeleteBody(delete: AccountDelete, onAgreeChange: (Boolean) -> Unit) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
        CmpText(text = stringResource(Strings.string.account_delete_msg), style = CmpTextStyle.Paragraph2)
        CmpRow(
            modifier = Modifier
                .fillMaxWidth()
                .cmpPressable(
                    onClick = { onAgreeChange(!delete.agreed) },
                    enabled = !delete.deleting,
                    shape = RoundedCornerShape(CmpRadius.cardSmall),
                    role = Role.Checkbox,
                )
                .semantics { toggleableState = ToggleableState(delete.agreed) }
                .testTag(AccountTags.DELETE_AGREE),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CmpCheckbox(checked = delete.agreed, onCheckedChange = null, enabled = !delete.deleting)
            CmpText(
                text = stringResource(Strings.string.account_delete_label_agree),
                style = CmpTextStyle.Headline3,
                modifier = Modifier.weight(1f),
            )
        }
        delete.failure?.let { failure ->
            CmpBanner(
                text = stringResource(
                    if (failure == AccountFailure.Network) {
                        Strings.string.common_error_no_connection
                    } else {
                        Strings.string.account_delete_error_failed
                    },
                ),
                tone = CmpBannerTone.Error,
                icon = if (failure == AccountFailure.Network) CmpIcons.WifiOff else CmpIcons.ErrorOutline,
                compact = true,
            )
        }
    }
}
