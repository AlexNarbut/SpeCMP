package ru.alarmtrade.specmp.feature.account.ui.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import ru.alarmtrade.specmp.core.ui.effect.collectSideEffect
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password.PasswordActions
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password.PasswordEffect
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password.PasswordScreen
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password.PasswordViewModel

@Composable
internal fun PasswordEntry(onClose: () -> Unit, onChange: () -> Unit) {
    val viewModel = koinViewModel<PasswordViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnClose by rememberUpdatedState(onClose)
    val currentOnChanged by rememberUpdatedState(onChange)

    viewModel.sideEffect.collectSideEffect { effect ->
        when (effect) {
            PasswordEffect.Close -> currentOnClose()
            PasswordEffect.Changed -> currentOnChanged()
        }
    }

    val actions = remember(viewModel) {
        PasswordActions(
            onBack = viewModel::onBack,
            onValueChange = viewModel::onValueChange,
            onVisibilityToggle = viewModel::onVisibilityToggle,
            onSubmit = viewModel::onSubmit,
        )
    }

    PasswordScreen(state = state, actions = actions)
}
