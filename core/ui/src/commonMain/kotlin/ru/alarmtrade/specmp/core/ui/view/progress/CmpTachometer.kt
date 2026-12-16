package ru.alarmtrade.specmp.core.ui.view.progress

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.progress.CmpTachometerGeometry.HEIGHT
import ru.alarmtrade.specmp.core.ui.view.progress.CmpTachometerGeometry.RADIUS
import ru.alarmtrade.specmp.core.ui.view.progress.CmpTachometerGeometry.WIDTH
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.core.ui.view.text.toTextStyle

/** Подсвеченный диапазон снаружи шкалы (например, обычный холостой ход). */
@Immutable
data class CmpTachometerZone(val from: Int, val to: Int)

object CmpTachometerDefaults {
    val PhoneMaxWidth: Dp = 340.dp
    val TabletMaxWidth: Dp = 400.dp
    val LowHeightMaxWidth: Dp = 260.dp
    val IdleZone: CmpTachometerZone = CmpTachometerZone(600, 1000)
}

/**
 * Стрелочный тахометр: шкала 240°, дуга значения, стрелка и число под осью. [value] `null` — ждём первое значение
 * (только шкала и скелетон числа). Значение выше [max] — стрелка в упоре, число реальное. Новое значение прерывает
 * поворот стрелки (частые обновления не копятся); при «Уменьшить движение» стрелка встаёт сразу.
 * [marker] — штрих записанного значения снаружи шкалы. [valueDescription] — значение для доступности («780 об/мин»).
 */
@Composable
fun CmpTachometer(
    value: Int?,
    unit: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    valueDescription: String? = null,
    marker: Int? = null,
    zone: CmpTachometerZone? = CmpTachometerDefaults.IdleZone,
    redFrom: Int? = DEFAULT_RED_FROM,
    max: Int = DEFAULT_MAX,
    majorStep: Int = DEFAULT_MAJOR_STEP,
    midStep: Int = DEFAULT_MID_STEP,
    minorStep: Int = DEFAULT_MINOR_STEP,
    maxWidth: Dp = CmpTachometerDefaults.PhoneMaxWidth,
) {
    val needle = rememberNeedle(value, max)
    val colors = CmpTheme.colors
    val palette = TachometerPalette(
        track = colors.backgroundSurfaceHighlight,
        value = MaterialTheme.colorScheme.primary,
        red = colors.errorDefault.copy(alpha = RED_ALPHA),
        zone = colors.successDefault.copy(alpha = ZONE_ALPHA),
        ink = colors.foregroundOnDarkPrimaryDefault,
        minorTick = colors.borderTertiary,
        hubDot = colors.backgroundSurfaceCard,
    )
    val scale = TachometerScale(max, majorStep, midStep, minorStep, redFrom, zone)
    val labels = rememberLabels(scale, colors.foregroundOnDarkSecondaryDefault)
    Box(
        modifier = modifier
            .widthIn(max = maxWidth)
            .fillMaxWidth()
            .aspectRatio(WIDTH / HEIGHT)
            .clearAndSetSemantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = if (value == null) {
                    ProgressBarRangeInfo.Indeterminate
                } else {
                    ProgressBarRangeInfo(value.coerceIn(0, max).toFloat(), 0f..max.toFloat())
                }
                valueDescription?.let { stateDescription = it }
            },
    ) {
        val markerFade = rememberMarkerFade(marker)
        Spacer(
            modifier = Modifier.matchParentSize().drawWithCache {
                val ticks = CmpTachometerGeometry.ticks(max, majorStep, midStep, minorStep)
                onDrawBehind {
                    val k = size.width / WIDTH
                    drawScale(scale, ticks, palette, k)
                    if (value != null) drawPointer(needle.value, markerFade, scale, palette, k)
                    drawLabels(labels, scale.max.toFloat(), k)
                }
            },
        )
        Readout(value, unit, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun rememberNeedle(value: Int?, max: Int): Animatable<Float, *> {
    val target = value?.toFloat()?.coerceIn(0f, max.toFloat())
    val needle = remember { Animatable(target ?: 0f) }
    var waiting by remember { mutableStateOf(target == null) }
    val reduceMotion = cmpReduceMotion()
    LaunchedEffect(target, reduceMotion) {
        when {
            target == null -> waiting = true

            reduceMotion || waiting -> {
                needle.snapTo(target)
                waiting = false
            }

            // Новая цель отменяет прежний поворот: стрелка идёт от текущего положения с текущей скоростью.
            else -> needle.animateTo(target, tween(NEEDLE_MS, easing = NeedleEasing))
        }
    }
    return needle
}

@Stable
private class MarkerFade(val value: Int?, val alpha: State<Float>)

@Composable
private fun rememberMarkerFade(marker: Int?): MarkerFade {
    var last by remember { mutableStateOf(marker) }
    LaunchedEffect(marker) { if (marker != null) last = marker }
    val alpha = animateFloatAsState(
        targetValue = if (marker != null) 1f else 0f,
        animationSpec = if (cmpReduceMotion()) snap() else tween(FADE_MS, easing = CmpMotion.standardEasing),
        label = "tachometer-marker",
    )
    return MarkerFade(last, alpha)
}

@Composable
private fun rememberLabels(scale: TachometerScale, color: Color): List<Pair<Int, TextLayoutResult>> {
    val measurer = rememberTextMeasurer()
    val style = CmpTextStyle.Additional0.toTextStyle().copy(color = color, fontFeatureSettings = TABULAR_NUMS)
    return remember(measurer, style, scale.max, scale.majorStep) {
        CmpTachometerGeometry.labels(scale.max, scale.majorStep).map { it to measurer.measure(it.toString(), style) }
    }
}

@Composable
private fun Readout(value: Int?, unit: String, modifier: Modifier) {
    val reduceMotion = cmpReduceMotion()
    Crossfade(
        targetState = value == null,
        modifier = modifier,
        animationSpec = if (reduceMotion) snap() else tween(FADE_MS, easing = CmpMotion.standardEasing),
        label = "tachometer-readout",
    ) { loading ->
        if (loading || value == null) {
            CmpSkeleton(
                modifier = Modifier.size(SkeletonWidth, SkeletonHeight),
                shape = RoundedCornerShape(CmpRadius.cardSmall),
            )
        } else {
            ReadoutValue(value, unit, reduceMotion)
        }
    }
}

@Composable
private fun ReadoutValue(value: Int, unit: String, reduceMotion: Boolean) {
    val colors = CmpTheme.colors
    val color by animateColorAsState(
        targetValue = if (value > 0) colors.foregroundOnDarkPrimaryDefault else colors.foregroundOnDarkSecondaryDefault,
        animationSpec = if (reduceMotion) snap() else tween(COLOR_MS),
        label = "tachometer-value-color",
    )
    Row(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        Text(
            text = value.toString(),
            modifier = Modifier.alignByBaseline(),
            color = color,
            maxLines = 1,
            style = CmpTextStyle.Accent3.toTextStyle().copy(fontFeatureSettings = TABULAR_NUMS),
        )
        CmpText(
            text = unit,
            style = CmpTextStyle.Headline3,
            modifier = Modifier.alignByBaseline(),
            color = colors.foregroundOnDarkSecondaryDefault,
            maxLines = 1,
        )
    }
}

private fun DrawScope.drawScale(scale: TachometerScale, ticks: List<Tick>, palette: TachometerPalette, k: Float) {
    val max = scale.max.toFloat()
    drawSegment(0f, max, RADIUS, TRACK_WIDTH, palette.track, StrokeCap.Round, max, k)
    scale.redFrom?.let { drawSegment(it.toFloat(), max, RADIUS, TRACK_WIDTH, palette.red, StrokeCap.Butt, max, k) }
    scale.zone?.let {
        drawSegment(
            it.from.toFloat(),
            it.to.toFloat(),
            RADIUS + ZONE_OFFSET,
            ZONE_WIDTH,
            palette.zone,
            max = max,
            k = k,
        )
    }
    ticks.forEach { tick ->
        val (length, width) = when (tick.kind) {
            TickKind.Major -> MAJOR_TICK_LENGTH to MAJOR_TICK_WIDTH
            TickKind.Mid -> MID_TICK_LENGTH to MID_TICK_WIDTH
            TickKind.Minor -> MINOR_TICK_LENGTH to MINOR_TICK_WIDTH
        }
        val v = tick.value.toFloat()
        drawLine(
            color = if (tick.kind == TickKind.Minor) palette.minorTick else palette.ink,
            start = CmpTachometerGeometry.point(v, max, RADIUS - TICK_INSET) * k,
            end = CmpTachometerGeometry.point(v, max, RADIUS - length) * k,
            strokeWidth = width * k,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawLabels(labels: List<Pair<Int, TextLayoutResult>>, max: Float, k: Float) {
    labels.forEach { (value, layout) ->
        val at = CmpTachometerGeometry.point(value.toFloat(), max, RADIUS - LABEL_INSET) * k
        drawText(layout, topLeft = at - Offset(layout.size.width / 2f, layout.size.height / 2f))
    }
}

private fun DrawScope.drawPointer(
    value: Float,
    marker: MarkerFade,
    scale: TachometerScale,
    palette: TachometerPalette,
    k: Float,
) {
    val max = scale.max.toFloat()
    if (value > 0f) drawSegment(0f, value, RADIUS, TRACK_WIDTH, palette.value, StrokeCap.Round, max, k)
    marker.value?.takeIf { marker.alpha.value > 0f }?.let {
        val m = it.toFloat()
        drawLine(
            color = palette.ink.copy(alpha = palette.ink.alpha * marker.alpha.value),
            start = CmpTachometerGeometry.point(m, max, RADIUS + MARKER_FROM) * k,
            end = CmpTachometerGeometry.point(m, max, RADIUS + MARKER_TO) * k,
            strokeWidth = MARKER_WIDTH * k,
            cap = StrokeCap.Round,
        )
    }
    val center = CmpTachometerGeometry.center * k
    drawLine(
        color = palette.ink,
        start = center,
        end = CmpTachometerGeometry.point(value, max, RADIUS - NEEDLE_INSET) * k,
        strokeWidth = NEEDLE_WIDTH * k,
        cap = StrokeCap.Round,
    )
    drawCircle(palette.ink, radius = HUB_RADIUS * k, center = center)
    drawCircle(palette.hubDot, radius = HUB_DOT_RADIUS * k, center = center)
}

@Suppress("LongParameterList")
private fun DrawScope.drawSegment(
    from: Float,
    to: Float,
    radius: Float,
    width: Float,
    color: Color,
    cap: StrokeCap = StrokeCap.Round,
    max: Float,
    k: Float,
) {
    val sweep = CmpTachometerGeometry.arcSweep(from, to, max)
    if (sweep <= 0f) return
    val r = radius * k
    val center = CmpTachometerGeometry.center * k
    drawArc(
        color = color,
        startAngle = CmpTachometerGeometry.arcStart(from, max),
        sweepAngle = sweep,
        useCenter = false,
        topLeft = Offset(center.x - r, center.y - r),
        size = Size(r * 2, r * 2),
        style = Stroke(width = width * k, cap = cap),
    )
}

@Immutable
private class TachometerPalette(
    val track: Color,
    val value: Color,
    val red: Color,
    val zone: Color,
    val ink: Color,
    val minorTick: Color,
    val hubDot: Color,
)

@Immutable
private data class TachometerScale(
    val max: Int,
    val majorStep: Int,
    val midStep: Int,
    val minorStep: Int,
    val redFrom: Int?,
    val zone: CmpTachometerZone?,
)

private const val DEFAULT_MAX = 6000
private const val DEFAULT_RED_FROM = 5000
private const val DEFAULT_MAJOR_STEP = 1000
private const val DEFAULT_MID_STEP = 500
private const val DEFAULT_MINOR_STEP = 200

private const val TRACK_WIDTH = 16f
private const val ZONE_OFFSET = 18f
private const val ZONE_WIDTH = 5f
private const val TICK_INSET = 14f
private const val MAJOR_TICK_LENGTH = 34f
private const val MID_TICK_LENGTH = 28f
private const val MINOR_TICK_LENGTH = 22f
private const val MAJOR_TICK_WIDTH = 4f
private const val MID_TICK_WIDTH = 3f
private const val MINOR_TICK_WIDTH = 2f
private const val LABEL_INSET = 54f
private const val MARKER_FROM = 12f
private const val MARKER_TO = 28f
private const val MARKER_WIDTH = 5f
private const val NEEDLE_INSET = 22f
private const val NEEDLE_WIDTH = 5f
private const val HUB_RADIUS = 11f
private const val HUB_DOT_RADIUS = 4f
private const val RED_ALPHA = 0.28f
private const val ZONE_ALPHA = 0.75f
private const val NEEDLE_MS = 450
private const val FADE_MS = 320
private const val COLOR_MS = 250
private const val TABULAR_NUMS = "tnum"

// cubic-bezier(.3, 1.4, .5, 1) из макета: лёгкий перелёт стрелки.
private val NeedleEasing = CubicBezierEasing(0.3f, 1.4f, 0.5f, 1f)
private val SkeletonWidth = 112.dp
private val SkeletonHeight = 36.dp
