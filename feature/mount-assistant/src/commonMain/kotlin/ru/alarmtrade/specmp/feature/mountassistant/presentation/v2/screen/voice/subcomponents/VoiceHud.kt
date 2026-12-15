package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.isActive
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceCoreMode
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceTag

private const val NANOS_IN_SECOND = 1e9f
private const val FULL_TURN = 360f
private const val TWO_PI = (2 * PI).toFloat()

/** Секунды с начала показа для бесконечных анимаций HUD: читается только в фазе рисования, без рекомпозиции. */
@Composable
internal fun rememberHudTime(running: Boolean): FloatState {
    val time = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (isActive) {
            withFrameNanos { now -> time.floatValue = (now - start) / NANOS_IN_SECOND }
        }
    }
    return time
}

/** 0..1..0 по косинусу с периодом [period] секунд. */
internal fun wave(time: Float, period: Float): Float = (1f - cos(TWO_PI * time / period)) / 2f

private const val OUTER_ALPHA = 0.55f
private const val TICKS_ALPHA = 0.7f
private const val TICKS = 48
private const val TICKS_RING = 0.43f
private const val TICK_FROM = 0.877f
private const val TICK_TO = 0.99f
private const val TICK_WIDTH = 0.021f
private const val ARC_RING = 0.36f
private const val ARC_START = -135f
private const val ARC_QUARTER = 90f
private const val MID_RING = 0.28f
private const val MID_ALPHA = 0.4f
private const val GLOW_RING = 0.2f
private const val GLOW_HALO = 0.25f
private const val GLOW_HALO_ALPHA = 0.3f
private const val GLOW_CENTER_ALPHA = 0.85f
private const val GLOW_EDGE_ALPHA = 0.35f
private const val GLOW_EDGE_STOP = 0.78f
private const val PULSE_SCALE = 0.06f
private const val PULSE_ALPHA = 0.15f
private const val DEAD_ALPHA = 0.5f
private const val DEAD_ICON = 0.2f
private val ThinStroke = 1.5.dp
private val ArcStroke = 3.dp
private val Dash = 6.dp

private class CoreSpeed(val outer: Float, val ticks: Float, val arc: Float, val pulse: Float)

private fun VoiceCoreMode.speed(): CoreSpeed = when (this) {
    VoiceCoreMode.BUSY -> CoreSpeed(outer = 4f, ticks = 3f, arc = 1.2f, pulse = 1.6f)
    VoiceCoreMode.CONNECT -> CoreSpeed(outer = 24f, ticks = 40f, arc = 2.4f, pulse = 4f)
    VoiceCoreMode.ACTIVE -> CoreSpeed(outer = 24f, ticks = 40f, arc = 8f, pulse = 0.9f)
    VoiceCoreMode.IDLE, VoiceCoreMode.DEAD -> CoreSpeed(outer = 24f, ticks = 40f, arc = 8f, pulse = 4f)
}

/** Ядро-реактор: кольца вращаются, центр пульсирует; состояние — скоростью, дугами и пунктиром. */
@Composable
internal fun VoiceCore(size: Dp, color: Color, mode: VoiceCoreMode, time: FloatState, modifier: Modifier = Modifier) {
    CmpBox(
        modifier = modifier.size(size).alpha(if (mode == VoiceCoreMode.DEAD) DEAD_ALPHA else 1f),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) { drawCore(time.floatValue, color, mode) }
        if (mode == VoiceCoreMode.DEAD) {
            CmpIcon(
                icon = CmpIcons.MicOff,
                contentDescription = null,
                modifier = Modifier.size(size * DEAD_ICON),
                tint = color,
            )
        }
    }
}

private fun DrawScope.drawCore(time: Float, color: Color, mode: VoiceCoreMode) {
    val side = size.minDimension
    val speed = mode.speed()
    rotate(FULL_TURN * time / speed.outer) {
        drawCircle(
            color = color.copy(alpha = OUTER_ALPHA),
            radius = side / 2 - ThinStroke.toPx(),
            style = Stroke(
                width = ThinStroke.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(Dash.toPx(), Dash.toPx())),
            ),
        )
    }
    rotate(-FULL_TURN * time / speed.ticks) { drawTicks(color.copy(alpha = TICKS_ALPHA), side * TICKS_RING) }
    val arcRadius = side * ARC_RING
    rotate(FULL_TURN * time / speed.arc) {
        drawArc(
            color = color,
            startAngle = ARC_START,
            sweepAngle = if (mode == VoiceCoreMode.BUSY) ARC_QUARTER * 2 else ARC_QUARTER,
            useCenter = false,
            topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
            size = Size(arcRadius * 2, arcRadius * 2),
            style = Stroke(width = ArcStroke.toPx()),
        )
    }
    drawCircle(color.copy(alpha = MID_ALPHA), radius = side * MID_RING, style = Stroke(width = ThinStroke.toPx()))
    if (mode != VoiceCoreMode.CONNECT) drawGlow(color, side, wave(time, speed.pulse))
}

private fun DrawScope.drawTicks(color: Color, ring: Float) {
    val width = ring * TICK_WIDTH
    repeat(TICKS) { index ->
        val angle = TWO_PI * index / TICKS
        val direction = Offset(cos(angle), sin(angle))
        drawLine(color, center + direction * (ring * TICK_FROM), center + direction * (ring * TICK_TO), width)
    }
}

private fun DrawScope.drawGlow(color: Color, side: Float, pulse: Float) {
    val radius = side * GLOW_RING * (1f + PULSE_SCALE * pulse)
    val strength = 1f - PULSE_ALPHA + PULSE_ALPHA * pulse
    val halo = radius + side * GLOW_HALO
    drawCircle(
        brush = Brush.radialGradient(
            0f to color.copy(alpha = GLOW_HALO_ALPHA * strength),
            1f to Color.Transparent,
            center = center,
            radius = halo,
        ),
        radius = halo,
    )
    drawCircle(
        brush = Brush.radialGradient(
            0f to color.copy(alpha = GLOW_CENTER_ALPHA * strength),
            GLOW_EDGE_STOP to color.copy(alpha = GLOW_EDGE_ALPHA * strength),
            1f to Color.Transparent,
            center = center,
            radius = radius,
        ),
        radius = radius,
    )
}

private const val WAVE_MIN = 0.35f
private const val WAVE_SPREAD = 0.65f
private const val WAVE_REST = 0.25f
private const val WAVE_LEVEL_FLOOR = 0.4f
private const val WAVE_ON_ALPHA = 0.9f
private const val WAVE_OFF_ALPHA = 0.35f
private const val WAVE_PERIOD = 0.7f
private const val WAVE_PERIOD_STEP = 0.13f
private const val WAVE_PERIODS = 5
private const val WAVE_DELAY = 0.11f
private const val WAVE_DELAYS = 7
private const val WAVE_BARS = 24
private val WaveBar = 4.dp
private val WaveGap = 3.dp
private val WaveHeight = 36.dp

/** Полосы уровня звука: высота — от [level] (0..1), без речи ([active] = false) — точки. */
@Composable
internal fun VoiceWave(
    color: Color,
    active: Boolean,
    time: FloatState,
    level: () -> Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(width = WaveBar * WAVE_BARS + WaveGap * (WAVE_BARS - 1), height = WaveHeight)) {
        val now = time.floatValue
        val gain = WAVE_LEVEL_FLOOR + (1f - WAVE_LEVEL_FLOOR) * level().coerceIn(0f, 1f)
        val bar = WaveBar.toPx()
        repeat(WAVE_BARS) { index ->
            val shape = WAVE_MIN + WAVE_SPREAD * abs(sin(index * 1.7f) * cos(index * 0.45f))
            val period = WAVE_PERIOD + index % WAVE_PERIODS * WAVE_PERIOD_STEP
            val motion = WAVE_REST + (1f - WAVE_REST) * wave(now + index % WAVE_DELAYS * WAVE_DELAY, period)
            val height = if (active) size.height * shape * motion * gain else bar
            drawRoundRect(
                color = color.copy(alpha = if (active) WAVE_ON_ALPHA else WAVE_OFF_ALPHA),
                topLeft = Offset(index * (bar + WaveGap.toPx()), (size.height - height) / 2),
                size = Size(bar, height),
                cornerRadius = CornerRadius(bar / 2),
            )
        }
    }
}

private const val SCENE_GLOW_TOP = 0.28f
private const val SCENE_GLOW_RADIUS = 0.64f
private const val SCENE_GLOW_ALPHA = 0.14f
private const val SCENE_GLOW_MID_ALPHA = 0.05f
private const val SCENE_GLOW_MID_STOP = 0.54f
private const val SCENE_BREATH = 8f
private const val SCENE_BREATH_REST = 0.75f

/** «Дышащее» свечение сцены в цвет состояния поверх фона страницы. */
internal fun Modifier.voiceSceneGlow(color: Color, time: FloatState): Modifier = drawBehind {
    val breath = SCENE_BREATH_REST + (1f - SCENE_BREATH_REST) * wave(time.floatValue, SCENE_BREATH)
    val radius = size.width * SCENE_GLOW_RADIUS
    val middle = Offset(size.width / 2, size.height * SCENE_GLOW_TOP)
    drawCircle(
        brush = Brush.radialGradient(
            0f to color.copy(alpha = SCENE_GLOW_ALPHA * breath),
            SCENE_GLOW_MID_STOP to color.copy(alpha = SCENE_GLOW_MID_ALPHA * breath),
            1f to Color.Transparent,
            center = middle,
            radius = radius,
        ),
        radius = radius,
        center = middle,
    )
}

private val TagDot = 8.dp

/** Подпись состояния с точкой в цвет состояния. */
@Composable
internal fun VoiceStatusTag(tag: VoiceTag, color: Color, modifier: Modifier = Modifier) {
    CmpRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpBox(modifier = Modifier.size(TagDot).background(color, CircleShape))
        CmpText(text = stringResource(tag.text()), style = CmpTextStyle.Mono2, color = color, uppercase = true)
    }
}

private val BracketLength = 18.dp
private val BracketWidth = 3.dp
private val BracketInset = 5.dp
private val PanelPadding = 20.dp

private fun Modifier.hudBrackets(color: Color): Modifier = drawWithContent {
    drawContent()
    val length = BracketLength.toPx()
    val width = BracketWidth.toPx()
    val out = BracketInset.toPx() - width / 2
    listOf(-out to -out, size.width + out to -out, -out to size.height + out, size.width + out to size.height + out)
        .forEach { (x, y) ->
            val inwardX = if (x < 0) length else -length
            val inwardY = if (y < 0) length else -length
            drawLine(color, Offset(x, y), Offset(x + inwardX, y), width)
            drawLine(color, Offset(x, y), Offset(x, y + inwardY), width)
        }
}

/** Карточка HUD с уголками в цвет состояния. */
@Composable
internal fun VoicePanel(
    color: Color,
    modifier: Modifier = Modifier,
    padding: Dp = PanelPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    CmpCard(
        modifier = modifier.fillMaxWidth().hudBrackets(color),
        border = BorderStroke(CmpBorderWidth.listItem, CmpTheme.colors.borderLight),
    ) {
        CmpColumn(modifier = Modifier.padding(padding), content = content)
    }
}
