package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.input.CmpTextField
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.sheet.CmpAdaptiveSheet
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/** Лист точного ввода числа: поле с единицей, подсказка или ошибка под полем, «Отмена» и подтверждение. */
@Composable
internal fun DiagnosticsInputSheet(
    value: String,
    isError: Boolean,
    texts: DiagnosticsInputTexts,
    keyboardType: KeyboardType,
    onChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    CmpAdaptiveSheet(onDismissRequest = onDismiss) {
        DiagnosticsInputContent(value, isError, texts, keyboardType, onChange, onConfirm, onDismiss)
    }
}

@Composable
internal fun DiagnosticsInputContent(
    value: String,
    isError: Boolean,
    texts: DiagnosticsInputTexts,
    keyboardType: KeyboardType,
    onChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    CmpColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CmpSpacing.space16)
            .padding(top = CmpSpacing.space8, bottom = CmpSpacing.space24),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
    ) {
        CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
            CmpText(texts.title, style = CmpTextStyle.Headline1, color = colors.foregroundOnDarkPrimaryDefault)
            CmpText(texts.subtitle, style = CmpTextStyle.Paragraph2, color = colors.foregroundOnDarkSecondaryDefault)
        }
        CmpTextField(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            label = texts.label,
            isError = isError,
            singleLine = true,
            containerColor = colors.backgroundSurfaceCard,
            valueStyle = CmpTextStyle.Accent3,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onConfirm() }),
            trailingIcon = texts.unit?.let { unit ->
                { CmpText(unit, style = CmpTextStyle.Title2, color = colors.foregroundOnDarkSecondaryDefault) }
            },
            supportingText = {
                CmpText(
                    text = if (isError) texts.error else texts.hint,
                    style = if (isError) CmpTextStyle.Headline3 else CmpTextStyle.Paragraph3,
                    color = if (isError) colors.errorDefault else colors.foregroundOnDarkSecondaryDefault,
                )
            },
        )
        CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
            CmpButton(
                text = texts.cancel,
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                type = CmpButtonType.Secondary,
                size = CmpButtonSize.M,
                uppercase = false,
            )
            CmpButton(
                text = texts.confirm,
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                type = CmpButtonType.Accent,
                size = CmpButtonSize.M,
                uppercase = false,
            )
        }
    }
}
