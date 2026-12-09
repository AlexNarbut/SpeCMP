package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.subcomponents

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_hint_stale
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_loading_hint
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_loading_title
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_status_live
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_status_received_ago
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_status_received_now
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_status_stale
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/** Полоса статуса под шапкой: загрузка / «Статус обновляется» с возрастом снимка / «Не обновляется N с». */
@Composable
internal fun ClimateStatusStrip(
    loading: Boolean,
    stale: Boolean,
    receivedSecondsAgo: Int,
    padding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    val reduceMotion = cmpReduceMotion()
    val target = if (stale) colors.warningHighlight else colors.backgroundSurfaceUltraHighlight
    val background by animateColorAsState(
        targetValue = target,
        animationSpec = if (reduceMotion) snap() else tween(CmpMotion.STANDARD_MS),
        label = "climate-strip",
    )
    val (title, subtitle) = when {
        loading -> stringResource(Strings.string.diagnostics_climate_loading_title) to
            stringResource(Strings.string.diagnostics_climate_loading_hint)

        stale -> stringResource(Strings.string.diagnostics_climate_status_stale, receivedSecondsAgo) to
            stringResource(Strings.string.diagnostics_climate_hint_stale)

        else -> stringResource(Strings.string.diagnostics_climate_status_live) to
            if (receivedSecondsAgo < FRESH_SECONDS) {
                stringResource(Strings.string.diagnostics_climate_status_received_now)
            } else {
                stringResource(Strings.string.diagnostics_climate_status_received_ago, receivedSecondsAgo)
            }
    }
    CmpColumn(
        modifier = modifier
            .fillMaxWidth()
            .background(background)
            .then(
                if (reduceMotion) {
                    Modifier
                } else {
                    Modifier.animateContentSize(tween(RESIZE_MS, easing = CmpMotion.standardEasing))
                },
            ),
    ) {
        CmpRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = CmpSize.hold)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(padding)
                .padding(vertical = CmpSpacing.space8),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val mode = when {
                loading -> StripMode.LOADING
                stale -> StripMode.STALE
                else -> StripMode.LIVE
            }
            Crossfade(
                targetState = mode,
                modifier = Modifier.size(CmpSize.iconM),
                animationSpec = if (reduceMotion) snap() else tween(CmpMotion.STANDARD_MS),
                label = "climate-strip-indicator",
            ) { target ->
                CmpBox(modifier = Modifier.size(CmpSize.iconM), contentAlignment = Alignment.Center) {
                    StripIndicator(target, reduceMotion)
                }
            }
            CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TextGap)) {
                CmpText(text = title, style = CmpTextStyle.Headline3, color = colors.foregroundOnDarkPrimaryDefault)
                CmpText(
                    text = subtitle,
                    style = CmpTextStyle.Paragraph3,
                    color = colors.foregroundOnDarkSecondaryDefault,
                )
            }
        }
        CmpDivider()
    }
}

private enum class StripMode { LOADING, STALE, LIVE }

@Composable
private fun StripIndicator(mode: StripMode, reduceMotion: Boolean) {
    val colors = CmpTheme.colors
    when (mode) {
        StripMode.LOADING -> CmpCircularProgressIndicator(
            modifier = Modifier.size(SpinnerSize),
            strokeWidth = SpinnerStroke,
            color = colors.brandPrimaryDefault,
            trackColor = colors.brandPrimaryDefault.copy(alpha = TRACK_ALPHA),
        )

        StripMode.STALE -> CmpIcon(icon = CmpIcons.SyncProblem, contentDescription = null, tint = colors.warningDefault)

        StripMode.LIVE -> LiveDot(reduceMotion)
    }
}

@Composable
private fun LiveDot(reduceMotion: Boolean) {
    val color = CmpTheme.colors.successDefault
    val ring = if (reduceMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "climate-live")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(PULSE_MS, easing = LinearOutSlowInEasing), RepeatMode.Restart),
            label = "climate-live-ring",
        )
        value
    }
    CmpBox(
        modifier = Modifier
            .size(DotSize)
            .drawBehind {
                if (ring > 0f) {
                    drawCircle(
                        color = color.copy(alpha = RING_ALPHA * (1f - ring)),
                        radius = size.minDimension / 2 + RingSpread.toPx() * ring,
                    )
                }
            }
            .background(color, CircleShape),
    )
}

private const val FRESH_SECONDS = 2
private const val RESIZE_MS = 320
private const val PULSE_MS = 1800
private const val RING_ALPHA = 0.6f
private const val TRACK_ALPHA = 0.25f
private val DotSize = CmpSpacing.space12
private val RingSpread = CmpSpacing.space8
private val SpinnerSize = 22.dp
private val TextGap = 2.dp
private val SpinnerStroke = CmpBorderWidth.focus
