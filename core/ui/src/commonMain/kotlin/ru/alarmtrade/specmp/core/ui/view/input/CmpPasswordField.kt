package ru.alarmtrade.specmp.core.ui.view.input

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons

/** Пароль с «глазом»: [showDescription]/[hideDescription] — подписи кнопки для доступности. */
@Composable
fun CmpPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    isPasswordVisible: Boolean,
    onPasswordVisibilityChange: () -> Unit,
    showDescription: String,
    hideDescription: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: CmpIcons? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: (@Composable () -> Unit)? = null,
    imeAction: ImeAction = ImeAction.Done,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    containerColor: Color = Color.Unspecified,
) {
    CmpTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        placeholder = placeholder,
        singleLine = true,
        enabled = enabled,
        isError = isError,
        supportingText = supportingText,
        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = keyboardActions,
        leadingIcon = leadingIcon?.let { icon -> { CmpIcon(icon = icon, contentDescription = null) } },
        trailingIcon = {
            CmpIconButton(
                onClick = onPasswordVisibilityChange,
                icon = if (isPasswordVisible) CmpIcons.VisibilityOff else CmpIcons.Visibility,
                contentDescription = if (isPasswordVisible) hideDescription else showDescription,
                enabled = enabled,
            )
        },
        containerColor = containerColor,
    )
}
