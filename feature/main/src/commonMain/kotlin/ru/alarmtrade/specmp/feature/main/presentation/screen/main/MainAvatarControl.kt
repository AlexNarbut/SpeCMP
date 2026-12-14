package ru.alarmtrade.specmp.feature.main.presentation.screen.main

import androidx.compose.runtime.Immutable

/**
 * Смена аватара в шапке шторки; логику и диалоги даёт `composeApp` слотом (см. `MainNavGraph`): тап, идёт ли
 * загрузка, текст ошибки и её закрытие.
 */
@Immutable
data class MainAvatarControl(
    val onClick: () -> Unit,
    val isUploading: Boolean,
    val error: String?,
    val onErrorDismiss: () -> Unit,
)
