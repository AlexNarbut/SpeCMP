package ru.alarmtrade.specmp.feature.authstate.presentation.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.authstate_root_msg_account_deleted
import ru.alarmtrade.specmp.core.ui.effect.collectSideEffect
import ru.alarmtrade.specmp.core.ui.navigation.ViewModelScope
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHost
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarTone
import ru.alarmtrade.specmp.core.ui.view.dialog.rememberCmpSnackbarHostState
import ru.alarmtrade.specmp.feature.authstate.presentation.logic.AuthState
import ru.alarmtrade.specmp.feature.authstate.presentation.logic.AuthStateEffect
import ru.alarmtrade.specmp.feature.authstate.presentation.logic.AuthStateViewModel

@Composable
fun AuthStateNavGraph(
    waitingState: @Composable () -> Unit,
    noAuthState: @Composable () -> Unit,
    authedState: @Composable () -> Unit,
    errorState: @Composable (onRetry: () -> Unit) -> Unit,
) {
    val viewModel = koinViewModel<AuthStateViewModel>()
    val state = viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = rememberCmpSnackbarHostState()
    val scope = rememberCoroutineScope()

    // Снекбар здесь, а не в зоне входа: сообщение о прошлой зоне не должно зависеть от экранов новой.
    viewModel.sideEffect.collectSideEffect { effect ->
        when (effect) {
            AuthStateEffect.AccountDeleted -> scope.launch {
                snackbarHostState.showSnackbar(
                    getString(Strings.string.authstate_root_msg_account_deleted),
                    tone = CmpSnackbarTone.Success,
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = state.value,
            transitionSpec = {
                fadeIn(animationSpec = tween(TRANSITION_DURATION_MILLIS))
                    .togetherWith(fadeOut(animationSpec = tween(TRANSITION_DURATION_MILLIS)))
            },
            label = ANIMATION_LABEL,
        ) { current ->
            when (current.state) {
                AuthState.WAITING -> waitingState()

                // Зона входа — тоже на сессию: формы прошлого входа (регистрация, сброс пароля) не достаются
                // следующему.
                AuthState.NO_AUTH -> ViewModelScope(name = NO_AUTH_SCOPE, scopeKey = current.session) { noAuthState() }

                // Сессия — из target анимации: уходящая при выходе зона дорисовывается со своим хранилищем VM.
                AuthState.AUTHED -> ViewModelScope(name = AUTHED_SCOPE, scopeKey = current.session) { authedState() }

                AuthState.CHECK_FAILED -> errorState(viewModel::onRetry)
            }
        }
        CmpSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing),
        )
    }
}

private const val TRANSITION_DURATION_MILLIS = 220
private const val ANIMATION_LABEL = "AuthStateNavGraph"
private const val NO_AUTH_SCOPE = "auth.no-auth"
private const val AUTHED_SCOPE = "auth.authed"
