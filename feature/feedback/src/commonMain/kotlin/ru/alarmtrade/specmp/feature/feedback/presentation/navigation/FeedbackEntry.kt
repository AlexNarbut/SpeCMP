@file:Suppress("MatchingDeclarationName")

package ru.alarmtrade.specmp.feature.feedback.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel
import ru.alarmtrade.specmp.core.ui.effect.collectSideEffect
import ru.alarmtrade.specmp.feature.feedback.presentation.model.FeedbackActions
import ru.alarmtrade.specmp.feature.feedback.presentation.screen.feedback.FeedbackEffect
import ru.alarmtrade.specmp.feature.feedback.presentation.screen.feedback.FeedbackScreen
import ru.alarmtrade.specmp.feature.feedback.presentation.screen.feedback.FeedbackViewModel

@Serializable
@SerialName("feedback.FeedbackRoute")
data object FeedbackRoute : NavKey

@Composable
fun FeedbackEntry(onBack: () -> Unit) {
    val viewModel = koinViewModel<FeedbackViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)

    viewModel.sideEffect.collectSideEffect { effect ->
        when (effect) {
            FeedbackEffect.Close -> currentOnBack()
        }
    }

    val actions = remember(viewModel) {
        FeedbackActions(
            onBack = viewModel::onBack,
            onRatingChange = viewModel::onRatingChange,
            onTextChange = viewModel::onTextChange,
            onSubmit = viewModel::onSubmit,
            onDone = viewModel::onDone,
            onLeaveConfirm = viewModel::onLeaveConfirm,
            onLeaveDismiss = viewModel::onLeaveDismiss,
        )
    }

    FeedbackScreen(state = state, actions = actions)
}
