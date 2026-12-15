package ru.alarmtrade.specmp.feature.mountassistant.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.koin.compose.viewmodel.koinViewModel
import ru.alarmtrade.specmp.core.ui.effect.collectSideEffect
import ru.alarmtrade.specmp.core.ui.navigation.cmpBackTransition
import ru.alarmtrade.specmp.core.ui.navigation.cmpForwardTransition
import ru.alarmtrade.specmp.core.ui.navigation.cmpPredictiveBackTransition
import ru.alarmtrade.specmp.core.ui.navigation.navigateSafe
import ru.alarmtrade.specmp.core.ui.navigation.popSafe
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.AssistantAction
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.FeedCallbacks
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.SearchResultsList
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.DockTile
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.AssistantScreenActions
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.MountAssistantState
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.MountAssistantViewModel
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.voice.VoiceAssistantActions
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.voice.VoiceAssistantEffect
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.voice.VoiceAssistantScreen
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.voice.VoiceAssistantViewModel

@Serializable
@SerialName("mount-assistant.MountAssistantVoiceRoute")
internal data object MountAssistantVoiceRoute : NavKey

@Serializable
@SerialName("mount-assistant.MountAssistantFeedRoute")
internal data object MountAssistantFeedRoute : NavKey

private val navConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(MountAssistantVoiceRoute::class, MountAssistantVoiceRoute.serializer())
            subclass(MountAssistantFeedRoute::class, MountAssistantFeedRoute.serializer())
        }
    }
}

/**
 * Граф ассистента: первым открывается голосовой экран, лента с пультом — поверх него. [resumed] — ассистент ждёт
 * возврата с другого экрана (блок вернулся из загрузчика): сразу лента, итог возврата пишется в неё.
 */
@Composable
fun MountAssistantEntry(
    onBack: () -> Unit,
    onNavigate: (AssistantNavigationTarget) -> Unit,
    resumed: Boolean = false,
) {
    val viewModel = koinViewModel<MountAssistantViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backStack = if (resumed) {
        rememberNavBackStack(navConfig, MountAssistantVoiceRoute, MountAssistantFeedRoute)
    } else {
        rememberNavBackStack(navConfig, MountAssistantVoiceRoute)
    }
    val feedActions = remember(viewModel) { viewModel.screenActions() }
    val pinActions = remember(viewModel) {
        AssistantPinActions(
            onScreenResumed = viewModel::onScreenResumed,
            onDismiss = viewModel::onPinDismiss,
            onSubmit = viewModel::onPinSubmit,
            onBlockDisarm = viewModel::onBlockDisarm,
            onBlockDismiss = viewModel::onBlockDismiss,
        )
    }
    NavDisplay(
        transitionSpec = cmpForwardTransition(),
        popTransitionSpec = cmpBackTransition(),
        predictivePopTransitionSpec = cmpPredictiveBackTransition(),
        backStack = backStack,
        onBack = { if (!backStack.popSafe()) onBack() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider<NavKey> {
            entry<MountAssistantVoiceRoute> {
                AssistantVoiceEntry(
                    assistant = state,
                    onBack = onBack,
                    onOpenFeed = { backStack.navigateSafe(MountAssistantFeedRoute) },
                    onQuery = viewModel::onQueryChange,
                    onTile = { tile ->
                        backStack.navigateSafe(MountAssistantFeedRoute)
                        feedActions.onTile(tile)
                    },
                )
            }
            entry<MountAssistantFeedRoute> {
                AssistantFeedEntry(
                    state = state,
                    sideEffect = viewModel.sideEffect,
                    actions = feedActions,
                    pin = pinActions,
                    onBack = { if (!backStack.popSafe()) onBack() },
                    onNavigate = onNavigate,
                )
            }
        },
    )
}

@Composable
private fun AssistantVoiceEntry(
    assistant: MountAssistantState,
    onBack: () -> Unit,
    onOpenFeed: () -> Unit,
    onQuery: (String) -> Unit,
    onTile: (DockTile) -> Unit,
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
    val facts = assistant.facts
    VoiceAssistantScreen(
        state = state,
        facts = facts,
        actions = actions,
        still = cmpReduceMotion(),
        results = if (facts != null && assistant.query.isNotBlank()) {
            { SearchResultsList(assistant, facts, onTile) }
        } else {
            null
        },
    )
}

private fun MountAssistantViewModel.screenActions(): AssistantScreenActions = AssistantScreenActions(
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
