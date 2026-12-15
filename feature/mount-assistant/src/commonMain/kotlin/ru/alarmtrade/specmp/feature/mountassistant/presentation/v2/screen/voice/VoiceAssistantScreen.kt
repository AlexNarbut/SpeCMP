package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_common_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_common_title
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_a11y_feed
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_format_device
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_value_offline
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_value_online
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.divider.CmpVerticalDivider
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.input.hideKeyboardOnScroll
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.core.ui.view.layout.cmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.DeviceFacts
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.transportText
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.components.rememberKeyboardOpen
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.VoiceBody
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.VoiceBodyContext
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.VoiceComposer
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.VoiceCore
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.VoiceDock
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.VoiceExamples
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.VoiceStatusTag
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.VoiceWave
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.color
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.hasBody
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.rememberHudTime
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.text
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents.voiceSceneGlow

internal const val VOICE_SCREEN_TAG = "mountassistant_voice"
internal const val VOICE_FEED_TAG = "mountassistant_voice_feed"

internal const val VOICE_MORPH_MS = 450
private const val FADE_MS = 250
private const val FADE_DELAY_MS = 150
private val CoreBig = 200.dp
private val CoreSmall = 96.dp
private val CoreMini = 56.dp
private val CoreWideBig = 260.dp
private val CoreWide = 220.dp
private val ContentPadding = 20.dp
private val SectionGap = 20.dp
private val HeadTopBig = 16.dp
private val HeadGap = 18.dp
private val WideGutter = 32.dp
private val WideTop = 12.dp

/**
 * Голосовой экран ассистента (HUD «Ядро»): [results] — найденное по готовому запросу, [still] — без анимаций,
 * [keyboard] — задать «клавиатура открыта» вместо отступа IME (рендер-тесты).
 */
@Composable
internal fun VoiceAssistantScreen(
    state: VoiceAssistantState,
    facts: DeviceFacts?,
    actions: VoiceAssistantActions,
    still: Boolean,
    results: (@Composable () -> Unit)?,
    keyboard: Boolean? = null,
) {
    val scene = remember(state.phase, state.unavailable, state.transcript.prefix, state.draft.isEmpty()) {
        state.scene()
    }
    val time = rememberHudTime(running = !still)
    val morph = if (still) snap() else tween<Color>(VOICE_MORPH_MS, easing = CmpMotion.standardEasing)
    val color by animateColorAsState(scene.tone.color(), morph, label = "tone")
    val hotkeys = remember { FocusRequester() }
    var focus by remember { mutableStateOf(HotkeyFocus.NONE) }
    LaunchedEffect(hotkeys, focus == HotkeyFocus.NONE) { if (focus == HotkeyFocus.NONE) hotkeys.requestFocus() }
    HideKeyboardOnVoice(textMode = scene.mic == null)
    val keyboardOpen by rememberKeyboardOpen(keyboard)
    CmpScaffold(
        modifier = Modifier
            .focusRequester(hotkeys)
            .onFocusChanged { focus = it.toHotkeyFocus() }
            .focusable()
            .talkKey(onScreen = { focus == HotkeyFocus.SCREEN }, actions = actions)
            .testTag(VOICE_SCREEN_TAG),
        topBar = { VoiceTopBar(facts, actions) },
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().voiceSceneGlow(color, time)) {
            val wide = cmpWindowSize.atLeast(CmpWidthClass.Expanded)
            var long by remember { mutableStateOf(false) }
            val listening = scene.wave
            LaunchedEffect(listening) { if (!listening) long = false }
            val context = VoiceBodyContext(
                color = color,
                time = time,
                still = still,
                centered = !wide && !(long && listening),
                deviceTitle = facts?.title.orEmpty(),
                onLongChange = { long = it },
                results = results,
            )
            val layout = VoiceLayout(
                scene = scene,
                color = color,
                time = time,
                still = still,
                compactHead = long && listening,
                padding = padding,
                keyboard = keyboardOpen && !wide,
            )
            if (wide) {
                WideLayout(state, layout, context, actions)
            } else {
                CompactLayout(state, layout, context, actions)
            }
        }
    }
}

/** Где фокус: на самом экране, на его потомке (поле ввода, кнопка) или вне экрана. */
private enum class HotkeyFocus { NONE, SCREEN, CHILD }

private fun FocusState.toHotkeyFocus(): HotkeyFocus = when {
    isFocused -> HotkeyFocus.SCREEN
    hasFocus -> HotkeyFocus.CHILD
    else -> HotkeyFocus.NONE
}

/** Пробел — «говорю», только пока фокус не в поле ввода и не на кнопке: там он печатает или нажимает. */
private fun Modifier.talkKey(onScreen: () -> Boolean, actions: VoiceAssistantActions): Modifier =
    onPreviewKeyEvent { event ->
        val space = event.key == Key.Spacebar
        val talk = space && onScreen()
        if (talk && event.type == KeyEventType.KeyDown) actions.onHoldStart()
        if (space && event.type == KeyEventType.KeyUp) actions.onHoldEnd()
        talk
    }

private class VoiceLayout(
    val scene: VoiceScene,
    val color: Color,
    val time: FloatState,
    val still: Boolean,
    val compactHead: Boolean,
    val padding: PaddingValues,
    val keyboard: Boolean,
)

/** Из текстового режима в голос: клавиатура уходит сразу, не дожидаясь, пока поле досхлопнется. */
@Composable
private fun HideKeyboardOnVoice(textMode: Boolean) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var wasText by remember { mutableStateOf(textMode) }
    LaunchedEffect(textMode) {
        if (wasText && !textMode) {
            keyboard?.hide()
            focusManager.clearFocus()
        }
        wasText = textMode
    }
}

@Composable
private fun VoiceTopBar(facts: DeviceFacts?, actions: VoiceAssistantActions) {
    CmpTopAppBar(
        title = stringResource(Strings.string.mountassistant_common_title),
        subtitle = facts?.let {
            stringResource(
                Strings.string.mountassistant_voice_format_device,
                it.title,
                transportText(it.transport),
                stringResource(
                    if (it.online) {
                        Strings.string.mountassistant_voice_value_online
                    } else {
                        Strings.string.mountassistant_voice_value_offline
                    },
                ),
            )
        },
        navigationIcon = {
            CmpIconButton(
                onClick = actions.onBack,
                icon = CmpIcons.ArrowBack,
                contentDescription = stringResource(Strings.string.mountassistant_common_a11y_back),
            )
        },
        actions = {
            CmpIconButton(
                onClick = actions.onFeed,
                icon = CmpIcons.History,
                contentDescription = stringResource(Strings.string.mountassistant_voice_a11y_feed),
                modifier = Modifier.testTag(VOICE_FEED_TAG),
            )
        },
    )
}

@Composable
private fun CompactLayout(
    state: VoiceAssistantState,
    layout: VoiceLayout,
    context: VoiceBodyContext,
    actions: VoiceAssistantActions,
) {
    val scene = layout.scene
    val core = if (layout.compactHead) VoiceCoreSize.SMALL else scene.core
    CmpColumn(modifier = Modifier.fillMaxSize().voiceInsets(layout.padding)) {
        CmpColumn(
            modifier = Modifier.weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .hideKeyboardOnScroll()
                .padding(start = ContentPadding, end = ContentPadding, bottom = CmpSpacing.space8),
            verticalArrangement = Arrangement.spacedBy(SectionGap),
        ) {
            VoiceHead(
                layout = layout,
                coreSize = when (core) {
                    VoiceCoreSize.BIG -> CoreBig
                    VoiceCoreSize.SMALL -> CoreSmall
                    VoiceCoreSize.MINI -> CoreMini
                },
                column = core == VoiceCoreSize.BIG,
                level = { state.level },
                top = if (core == VoiceCoreSize.BIG) HeadTopBig else CmpSpacing.space4,
            )
            VoiceBody(state, context, actions)
        }
        VoiceBottom(state, layout, wide = false, actions = actions, dock = true)
    }
}

@Composable
private fun WideLayout(
    state: VoiceAssistantState,
    layout: VoiceLayout,
    context: VoiceBodyContext,
    actions: VoiceAssistantActions,
) {
    val scene = layout.scene
    CmpColumn(modifier = Modifier.fillMaxSize().voiceInsets(layout.padding)) {
        CmpRow(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = WideGutter),
            horizontalArrangement = Arrangement.spacedBy(WideGutter),
        ) {
            CmpColumn(
                modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(SectionGap, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                VoiceHead(
                    layout = layout,
                    coreSize = if (scene.core == VoiceCoreSize.BIG) CoreWideBig else CoreWide,
                    column = true,
                    level = { state.level },
                )
                VoiceMorph(visible = scene.mic != null, still = layout.still) {
                    VoiceDock(
                        scene = rememberLastScene(scene) { it.mic != null },
                        color = layout.color,
                        time = layout.time,
                        wide = true,
                        showHint = true,
                        still = layout.still,
                        actions = actions,
                    )
                }
            }
            CmpVerticalDivider(modifier = Modifier.fillMaxHeight())
            CmpColumn(
                modifier = Modifier.weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .hideKeyboardOnScroll()
                    .padding(top = WideTop, bottom = WideGutter, start = CmpSpacing.space8, end = CmpSpacing.space8),
                verticalArrangement = Arrangement.spacedBy(SectionGap),
            ) {
                if (state.hasBody()) {
                    VoiceBody(state, context, actions)
                } else {
                    VoiceExamples(context.deviceTitle, compact = false, onExample = actions.onExample)
                }
            }
        }
        VoiceBottom(state, layout, wide = true, actions = actions, dock = false)
    }
}

/** Низ экрана: док голоса ⇄ поле текста морфингом по высоте за 450 мс; поле проявляется с задержкой 150 мс. */
@Composable
private fun VoiceBottom(
    state: VoiceAssistantState,
    layout: VoiceLayout,
    wide: Boolean,
    actions: VoiceAssistantActions,
    dock: Boolean,
) {
    val scene = layout.scene
    val text = scene.mic == null
    VoiceMorph(visible = text, still = layout.still, delayed = true) {
        VoiceComposer(
            draft = state.draft,
            hint = rememberLastScene(scene) { it.mic == null }.hint,
            micEnabled = state.unavailable == null,
            keyboard = layout.keyboard,
            wide = wide,
            still = layout.still,
            actions = actions,
        )
    }
    if (dock) {
        VoiceMorph(visible = !text, still = layout.still) {
            VoiceDock(
                scene = rememberLastScene(scene) { it.mic != null },
                color = layout.color,
                time = layout.time,
                wide = false,
                showHint = !layout.compactHead,
                still = layout.still,
                actions = actions,
            )
        }
    }
}

// Без обрезки: свечение и кольцо микрофона выходят за границы дока и не должны срезаться посреди морфинга.
@Composable
private fun VoiceMorph(visible: Boolean, still: Boolean, delayed: Boolean = false, content: @Composable () -> Unit) {
    val size = tween<IntSize>(VOICE_MORPH_MS, easing = CmpMotion.standardEasing)
    AnimatedVisibility(
        visible = visible,
        enter = if (still) {
            EnterTransition.None
        } else {
            expandVertically(size, expandFrom = Alignment.Top, clip = false) +
                fadeIn(tween(FADE_MS, delayMillis = if (delayed) FADE_DELAY_MS else 0))
        },
        exit = if (still) {
            ExitTransition.None
        } else {
            shrinkVertically(size, shrinkTowards = Alignment.Top, clip = false) + fadeOut(tween(FADE_MS))
        },
    ) { content() }
}

/** Последняя сцена, подходящая под [fits]: уходящий блок досхлопывается со своим содержимым. */
@Composable
private fun rememberLastScene(scene: VoiceScene, fits: (VoiceScene) -> Boolean): VoiceScene {
    val last = remember { mutableStateOf(scene) }
    val current = if (fits(scene)) scene else last.value
    SideEffect { last.value = current }
    return current
}

private fun Modifier.voiceInsets(padding: PaddingValues): Modifier =
    padding(padding).consumeWindowInsets(padding).imePadding()

@Composable
private fun VoiceHead(layout: VoiceLayout, coreSize: Dp, column: Boolean, level: () -> Float, top: Dp = 0.dp) {
    val scene = layout.scene
    val spec = if (layout.still) snap<Dp>() else tween(VOICE_MORPH_MS, easing = CmpMotion.standardEasing)
    val size by animateDpAsState(targetValue = coreSize, animationSpec = spec, label = "core")
    val padTop by animateDpAsState(targetValue = top, animationSpec = spec, label = "head-top")
    if (column) {
        CmpColumn(
            modifier = Modifier.fillMaxWidth().padding(top = padTop),
            verticalArrangement = Arrangement.spacedBy(HeadGap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            VoiceCore(size, layout.color, scene.coreMode, layout.time)
            HeadCaption(layout, centered = true, level = level)
        }
    } else {
        CmpRow(
            modifier = Modifier.fillMaxWidth().padding(top = padTop),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            VoiceCore(size, layout.color, scene.coreMode, layout.time)
            HeadCaption(layout, centered = false, level = level)
        }
    }
}

@Composable
private fun HeadCaption(layout: VoiceLayout, centered: Boolean, level: () -> Float) {
    val scene = layout.scene
    CmpColumn(
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        VoiceStatusTag(scene.tag, layout.color)
        scene.title?.let { title ->
            CmpText(
                text = stringResource(title.text()),
                style = CmpTextStyle.Title2,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            )
        }
        if (scene.wave) VoiceWave(color = layout.color, active = true, time = layout.time, level = level)
    }
}
