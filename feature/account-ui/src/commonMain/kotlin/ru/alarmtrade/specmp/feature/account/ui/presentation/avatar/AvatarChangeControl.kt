package ru.alarmtrade.specmp.feature.account.ui.presentation.avatar

import androidx.compose.runtime.Immutable

/** Смена аватара для того, кто его рисует: тап, идёт ли загрузка, текст ошибки и её закрытие. */
@Immutable
data class AvatarChangeControl(
    val onClick: () -> Unit,
    val isUploading: Boolean,
    val error: String?,
    val onErrorDismiss: () -> Unit,
)
