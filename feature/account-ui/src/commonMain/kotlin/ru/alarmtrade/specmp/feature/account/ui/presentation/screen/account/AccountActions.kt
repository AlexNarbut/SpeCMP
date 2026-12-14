package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account

import androidx.compose.runtime.Immutable

@Immutable
internal data class AccountActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onRefresh: () -> Unit,
    val onEditName: () -> Unit,
    val onEditPhone: () -> Unit,
    val onEditValueChange: (String) -> Unit,
    val onEditSave: () -> Unit,
    val onEditDismiss: () -> Unit,
    val onChangePassword: () -> Unit,
    val onDeleteClick: () -> Unit,
    val onDeleteAgreeChange: (Boolean) -> Unit,
    val onDeleteConfirm: () -> Unit,
    val onDeleteDismiss: () -> Unit,
)
