package ru.alarmtrade.specmp.feature.account.ui.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import ru.alarmtrade.specmp.core.files.ImagePicker
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.account_main_error_load
import ru.alarmtrade.specmp.core.localization.resources.account_main_msg_password_changed
import ru.alarmtrade.specmp.core.localization.resources.account_main_msg_saved
import ru.alarmtrade.specmp.core.localization.resources.common_error_no_connection
import ru.alarmtrade.specmp.core.ui.effect.collectSideEffect
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarTone
import ru.alarmtrade.specmp.core.ui.view.dialog.rememberCmpSnackbarHostState
import ru.alarmtrade.specmp.feature.account.ui.presentation.avatar.AvatarChangeHost
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountActions
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountContent
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountEffect
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountViewModel

@Composable
internal fun AccountEntry(
    onBack: () -> Unit,
    onChangePassword: () -> Unit,
    passwordChanged: Boolean,
    onPasswordNoticeShow: () -> Unit,
    imagePicker: ImagePicker,
) {
    val viewModel = koinViewModel<AccountViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = rememberCmpSnackbarHostState()
    val scope = rememberCoroutineScope()
    val currentOnBack by rememberUpdatedState(onBack)
    val currentOnChangePassword by rememberUpdatedState(onChangePassword)
    val currentOnNoticeShown by rememberUpdatedState(onPasswordNoticeShow)

    viewModel.sideEffect.collectSideEffect { effect ->
        scope.launch {
            when (effect) {
                AccountEffect.Saved -> snackbarHostState.showSnackbar(
                    getString(Strings.string.account_main_msg_saved),
                    tone = CmpSnackbarTone.Success,
                )

                is AccountEffect.RefreshFailed -> snackbarHostState.showSnackbar(
                    getString(
                        if (effect.failure == AccountFailure.Network) {
                            Strings.string.common_error_no_connection
                        } else {
                            Strings.string.account_main_error_load
                        },
                    ),
                    tone = CmpSnackbarTone.Error,
                )
            }
        }
    }

    // Результат соседнего экрана графа: показать один раз и сбросить флаг.
    LaunchedEffect(passwordChanged) {
        if (passwordChanged) {
            currentOnNoticeShown()
            snackbarHostState.showSnackbar(
                getString(Strings.string.account_main_msg_password_changed),
                tone = CmpSnackbarTone.Success,
            )
        }
    }

    val actions = remember(viewModel) {
        AccountActions(
            onBack = { currentOnBack() },
            onRetry = viewModel::onRetry,
            onRefresh = viewModel::onRefresh,
            onEditName = viewModel::onEditName,
            onEditPhone = viewModel::onEditPhone,
            onEditValueChange = viewModel::onEditValueChange,
            onEditSave = viewModel::onEditSave,
            onEditDismiss = viewModel::onEditDismiss,
            onChangePassword = { currentOnChangePassword() },
            onDeleteClick = viewModel::onDeleteClick,
            onDeleteAgreeChange = viewModel::onDeleteAgreeChange,
            onDeleteConfirm = viewModel::onDeleteConfirm,
            onDeleteDismiss = viewModel::onDeleteDismiss,
        )
    }

    AvatarChangeHost(imagePicker = imagePicker) { photo ->
        AccountContent(state = state, actions = actions, snackbarHostState = snackbarHostState, photo = photo)
    }
}
