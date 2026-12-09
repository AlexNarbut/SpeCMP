package ru.alarmtrade.specmp.core.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlin.math.roundToInt
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion

/**
 * Экран поверх [base] без маршрута Navigation3, но с тем же сдвигом, что у экранов ([cmpForwardTransition]):
 * [overlay] не `null` — экран [content] въезжает справа, [base] уходит влево на четверть и тускнеет; `null` — обратно.
 * «Назад» (системная кнопка, жест Android, свайп от края на iOS) зовёт [onBack], жест ведёт экран за пальцем.
 * [base] остаётся в композиции — его прокрутка и состояние переживают показ. Экран — непрозрачный (свой фон).
 */
@Composable
fun <T : Any> CmpPushOverlay(
    overlay: T?,
    onBack: () -> Unit,
    base: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val progress = remember { Animatable(if (overlay != null) 1f else 0f) }
    val last = remember { LastOverlay<T>() }
    if (overlay != null) last.value = overlay
    // Жест завершён, а [overlay] ещё не сброшен вызывающим: без флага экран дёрнулся бы обратно перед закрытием.
    var closing by remember { mutableStateOf(false) }
    LaunchedEffect(overlay) { closing = false }
    val navigation = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navigation,
        isBackEnabled = overlay != null,
        onBackCompleted = {
            closing = true
            onBack()
        },
    )
    LaunchedEffect(progress, navigation) {
        snapshotFlow { navigation.transitionState }.collect { transition ->
            if (transition is NavigationEventTransitionState.InProgress) {
                progress.snapTo(1f - transition.latestEvent.progress)
            }
        }
    }
    val gesture = navigation.transitionState is NavigationEventTransitionState.InProgress
    val open = overlay != null && !closing
    LaunchedEffect(open, gesture) {
        if (!gesture) progress.animateTo(if (open) 1f else 0f, navSpec(CmpMotion.standardEasing))
    }
    val visible by remember { derivedStateOf { progress.value > 0f } }
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = -size.width / BEHIND_SHIFT * progress.value
                    alpha = 1f - (1f - BEHIND_ALPHA) * progress.value
                }
                .then(if (overlay != null) Modifier.clearAndSetSemantics {} else Modifier),
        ) { base() }
        val shown = overlay ?: last.value
        if (visible && shown != null) {
            // Сдвиг — смещением раскладки, не слоем: нативные View (WebView, WKWebView) едут вместе с экраном.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(placeable.width, placeable.height) {
                            placeable.place(((1f - progress.value) * placeable.width).roundToInt(), 0)
                        }
                    }
                    .pointerInput(Unit) { detectTapGestures {} },
            ) { content(shown) }
        } else if (overlay == null) {
            last.value = null
        }
    }
}

private class LastOverlay<T : Any> {
    var value: T? = null
}
