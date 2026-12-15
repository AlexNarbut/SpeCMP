package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordField

@Immutable
internal data class PasswordActions(
    val onBack: () -> Unit,
    val onValueChange: (PasswordField, String) -> Unit,
    val onVisibilityToggle: (PasswordField) -> Unit,
    val onSubmit: () -> Unit,
)
