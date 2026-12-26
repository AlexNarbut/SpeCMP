@file:Suppress("MatchingDeclarationName")

package ru.alarmtrade.specmp.core.ui.view.state

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.progress.CmpLinearProgressIndicator

enum class CmpStateKind { Loading, Content, Error, Empty }

/**
 * Состояния экрана или блока. Загрузка видна только после `CmpMotion.STATE_DELAY_MS` и, показанная, держится
 * не меньше `STATE_HOLD_MS`; смена вида — кроссфейд `STATE_SWAP_MS` (обновление данных внутри [content] перехода
 * не даёт). [refreshing] и повторная загрузка при показанном контенте — контент стоит, сверху линия прогресса.
 * Повтор из ошибки (`Error` → `Loading`) оставляет ошибку на месте с `retrying = true` в [error] — до следующего
 * `Content` или `Error`.
 */
@Composable
fun CmpStateContent(
    state: CmpStateKind,
    error: @Composable (retrying: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    refreshing: Boolean = false,
    loading: @Composable () -> Unit = { CmpStatePlaqueLoading() },
    empty: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val shown = rememberShownState(state)
    val swapMs = if (cmpReduceMotion()) CmpMotion.FAST_MS else CmpMotion.STATE_SWAP_MS
    Box(modifier) {
        AnimatedContent(
            targetState = shown.kind,
            transitionSpec = {
                (
                    fadeIn(tween(swapMs, easing = CmpMotion.standardEasing)) togetherWith
                        fadeOut(tween(swapMs, easing = CmpMotion.standardEasing))
                    ).using(null)
            },
            contentAlignment = Alignment.TopCenter,
            label = "CmpStateContent",
        ) { kind ->
            when (kind) {
                CmpStateKind.Loading -> loading()
                CmpStateKind.Content -> content()
                CmpStateKind.Error -> error(shown.retrying)
                CmpStateKind.Empty -> empty()
                null -> Unit
            }
        }
        if ((refreshing || shown.reloading) && shown.kind == CmpStateKind.Content) {
            CmpLinearProgressIndicator(Modifier.fillMaxWidth().align(Alignment.TopCenter))
        }
    }
}

/**
 * То же поверх [LCEState]: `None`/`Loading` — загрузка, `Error` — [error] с ошибкой фичи, `Content` — [content] или,
 * если [isEmpty], [empty]; `Content.isUpdating` — линия прогресса поверх контента ([showUpdating] = false — без линии,
 * когда обновление показывает сам экран). `updateError` показывает экран сам.
 */
@Composable
fun <T, E> CmpStateContent(
    state: LCEState<T, E>,
    error: @Composable (error: E, retrying: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isEmpty: (T) -> Boolean = { false },
    showUpdating: Boolean = true,
    loading: @Composable () -> Unit = { CmpStatePlaqueLoading() },
    empty: @Composable (T) -> Unit = {},
    content: @Composable (T) -> Unit,
) {
    val last = remember { LastLce<T, E>() }
    val kind = when (state) {
        LCEState.None, LCEState.Loading -> CmpStateKind.Loading

        is LCEState.Error -> CmpStateKind.Error.also { last.error = state }

        is LCEState.Content -> {
            last.content = state
            if (isEmpty(state.content)) CmpStateKind.Empty else CmpStateKind.Content
        }
    }
    CmpStateContent(
        state = kind,
        error = { retrying -> last.error?.let { error(it.error, retrying) } },
        modifier = modifier,
        refreshing = showUpdating && (state as? LCEState.Content)?.isUpdating == true,
        loading = loading,
        empty = { last.content?.let { empty(it.content) } },
        content = { last.content?.let { content(it.content) } },
    )
}

private class LastLce<T, E> {
    var content: LCEState.Content<T, E>? = null
    var error: LCEState.Error<E>? = null
}

private class ShownState(initial: CmpStateKind?) {
    var kind by mutableStateOf(initial)
    var retrying by mutableStateOf(false)
    var reloading by mutableStateOf(false)
    var holding by mutableStateOf(false)
}

@Composable
private fun rememberShownState(state: CmpStateKind): ShownState {
    val shown = remember { ShownState(if (state == CmpStateKind.Loading) null else state) }
    LaunchedEffect(state) {
        if (state != CmpStateKind.Loading) shown.reloading = false
        when {
            state == shown.kind -> shown.retrying = false

            state == CmpStateKind.Loading && shown.kind == CmpStateKind.Error -> shown.retrying = true

            state == CmpStateKind.Loading && shown.kind == CmpStateKind.Content -> shown.reloading = true

            state == CmpStateKind.Loading -> {
                delay(CmpMotion.STATE_DELAY_MS.toLong())
                shown.holding = true
                shown.kind = CmpStateKind.Loading
            }

            else -> {
                if (shown.kind == CmpStateKind.Loading) snapshotFlow { shown.holding }.first { !it }
                shown.retrying = false
                shown.kind = state
            }
        }
    }
    LaunchedEffect(shown.kind) {
        if (shown.kind == CmpStateKind.Loading) {
            delay(CmpMotion.STATE_HOLD_MS.toLong())
            shown.holding = false
        }
    }
    return shown
}
