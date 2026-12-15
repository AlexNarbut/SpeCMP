package ru.alarmtrade.specmp.feature.mountassistantv2.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel
import ru.alarmtrade.specmp.core.ui.effect.collectSideEffect
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.DeviceFacts
import ru.alarmtrade.specmp.feature.mountassistantv2.presentation.screen.voice.VoiceAssistantActions
import ru.alarmtrade.specmp.feature.mountassistantv2.presentation.screen.voice.VoiceAssistantEffect
import ru.alarmtrade.specmp.feature.mountassistantv2.presentation.screen.voice.VoiceAssistantScreen
import ru.alarmtrade.specmp.feature.mountassistantv2.presentation.screen.voice.VoiceAssistantViewModel

@Composable
fun VoiceAssistantEntry(
    facts: DeviceFacts?,
    onBack: () -> Unit,
    onOpenFeed: () -> Unit,
    onQuery: (String) -> Unit,
    results: (@Composable () -> Unit)? = null,
) {
    val viewModel = koinViewModel<VoiceAssistantViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    viewModel.sideEffect.collectSideEffect { effect ->
        when (effect) {
            is VoiceAssistantEffect.Search -> onQuery(effect.query)
            VoiceAssistantEffect.OpenFeed -> onOpenFeed()
        }
    }
    val actions = remember(viewModel, onBack) {
        VoiceAssistantActions(
            onBack = onBack,
            onFeed = viewModel::onFeedClick,
            onMic = viewModel::onMicClick,
            onHoldStart = viewModel::onHoldStart,
            onHoldEnd = viewModel::onHoldEnd,
            onCancel = viewModel::onCancelClick,
            onText = viewModel::onTextClick,
            onRetry = viewModel::onRetryClick,
            onAddMore = viewModel::onAddMoreClick,
            onEdit = viewModel::onEditClick,
            onDraftChange = viewModel::onDraftChange,
            onSend = viewModel::onSendClick,
            onExample = viewModel::onExampleClick,
            onSendRecognized = viewModel::onSendRecognizedClick,
            onPermissionContinue = viewModel::onPermissionContinue,
            onPermissionDismiss = viewModel::onPermissionDismiss,
            onOpenSettings = viewModel::onOpenSettingsClick,
        )
    }
    VoiceAssistantScreen(
        state = state,
        facts = facts,
        actions = actions,
        still = cmpReduceMotion(),
        results = results,
    )
}
