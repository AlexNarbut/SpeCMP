package ru.alarmtrade.specmp.feature.mountassistant.presentation.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_common_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_common_title
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_confirm_msg_pin_dialog
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_search_a11y_hide_keyboard
import ru.alarmtrade.specmp.core.ui.effect.collectSideEffect
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.feature.device.presentation.core.pin.ServicePinDialog
import ru.alarmtrade.specmp.feature.device.presentation.core.pin.ServicePinDialogState
import ru.alarmtrade.specmp.feature.device.presentation.core.programmode.ProgramModeBlockDialog
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.AssistantAction
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.rememberKeyboardOpen
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.DockTile
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.AssistantBody
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.AssistantScreenActions
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.MountAssistantEffect
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.MountAssistantState

/** Лента и пульт ассистента: каркас (фон, top bar) — внутри записи графа ассистента. */
@Composable
internal fun AssistantFeedEntry(
    state: MountAssistantState,
    sideEffect: Flow<MountAssistantEffect>,
    actions: AssistantScreenActions,
    pin: AssistantPinActions,
    onBack: () -> Unit,
    onNavigate: (AssistantNavigationTarget) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val keyboardOpen by rememberKeyboardOpen()
    val hideAction = keyboardOpen && rememberCompactWindow()
    val bodyActions = remember(actions, keyboardController) { actions.hidingKeyboard { keyboardController?.hide() } }
    sideEffect.collectSideEffect { effect ->
        when (effect) {
            is MountAssistantEffect.Navigate -> onNavigate(effect.target)
            MountAssistantEffect.FocusSearch -> focusRequester.requestFocus()
        }
    }
    LifecycleResumeEffect(pin) {
        pin.onScreenResumed()
        onPauseOrDispose {}
    }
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
                actions = {
                    if (hideAction) {
                        val hide = stringResource(Strings.string.mountassistant_search_a11y_hide_keyboard)
                        CmpIconButton(
                            onClick = { keyboardController?.hide() },
                            icon = CmpIcons.KeyboardHide,
                            contentDescription = hide,
                        )
                    }
                },
            )
        },
    ) { padding ->
        CmpBox(modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()) {
            val facts = state.facts
            if (facts != null) {
                AssistantBody(
                    state = state,
                    facts = facts,
                    actions = bodyActions,
                    focusRequester = focusRequester,
                )
            }
        }
    }
    state.block?.let { prompt ->
        ProgramModeBlockDialog(
            state = prompt.dialog,
            onDisarm = pin.onBlockDisarm,
            onDismiss = pin.onBlockDismiss,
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
            onDismiss = pin.onDismiss,
            onSubmit = pin.onSubmit,
        )
    }
}

/** Запрос и действия пульта, кроме входа в тему и «Найти настройку», убирают клавиатуру. */
private fun AssistantScreenActions.hidingKeyboard(hide: () -> Unit): AssistantScreenActions = AssistantScreenActions(
    onTile = { tile ->
        if (tile.hidesKeyboard()) hide()
        onTile(tile)
    },
    onTopicBack = onTopicBack,
    onQueryChange = onQueryChange,
    onSubmit = { topic ->
        hide()
        onSubmit(topic)
    },
    onDockToggle = onDockToggle,
    onFeedScrolledUp = onFeedScrolledUp,
    onHeaderToggle = onHeaderToggle,
    onCanUpdate = onCanUpdate,
    feed = feed,
)

private fun DockTile.hidesKeyboard(): Boolean = when (this) {
    is DockTile.Topic -> single != null && single != AssistantAction.SETTINGS_FIND
    is DockTile.Action -> action != AssistantAction.SETTINGS_FIND
    is DockTile.Hero, is DockTile.Setting, is DockTile.SearchAll, is DockTile.Passport -> true
    is DockTile.ProductNumber -> true
}

/** «Скрыть клавиатуру» — только на телефоне в портрете: там клавиатура закрывает ленту. */
@Composable
private fun rememberCompactWindow(): Boolean {
    val size = LocalWindowInfo.current.containerSize
    val density = LocalDensity.current
    return remember(size, density) {
        with(density) { CmpWindowSize(size.width.toDp(), size.height.toDp()).isCompact }
    }
}
