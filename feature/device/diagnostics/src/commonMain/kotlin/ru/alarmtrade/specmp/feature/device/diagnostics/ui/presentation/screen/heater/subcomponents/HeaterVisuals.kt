package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.subcomponents

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterPhase
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.HeaterView

/** Цвет фазы: пламя — оранжевый, розжиг — синий, иначе приглушённый. */
@Composable
internal fun heaterAccent(heater: HeaterView?): Color {
    val colors = CmpTheme.colors
    return when (heater?.phase) {
        HeaterPhase.FLAME -> colors.warningDefault
        HeaterPhase.IGNITION -> colors.infoDefault
        else -> colors.foregroundOnDarkSecondaryDefault
    }
}

/** Сегмент шкалы при доле [t] от 0 до 1: холодные — синие, дальше — от оранжевого к красному. */
internal fun heatColorAt(t: Float, cold: Color, warm: Color, hot: Color): Color =
    if (t < COLD_SHARE) cold else lerp(warm, hot, (t - COLD_SHARE) / (1f - COLD_SHARE))

/** Бесконечная фаза 0 → 1 → 0 (туда и обратно) или 0, если анимация выключена. */
@Composable
internal fun rememberPingPong(enabled: Boolean, halfPeriodMs: Int): State<Float> {
    if (!enabled || cmpReduceMotion()) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "pingPong").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(halfPeriodMs, easing = EaseInOut), RepeatMode.Reverse),
        label = "pingPongValue",
    )
}

/** Бесконечный поворот в градусах с периодом [periodMs] или 0, если анимация выключена. */
@Composable
internal fun rememberRotation(enabled: Boolean, periodMs: Int): State<Float> {
    if (!enabled || cmpReduceMotion()) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "rotation").animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearEasing)),
        label = "rotationValue",
    )
}

/** Точка «сейчас» с расходящимся кольцом. */
@Composable
internal fun LiveDot(modifier: Modifier = Modifier) {
    val color = CmpTheme.colors.successDefault
    val pulse = if (cmpReduceMotion()) {
        remember { mutableFloatStateOf(1f) }
    } else {
        rememberInfiniteTransition(label = "live").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(PULSE_MS, easing = EaseOut)),
            label = "livePulse",
        )
    }
    Box(
        modifier = modifier
            .size(LiveDotSize)
            .drawBehind {
                val p = pulse.value
                drawCircle(
                    color = color.copy(alpha = PULSE_ALPHA * (1f - p)),
                    radius = size.minDimension / 2 + PulseSpread.toPx() * p,
                )
                drawCircle(color = color)
            },
    )
}

/** Круг фазы: текущая — заливка цветом фазы и ореол, пройденная — тон, будущая — рамка. */
@Composable
internal fun PhaseCircle(
    color: Color,
    current: Boolean,
    done: Boolean,
    neutral: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = CmpTheme.colors
    val fill = when {
        current && neutral -> colors.backgroundSurfaceHighlight
        current -> color
        done -> lerp(colors.backgroundSurfaceCard, color, DONE_TINT)
        else -> colors.backgroundSurfaceCard
    }
    val shownFill = animatedHeaterColor(fill)
    val haloColor = animatedHeaterColor(if (current && !neutral) color.copy(alpha = HALO_ALPHA) else Color.Transparent)
    val ring = animatedHeaterColor(if (current || done) Color.Transparent else colors.borderHighlight)
    Box(
        modifier = modifier
            .size(PhaseSize)
            .drawBehind {
                drawCircle(haloColor, radius = size.minDimension / 2 + HaloWidth.toPx())
                drawCircle(shownFill)
            }
            .border(2.dp, ring, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** Отрезки между кругами фаз: от края ореола предыдущего до края следующего с зазором, внутрь кругов не заходят. */
internal fun Modifier.phaseConnectors(colors: List<Color>, centerY: Dp): Modifier = drawBehind {
    val step = size.width / (colors.size + 1)
    val y = centerY.toPx()
    val stroke = ConnectorWidth.toPx()
    val inset = (PhaseSize / 2 + HaloWidth + ConnectorGap).toPx() + stroke / 2
    colors.forEachIndexed { index, color ->
        val start = step * (index + HALF) + inset
        val end = step * (index + 1 + HALF) - inset
        if (end > start) {
            drawLine(
                color = color,
                start = Offset(start, y),
                end = Offset(end, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round,
            )
        }
    }
}

internal fun Modifier.wave(phase: State<Float>, lift: Dp): Modifier = graphicsLayer {
    val p = phase.value
    translationY = -lift.toPx() * p
    scaleX = 1f + WAVE_SCALE * p
    scaleY = 1f + WAVE_SCALE * p
}

internal fun Modifier.blink(phase: State<Float>): Modifier = graphicsLayer {
    alpha = 1f - (1f - BLINK_MIN_ALPHA) * phase.value
}

internal fun Modifier.rotating(angle: State<Float>): Modifier = graphicsLayer { rotationZ = angle.value }

/** Плавная смена цвета (300 мс); при «Уменьшить движение» — сразу. */
@Composable
internal fun animatedHeaterColor(target: Color): Color {
    val duration = if (cmpReduceMotion()) 0 else CmpMotion.STANDARD_MS
    return animateColorAsState(target, tween(duration, easing = CmpMotion.standardEasing), label = "heaterColor").value
}

/** Смена содержимого по [key] — перекрёстное затухание и плавный размер; при «Уменьшить движение» — сразу. */
@Composable
internal fun <T> HeaterSwap(
    key: T,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable (T) -> Unit,
) {
    val reduce = cmpReduceMotion()
    AnimatedContent(
        targetState = key,
        modifier = modifier,
        contentAlignment = contentAlignment,
        transitionSpec = {
            if (reduce) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn(tween(CmpMotion.STANDARD_MS, easing = CmpMotion.standardEasing)) togetherWith
                    fadeOut(tween(CmpMotion.FAST_MS)) using
                    SizeTransform(clip = false) { _, _ -> tween(REVEAL_MS, easing = CmpMotion.standardEasing) }
            }
        },
        label = "heaterSwap",
    ) { content(it) }
}

internal val PhaseSize = CmpSize.chip
private val LiveDotSize = 10.dp
private val ConnectorWidth = 4.dp
private val ConnectorGap = CmpSpacing.space4
private const val HALF = 0.5f
private val PulseSpread = 8.dp
private val HaloWidth = 5.dp
private const val COLD_SHARE = 0.3f
private const val FULL_TURN = 360f
private const val PULSE_MS = 1800
private const val PULSE_ALPHA = 0.6f
private const val HALO_ALPHA = 0.25f
private const val DONE_TINT = 0.22f
private const val REVEAL_MS = 320
private const val WAVE_SCALE = 0.06f
private const val BLINK_MIN_ALPHA = 0.25f
