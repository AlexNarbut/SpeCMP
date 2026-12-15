package ru.alarmtrade.specmp.core.ui.view.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion

/**
 * Смещение прокрутки, при котором таб [tabStart]..[tabStart]+[tabWidth] виден целиком: по центру вьюпорта, у краёв —
 * прижат к краю; таб шире вьюпорта — к своему началу.
 */
internal fun cmpTabScrollTarget(tabStart: Int, tabWidth: Int, viewport: Int, maxScroll: Int): Int {
    val target = if (tabWidth >= viewport) tabStart else tabStart + tabWidth / 2 - viewport / 2
    return target.coerceIn(0, maxScroll.coerceAtLeast(0))
}

/**
 * Как [cmpTabScrollTarget], но левый край вьюпорта ставится на границу таба (начало таба минус [edge]), чтобы слева
 * не торчал обрезанный кусок подписи; выбранный таб при этом виден целиком и не заходит в правые [margin] (там
 * затухание). Из подходящих границ берётся ближайшая к центрированию; нет подходящих — центрирование.
 */
internal fun cmpTabSnapTarget(
    starts: IntArray,
    widths: IntArray,
    index: Int,
    viewport: Int,
    maxScroll: Int,
    edge: Int,
    margin: Int,
): Int {
    val tabStart = starts[index]
    val tabEnd = tabStart + widths[index]
    val centered = cmpTabScrollTarget(tabStart, widths[index], viewport, maxScroll)
    val contentEnd = maxScroll.coerceAtLeast(0) + viewport
    val rightGap = margin.coerceAtMost(contentEnd - tabEnd)
    return starts.asSequence()
        .map { it - edge }
        .filter { it in 0..maxScroll.coerceAtLeast(0) && it <= tabStart - edge && tabEnd + rightGap <= it + viewport }
        .minByOrNull { abs(it - centered) }
        ?: centered
}

internal class CmpTabBounds {
    var starts: IntArray = IntArray(0)
    var widths: IntArray = IntArray(0)
    var positioned: Boolean = false
}

@Composable
internal fun ScrollSelectedTabIntoView(
    scrollState: ScrollState,
    bounds: CmpTabBounds,
    selectedTabIndex: Int,
    edge: Int = 0,
    margin: Int = 0,
) {
    val reduceMotion by rememberUpdatedState(cmpReduceMotion())
    LaunchedEffect(scrollState, bounds, selectedTabIndex) {
        snapshotFlow { scrollState.viewportSize to scrollState.maxValue }
            .filter { (viewport, _) -> viewport > 0 }
            .collectLatest { (viewport, maxScroll) ->
                val index = selectedTabIndex
                if (index !in bounds.starts.indices) return@collectLatest
                val target = cmpTabSnapTarget(bounds.starts, bounds.widths, index, viewport, maxScroll, edge, margin)
                // Первый показ — без анимации: экран открывается уже с видимым выбранным табом, без проезда.
                if (bounds.positioned && !reduceMotion) {
                    scrollState.animateScrollTo(target, tween(CmpMotion.STANDARD_MS, easing = CmpMotion.standardEasing))
                } else {
                    scrollState.scrollTo(target)
                }
                bounds.positioned = true
            }
    }
}

/**
 * Затухание контента у краёв, за которыми есть ещё прокрутка; ширина — [fade]. Для любых горизонтальных рядов с
 * `horizontalScroll(scrollState)`: модификатор ставится до прокрутки (затухает видимая область, а не содержимое).
 */
@Composable
fun Modifier.cmpScrollEdgeFade(scrollState: ScrollState, fade: Dp): Modifier {
    val reduceMotion = cmpReduceMotion()
    val spec = if (reduceMotion) snap() else tween<Float>(CmpMotion.FAST_MS, easing = CmpMotion.fastEasing)
    val start = animateFloatAsState(if (scrollState.canScrollBackward) 1f else 0f, spec, label = "tab-fade-start")
    val end = animateFloatAsState(if (scrollState.canScrollForward) 1f else 0f, spec, label = "tab-fade-end")
    val strengths = remember(start, end) { start to end }
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val width = fade.toPx().coerceAtMost(size.width / 2)
            val ltr = layoutDirection == LayoutDirection.Ltr
            fadeEdge(if (ltr) strengths.first else strengths.second, width, fromLeft = true)
            fadeEdge(if (ltr) strengths.second else strengths.first, width, fromLeft = false)
        }
}

private fun DrawScope.fadeEdge(strength: State<Float>, width: Float, fromLeft: Boolean) {
    val value = strength.value
    if (value <= 0f || width <= 0f) return
    val edge = Color.Black.copy(alpha = 1f - value)
    val x = if (fromLeft) 0f else size.width - width
    val brush = if (fromLeft) {
        Brush.horizontalGradient(listOf(edge, Color.Black), startX = x, endX = x + width)
    } else {
        Brush.horizontalGradient(listOf(Color.Black, edge), startX = x, endX = x + width)
    }
    drawRect(brush = brush, topLeft = Offset(x, 0f), size = Size(width, size.height), blendMode = BlendMode.DstIn)
}
