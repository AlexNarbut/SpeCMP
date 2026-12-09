package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.subcomponents

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_label_celsius
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_label_scale_max
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_label_scale_min
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_label_temperature
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_value_none
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpSkeleton
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterPhase
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.HeaterView
import specmp.feature.device.diagnostics.generated.resources.Res
import specmp.feature.device.diagnostics.generated.resources.diagnostics_heater_flame

/** Сегментная шкала 0–100 °C с крупным числом; при пламени — тёплое свечение и «дышащая» иконка нагрева. */
@Composable
internal fun HeaterTemperatureRing(heater: HeaterView?, maxWidth: Dp, modifier: Modifier = Modifier) {
    val accent = heaterAccent(heater)
    BoxWithConstraints(
        modifier = modifier.widthIn(max = maxWidth).fillMaxWidth().aspectRatio(VIEW_W / VIEW_H),
    ) {
        val width = this.maxWidth
        val height = this.maxHeight
        HeatScale(heater = heater, accent = accent, modifier = Modifier.fillMaxSize())
        CmpText(
            text = stringResource(Strings.string.diagnostics_heater_label_scale_min),
            style = CmpTextStyle.Additional0,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            modifier = Modifier.align(Alignment.BottomStart).padding(
                start = width * MIN_LABEL_X,
                bottom =
                    height * LABEL_Y,
            ),
        )
        CmpText(
            text = stringResource(Strings.string.diagnostics_heater_label_scale_max),
            style = CmpTextStyle.Additional0,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            modifier = Modifier.align(
                Alignment.BottomEnd,
            ).padding(end = width * MAX_LABEL_X, bottom = height * LABEL_Y),
        )
        RingCenter(heater, accent, Modifier.fillMaxSize().padding(bottom = height * CENTER_LIFT))
    }
}

@Composable
private fun RingCenter(heater: HeaterView?, accent: Color, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val phase = heater?.phase
    val wave = rememberPingPong(enabled = phase == HeaterPhase.FLAME, halfPeriodMs = WAVE_HALF_MS)
    val blink = rememberPingPong(enabled = phase == HeaterPhase.IGNITION, halfPeriodMs = BLINK_HALF_MS)
    CmpColumn(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        CmpIcon(
            painter = painterResource(Res.drawable.diagnostics_heater_flame),
            contentDescription = null,
            modifier = Modifier.size(CmpSize.iconXl).wave(wave, WaveLift).blink(blink),
            tint = accent,
        )
        val kind = when {
            heater == null -> null
            else -> heater.isOn
        }
        HeaterSwap(key = kind) { on ->
            RingValue(on, heater?.temperature ?: 0)
        }
        CmpText(
            text = stringResource(Strings.string.diagnostics_heater_label_temperature),
            style = CmpTextStyle.Additional0,
            color = colors.foregroundOnDarkSecondaryDefault,
        )
    }
}

@Composable
private fun RingValue(on: Boolean?, temperature: Int) {
    val colors = CmpTheme.colors
    when (on) {
        null -> CmpSkeleton(
            modifier = Modifier.size(width = 120.dp, height = CmpSize.iconXxl),
            shape = RoundedCornerShape(CmpRadius.controls),
        )

        true -> CmpRow(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        ) {
            CmpText(
                text = temperature.toString(),
                style = CmpTextStyle.Accent2,
                color = colors.foregroundOnDarkPrimaryDefault,
            )
            CmpText(
                text = stringResource(Strings.string.diagnostics_heater_label_celsius),
                style = CmpTextStyle.Headline1,
                color = colors.foregroundOnDarkSecondaryDefault,
            )
        }

        false -> CmpText(
            text = stringResource(Strings.string.diagnostics_heater_value_none),
            style = CmpTextStyle.Accent2,
            color = colors.foregroundOnDarkSecondaryDefault,
        )
    }
}

/** Свечение и сегменты; смена горящих сегментов — плавная смена цвета 500 мс, как `transition: stroke .5s`. */
@Composable
private fun HeatScale(heater: HeaterView?, accent: Color, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val reduceMotion = cmpReduceMotion()
    val lit = if (heater?.isOn == true) litSegments(heater.temperature) else 0
    val previous = remember { mutableIntStateOf(lit) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(lit, reduceMotion) {
        if (!reduceMotion) {
            fade.snapTo(0f)
            fade.animateTo(1f, tween(SEGMENT_FADE_MS))
        }
        previous.intValue = lit
    }
    val glowTarget = when (heater?.phase) {
        HeaterPhase.FLAME -> 1f
        HeaterPhase.IGNITION -> IGNITION_GLOW
        else -> 0f
    }
    val glowLevel by animateFloatAsState(glowTarget, tween(if (reduceMotion) 0 else GLOW_FADE_MS), label = "glow")
    val breath = rememberPingPong(enabled = heater?.phase == HeaterPhase.FLAME, halfPeriodMs = GLOW_HALF_MS)
    val unlit = colors.borderHighlight
    val segmentColors = List(SEGMENTS) { i ->
        heatColorAt(i / (SEGMENTS - 1f), colors.infoDefault, colors.warningDefault, colors.errorDefault)
    }
    val drawing = Modifier.drawWithCache {
        val unit = size.width / VIEW_W
        val segments = List(SEGMENTS) { i ->
            val angle = (START_DEG - SWEEP_DEG * i / (SEGMENTS - 1)) * PI / HALF_TURN
            val c = cos(angle).toFloat()
            val s = sin(angle).toFloat()
            Offset((CX + INNER_R * c) * unit, (CY - INNER_R * s) * unit) to
                Offset((CX + OUTER_R * c) * unit, (CY - OUTER_R * s) * unit)
        }
        val glowCenter = Offset(size.width * HALF, size.height * (GLOW_TOP + (1f - GLOW_TOP - GLOW_BOTTOM) / 2))
        val glowRx = size.width * (1f - 2 * GLOW_SIDE) / 2
        val glowRy = size.height * (1f - GLOW_TOP - GLOW_BOTTOM) / 2
        val glowBrush = Brush.radialGradient(
            colors = listOf(accent.copy(alpha = GLOW_ALPHA), Color.Transparent),
            center = glowCenter,
            radius = glowRx,
        )
        onDrawBehind {
            val breathing = if (heater?.phase ==
                HeaterPhase.FLAME
            ) {
                BREATH_MIN + (1f - BREATH_MIN) * breath.value
            } else {
                1f
            }
            val glow = glowLevel * breathing
            if (glow > 0f) {
                scale(scaleX = 1f, scaleY = glowRy / glowRx, pivot = glowCenter) {
                    drawCircle(brush = glowBrush, radius = glowRx, center = glowCenter, alpha = glow)
                }
            }
            val t = fade.value
            val before = previous.intValue
            segments.forEachIndexed { i, (start, end) ->
                val from = if (i < before) segmentColors[i] else unlit
                val to = if (i < lit) segmentColors[i] else unlit
                drawLine(
                    color = lerp(from, to, t),
                    start = start,
                    end = end,
                    strokeWidth = SEGMENT_STROKE * unit,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
    CmpBox(modifier = modifier.then(drawing))
}

/** Горят сегменты, порог которых (доля шкалы × 100 °C) не выше температуры. */
internal fun litSegments(temperature: Int): Int =
    if (temperature < 0) 0 else minOf(SEGMENTS, floor(temperature * (SEGMENTS - 1) / SCALE_MAX).toInt() + 1)

private const val SEGMENTS = 45
private val WaveLift = 4.dp
private const val SCALE_MAX = 100f
private const val VIEW_W = 300f
private const val VIEW_H = 270f
private const val CX = 150f
private const val CY = 150f
private const val INNER_R = 104f
private const val OUTER_R = 126f
private const val SEGMENT_STROKE = 8f
private const val START_DEG = 225.0
private const val SWEEP_DEG = 270.0
private const val HALF_TURN = 180.0
private const val HALF = 0.5f
private const val MIN_LABEL_X = 0.19f
private const val MAX_LABEL_X = 0.15f
private const val LABEL_Y = 0.06f
private const val CENTER_LIFT = 0.06f
private const val GLOW_SIDE = 0.14f
private const val GLOW_TOP = 0.12f
private const val GLOW_BOTTOM = 0.18f
private const val GLOW_ALPHA = 0.34f
private const val IGNITION_GLOW = 0.5f
private const val BREATH_MIN = 0.55f
private const val SEGMENT_FADE_MS = 500
private const val GLOW_FADE_MS = 300
private const val GLOW_HALF_MS = 1200
private const val WAVE_HALF_MS = 800
private const val BLINK_HALF_MS = 500
