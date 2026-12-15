package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.subcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.account_edit_a11y_close
import ru.alarmtrade.specmp.core.localization.resources.account_edit_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.account_edit_btn_save
import ru.alarmtrade.specmp.core.localization.resources.account_edit_error_name_empty
import ru.alarmtrade.specmp.core.localization.resources.account_edit_error_name_long
import ru.alarmtrade.specmp.core.localization.resources.account_edit_error_phone
import ru.alarmtrade.specmp.core.localization.resources.account_edit_error_save
import ru.alarmtrade.specmp.core.localization.resources.account_edit_hint_phone
import ru.alarmtrade.specmp.core.localization.resources.account_edit_label_name
import ru.alarmtrade.specmp.core.localization.resources.account_edit_label_phone
import ru.alarmtrade.specmp.core.localization.resources.account_edit_loading_save
import ru.alarmtrade.specmp.core.localization.resources.account_edit_title_name
import ru.alarmtrade.specmp.core.localization.resources.account_edit_title_phone
import ru.alarmtrade.specmp.core.localization.resources.common_error_no_connection
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.input.CmpPhoneField
import ru.alarmtrade.specmp.core.ui.view.input.CmpTextField
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.sheet.CmpAdaptiveSheet
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.account.ui.presentation.AccountTags
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountActions
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountEdit
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountEditError
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountField

private val DialogWidth = 480.dp

@Composable
internal fun AccountEditSheet(edit: AccountEdit, actions: AccountActions, compact: Boolean) {
    CmpAdaptiveSheet(onDismissRequest = actions.onEditDismiss, maxWidth = DialogWidth) {
        AccountEditForm(edit = edit, actions = actions, compact = compact)
    }
}

@Composable
internal fun AccountEditForm(edit: AccountEdit, actions: AccountActions, compact: Boolean) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    val save = KeyboardActions(onDone = { actions.onEditSave() })
    CmpColumn(
        modifier = Modifier.fillMaxWidth().padding(
            start = CmpSpacing.space24,
            end = CmpSpacing.space24,
            bottom = CmpSpacing.space24,
        ),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
    ) {
        CmpRow(verticalAlignment = Alignment.CenterVertically) {
            CmpText(
                text = stringResource(
                    if (edit.field == AccountField.Name) {
                        Strings.string.account_edit_title_name
                    } else {
                        Strings.string.account_edit_title_phone
                    },
                ),
                style = CmpTextStyle.Headline1,
                modifier = Modifier.weight(1f),
            )
            if (compact) {
                CmpIconButton(
                    onClick = actions.onEditDismiss,
                    icon = CmpIcons.Close,
                    contentDescription = stringResource(Strings.string.account_edit_a11y_close),
                    enabled = !edit.saving,
                )
            }
        }
        val error = edit.shownError
        val supporting: @Composable () -> Unit = {
            when {
                error != null -> CmpText(text = error.text(), style = CmpTextStyle.Paragraph3)

                edit.field == AccountField.Phone -> CmpText(
                    text = stringResource(Strings.string.account_edit_hint_phone),
                    style = CmpTextStyle.Paragraph3,
                )
            }
        }
        val fieldModifier = Modifier.fillMaxWidth().focusRequester(focus).testTag(AccountTags.EDIT_FIELD)
        if (edit.field == AccountField.Name) {
            CmpTextField(
                value = edit.value,
                onValueChange = actions.onEditValueChange,
                label = stringResource(Strings.string.account_edit_label_name),
                singleLine = true,
                enabled = !edit.saving,
                isError = error != null,
                supportingText = if (error != null) supporting else null,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = save,
                modifier = fieldModifier,
            )
        } else {
            CmpPhoneField(
                digits = edit.value,
                onDigitsChange = actions.onEditValueChange,
                label = stringResource(Strings.string.account_edit_label_phone),
                enabled = !edit.saving,
                isError = error != null,
                supportingText = supporting,
                imeAction = ImeAction.Done,
                keyboardActions = save,
                modifier = fieldModifier,
            )
        }
        edit.failure?.let { failure ->
            CmpBanner(
                text = stringResource(
                    if (failure == AccountFailure.Network) {
                        Strings.string.common_error_no_connection
                    } else {
                        Strings.string.account_edit_error_save
                    },
                ),
                tone = CmpBannerTone.Error,
                icon = if (failure == AccountFailure.Network) CmpIcons.WifiOff else CmpIcons.ErrorOutline,
                compact = true,
            )
        }
        CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
            if (!compact) {
                CmpButton(
                    text = stringResource(Strings.string.account_edit_btn_cancel),
                    onClick = actions.onEditDismiss,
                    type = CmpButtonType.Tertiary,
                    size = CmpButtonSize.L,
                    enabled = !edit.saving,
                    modifier = Modifier.weight(1f).testTag(AccountTags.EDIT_CANCEL),
                )
            }
            CmpButton(
                text = stringResource(Strings.string.account_edit_btn_save),
                onClick = actions.onEditSave,
                type = CmpButtonType.Accent,
                size = CmpButtonSize.L,
                enabled = edit.changed,
                loading = edit.saving,
                loadingText = stringResource(Strings.string.account_edit_loading_save),
                modifier = Modifier.weight(1f).testTag(AccountTags.EDIT_SAVE),
            )
        }
    }
}

@Composable
private fun AccountEditError.text(): String = stringResource(
    when (this) {
        AccountEditError.NameEmpty -> Strings.string.account_edit_error_name_empty
        AccountEditError.NameTooLong -> Strings.string.account_edit_error_name_long
        AccountEditError.Phone -> Strings.string.account_edit_error_phone
    },
)
