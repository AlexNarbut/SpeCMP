package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed.subcomponents

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_a11y_gauge
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_format_rpm
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_label_marker
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_label_unit
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_label_zone
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_status_live
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_idlespeed_title_current
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.effect.CmpAnimatedVisibility
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpFlowRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpTachometer
import ru.alarmtrade.specmp.core.ui.view.progress.CmpTachometerDefaults
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import specmp.feature.device.diagnostics.generated.resources.Res
import specmp.feature.device.diagnostics.generated.resources.diagnostics_idlespeed_gauge

/** Карточка «Текущие обороты»: тахометр, «сейчас» при работающем двигателе, легенда зоны и записанного значения. */
@Composable
internal fun IdleSpeedGaugeCard(rpm: Int?, savedRpm: Int?, maxWidth: Dp, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val zone = CmpTachometerDefaults.IdleZone
    val marker = savedRpm.takeIf { rpm != null }
    CmpCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardRadius),
        border = BorderStroke(CmpBorderWidth.listItem, colors.borderHighlight),
        containerColor = colors.backgroundSurfaceCard,
    ) {
        CmpColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CmpSpacing.space20, vertical = CmpSpacing.space24),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
        ) {
            Header(live = rpm != null && rpm > 0)
            CmpTachometer(
                value = rpm,
                unit = stringResource(Strings.string.diagnostics_idlespeed_label_unit),
                contentDescription = stringResource(Strings.string.diagnostics_idlespeed_a11y_gauge),
                valueDescription = rpm?.let { stringResource(Strings.string.diagnostics_idlespeed_format_rpm, it) },
                marker = marker,
                zone = zone,
                maxWidth = maxWidth,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            CmpFlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space20, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(LegendRowGap),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                LegendItem(
                    text = stringResource(Strings.string.diagnostics_idlespeed_label_zone, zone.from, zone.to),
                    swatch = colors.successDefault.copy(alpha = ZONE_ALPHA),
                    swatchWidth = ZoneSwatchWidth,
                    swatchHeight = ZoneSwatchHeight,
                )
                IdleSpeedMarkerLegend(marker)
            }
        }
    }
}

@Composable
private fun Header(live: Boolean) {
    val secondary = CmpTheme.colors.foregroundOnDarkSecondaryDefault
    CmpRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(
            painter = painterResource(Res.drawable.diagnostics_idlespeed_gauge),
            contentDescription = null,
            tint = secondary,
            modifier = Modifier.size(HeaderIconSize),
        )
        CmpText(
            text = stringResource(Strings.string.diagnostics_idlespeed_title_current),
            style = CmpTextStyle.Headline3,
            color = secondary,
            modifier = Modifier.weight(1f),
        )
        CmpAnimatedVisibility(visible = live) {
            CmpRow(
                horizontalArrangement = Arrangement.spacedBy(LiveGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiveDot()
                CmpText(
                    text = stringResource(Strings.string.diagnostics_idlespeed_status_live),
                    style = CmpTextStyle.Additional0,
                    color = secondary,
                )
            }
        }
    }
}

@Composable
private fun LiveDot() {
    val color = CmpTheme.colors.successDefault
    val spread = if (cmpReduceMotion()) {
        null
    } else {
        rememberInfiniteTransition(label = "idlespeed-live").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(LIVE_PULSE_MS, easing = LinearOutSlowInEasing),
                RepeatMode.Restart,
            ),
            label = "idlespeed-live-ring",
        )
    }
    // Кольцо читается в фазе draw: пульс не рекомпозирует строку.
    CmpBox(
        modifier = Modifier
            .size(LiveDotSize)
            .drawBehind {
                val progress = spread?.value ?: return@drawBehind
                drawCircle(
                    color = color.copy(alpha = LIVE_RING_ALPHA * (1f - progress)),
                    radius = size.minDimension / 2 + LiveRingSpread.toPx() * progress,
                )
            }
            .background(color, CircleShape),
    )
}

@Composable
private fun LegendItem(text: String, swatch: Color, swatchWidth: Dp, swatchHeight: Dp) {
    CmpRow(
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpBox(modifier = Modifier.size(swatchWidth, swatchHeight).background(swatch, RoundedCornerShape(SwatchRadius)))
        CmpText(text = text, style = CmpTextStyle.Paragraph3, color = CmpTheme.colors.foregroundOnDarkSecondaryDefault)
    }
}

private const val ZONE_ALPHA = 0.75f
private const val LIVE_RING_ALPHA = 0.6f
private const val LIVE_PULSE_MS = 1800
private val LiveGap = 6.dp
private val LegendRowGap = 6.dp
private val CardRadius = 18.dp
private val HeaderIconSize = 40.dp
private val LiveDotSize = 10.dp
private val LiveRingSpread = CmpSpacing.space8
private val SwatchRadius = 3.dp
private val ZoneSwatchWidth = 20.dp
private val ZoneSwatchHeight = 5.dp
private val MarkerSwatchHeight = 16.dp

@Composable
private fun IdleSpeedMarkerLegend(marker: Int?) {
    var last by remember { mutableStateOf(marker) }
    LaunchedEffect(marker) { if (marker != null) last = marker }
    CmpAnimatedVisibility(visible = marker != null) {
        (marker ?: last)?.let {
            LegendItem(
                text = stringResource(Strings.string.diagnostics_idlespeed_label_marker, it),
                swatch = CmpTheme.colors.foregroundOnDarkPrimaryDefault,
                swatchWidth = ZoneSwatchHeight,
                swatchHeight = MarkerSwatchHeight,
            )
        }
    }
}
