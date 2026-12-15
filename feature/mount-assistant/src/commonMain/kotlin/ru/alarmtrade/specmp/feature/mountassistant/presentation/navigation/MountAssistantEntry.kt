package ru.alarmtrade.specmp.feature.mountassistant.presentation.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_common_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_common_title
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_confirm_msg_pin_dialog
import ru.alarmtrade.specmp.core.ui.effect.collectSideEffect
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.feature.device.presentation.core.pin.ServicePinDialog
import ru.alarmtrade.specmp.feature.device.presentation.core.pin.ServicePinDialogState
import ru.alarmtrade.specmp.feature.device.presentation.core.programmode.ProgramModeBlockDialog
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.AssistantAction
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.FeedCallbacks
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.DockTile
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.AssistantBody
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.AssistantScreenActions
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.MountAssistantEffect
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.MountAssistantState
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.MountAssistantViewModel

/** Каркас (фон, top bar) — внутри записи навигации: ассистент — раздел графа расширенного монтажа. */
@Composable
fun MountAssistantEntry(onBack: () -> Unit, onNavigate: (AssistantNavigationTarget) -> Unit) {
    val viewModel = koinViewModel<MountAssistantViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    viewModel.sideEffect.collectSideEffect { effect ->
        when (effect) {
            is MountAssistantEffect.Navigate -> onNavigate(effect.target)
            MountAssistantEffect.FocusSearch -> focusRequester.requestFocus()
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onScreenResumed()
        onPauseOrDispose {}
    }
    val actions = remember(viewModel) { viewModel.screenActions() }
    CmpScaffold(
        topBar = {
            CmpTopAppBar(
                title = stringResource(Strings.string.mountassistant_common_title),
                navigationIcon = {
                    CmpIconButton(
                        onClick = onBack,
                        icon = CmpIcons.ArrowBack,
                        contentDescription = stringResource(Strings.string.mountassistant_common_a11y_back),
                    )
                },
            )
        },
    ) { padding ->
        CmpBox(modifier = Modifier.fillMaxSize().padding(padding)) {
            val facts = state.facts
            if (facts != null) {
                AssistantBody(
                    state = state,
                    facts = facts,
                    actions = actions,
                    focusRequester = focusRequester,
                )
            }
        }
    }
    AssistantPrompts(
        state = state,
        onBlockDisarm = viewModel::onBlockDisarm,
        onBlockDismiss = viewModel::onBlockDismiss,
        onPinDismiss = viewModel::onPinDismiss,
        onPinSubmit = viewModel::onPinSubmit,
    )
}

/** Диалоги поверх ленты: блок не готов к режиму программирования, сервисный PIN. */
@Composable
internal fun AssistantPrompts(
    state: MountAssistantState,
    onBlockDisarm: () -> Unit,
    onBlockDismiss: () -> Unit,
    onPinDismiss: () -> Unit,
    onPinSubmit: (String) -> Unit,
) {
    state.block?.let { prompt ->
        ProgramModeBlockDialog(
            state = prompt.dialog,
            onDisarm = onBlockDisarm,
            onDismiss = onBlockDismiss,
            testTagPrefix = "mountassistant_block",
        )
    }
    state.pin?.let { prompt ->
        ServicePinDialog(
            message = stringResource(Strings.string.mountassistant_confirm_msg_pin_dialog),
            state = ServicePinDialogState(
                sending = prompt.sending,
                wrong = prompt.wrongCount > 0,
                wrongCount = prompt.wrongCount,
                lockedFor = prompt.lockedFor,
            ),
            onDismiss = onPinDismiss,
            onSubmit = onPinSubmit,
        )
    }
}

internal fun MountAssistantViewModel.screenActions(): AssistantScreenActions = AssistantScreenActions(
    onTile = ::onTile,
    onTopicBack = ::onTopicBack,
    onQueryChange = ::onQueryChange,
    onSubmit = ::onSearchSubmit,
    onDockToggle = ::onDockToggle,
    onFeedScrolledUp = ::onFeedScrolledUp,
    onHeaderToggle = ::onHeaderToggle,
    onCanUpdate = ::onCanUpdateClick,
    feed = FeedCallbacks(
        onRetry = ::onRetry,
        onModuleArchive = ::onModuleArchiveClick,
        onModuleFlash = ::onModuleFlashClick,
        onEditStart = ::onEditStart,
        onDraftChange = ::onDraftChange,
        onEditCancel = ::onEditCancel,
        onEditNext = ::onEditNext,
        onOpenInSettings = ::onOpenInSettings,
        onWrite = ::onWriteConfirm,
        onWriteCancel = ::onWriteCancel,
        onSourcePick = ::onSourcePick,
        onAction = ::onActionClick,
        onProductOpen = ::onProductOpen,
    ),
)

private fun MountAssistantViewModel.onTile(tile: DockTile) {
    when (tile) {
        is DockTile.Hero -> onActionClick(tile.step.action)
        is DockTile.Topic -> onTopicClick(tile.topic)
        is DockTile.Action -> onActionClick(tile.action)
        is DockTile.Passport -> onActionClick(AssistantAction.MOUNT_PASSPORT)
        is DockTile.Setting -> onSettingPick(tile.setting.id)
        is DockTile.SearchAll -> onSearchSubmit(topic = null)
        is DockTile.ProductNumber -> onProductNumber(tile.number)
    }
}
