package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.subcomponents

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import kotlin.math.round
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_format_power
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_format_voltage
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_hint_power_range
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_hint_voltage_range
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_label_power
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_label_voltage
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_status_fan_on
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_status_purge
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_status_voltage_low
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_status_voltage_ok
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_value_none
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpSkeleton
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterPhase
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.HeaterView
import specmp.feature.device.diagnostics.generated.resources.Res
import specmp.feature.device.diagnostics.generated.resources.diagnostics_heater_fan
import specmp.feature.device.diagnostics.generated.resources.diagnostics_heater_fan_off

/** Плитки напряжения и мощности: число, сегментная полоска и подпись; вентилятор крутится быстрее с мощностью. */
@Composable
internal fun HeaterTiles(heater: HeaterView?, modifier: Modifier = Modifier) {
    CmpRow(
        modifier = modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
    ) {
        VoltageTile(heater, Modifier.weight(1f).fillMaxHeight())
        PowerTile(heater, Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun VoltageTile(heater: HeaterView?, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val on = heater?.isOn == true
    val level = when {
        !on -> HeaterVoltageLevel.IDLE
        heater.voltageLow -> HeaterVoltageLevel.LOW
        else -> HeaterVoltageLevel.OK
    }
    val tone = when (level) {
        HeaterVoltageLevel.IDLE -> null
        HeaterVoltageLevel.LOW -> colors.warningDefault
        HeaterVoltageLevel.OK -> colors.successDefault
    }
    val volts = heater?.voltage ?: 0f
    HeaterTile(
        icon = rememberVectorPainter(CmpIcons.HeaterVoltage.imageVector()),
        label = stringResource(Strings.string.diagnostics_heater_label_voltage),
        loading = heater == null,
        value = if (on) voltageText(volts) else stringResource(Strings.string.diagnostics_heater_value_none),
        valueActive = on,
        iconBackground = when (level) {
            HeaterVoltageLevel.IDLE -> colors.backgroundSurfaceHighlight
            HeaterVoltageLevel.LOW -> colors.warningHighlight
            HeaterVoltageLevel.OK -> colors.successHighlight
        },
        iconTint = tone ?: colors.foregroundOnDarkSecondaryDefault,
        bars = voltageBars(volts, tone),
        caption = stringResource(level.caption),
        captionColor = tone ?: colors.foregroundOnDarkSecondaryDefault,
        modifier = modifier,
    )
}

private fun voltageBars(volts: Float, tone: Color?): ImmutableList<Color?> =
    List(BARS) { i -> if (tone != null && VOLT_FROM + i * VOLT_STEP <= volts) tone else null }.toImmutableList()

private enum class HeaterVoltageLevel(val caption: StringResource) {
    IDLE(Strings.string.diagnostics_heater_hint_voltage_range),
    LOW(Strings.string.diagnostics_heater_status_voltage_low),
    OK(Strings.string.diagnostics_heater_status_voltage_ok),
}

@Composable
private fun PowerTile(heater: HeaterView?, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val on = heater?.isOn == true
    val power = heater?.powerPercent ?: 0
    val accent = heaterAccent(heater)
    val rotation = rememberRotation(enabled = on, periodMs = fanPeriodMs(power))
    HeaterTile(
        icon = painterResource(
            if (on) Res.drawable.diagnostics_heater_fan else Res.drawable.diagnostics_heater_fan_off,
        ),
        label = stringResource(Strings.string.diagnostics_heater_label_power),
        loading = heater == null,
        value = if (on) {
            stringResource(Strings.string.diagnostics_heater_format_power, power)
        } else {
            stringResource(Strings.string.diagnostics_heater_value_none)
        },
        valueActive = on,
        iconBackground = if (on) accent.copy(alpha = ACCENT_TINT) else colors.backgroundSurfaceHighlight,
        iconTint = if (on) accent else colors.foregroundOnDarkSecondaryDefault,
        iconModifier = Modifier.rotating(rotation),
        bars = List(BARS) { i -> if (on && (i + 1) * POWER_STEP <= power) accent else null }.toImmutableList(),
        caption = stringResource(
            when (heater?.phase) {
                HeaterPhase.FLAME -> Strings.string.diagnostics_heater_status_fan_on
                HeaterPhase.IGNITION -> Strings.string.diagnostics_heater_status_purge
                else -> Strings.string.diagnostics_heater_hint_power_range
            },
        ),
        captionColor = colors.foregroundOnDarkSecondaryDefault,
        modifier = modifier,
    )
}

@Composable
private fun voltageText(volts: Float): String {
    val tenths = round(volts * TENTHS).toInt().coerceAtLeast(0)
    return stringResource(Strings.string.diagnostics_heater_format_voltage, tenths / TENTHS, tenths % TENTHS)
}

@Composable
private fun HeaterTile(
    icon: Painter,
    label: String,
    loading: Boolean,
    value: String,
    valueActive: Boolean,
    iconBackground: Color,
    iconTint: Color,
    bars: ImmutableList<Color?>,
    caption: String,
    captionColor: Color,
    modifier: Modifier = Modifier,
    iconModifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    CmpColumn(
        modifier = modifier
            .background(colors.backgroundSurfaceCard, shape)
            .border(CmpBorderWidth.listItem, colors.borderHighlight, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        CmpRow(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        ) {
            CmpBox(
                modifier = Modifier.size(CmpSize.iconXl)
                    .background(animatedHeaterColor(iconBackground), RoundedCornerShape(CmpRadius.buttons)),
                contentAlignment = Alignment.Center,
            ) {
                CmpIcon(
                    painter = icon,
                    contentDescription = null,
                    modifier = iconModifier.size(30.dp),
                    tint = animatedHeaterColor(iconTint),
                )
            }
            CmpText(text = label, style = CmpTextStyle.Headline3, color = colors.foregroundOnDarkSecondaryDefault)
        }
        HeaterSwap(key = if (loading) null else valueActive, contentAlignment = Alignment.CenterStart) { shown ->
            if (shown == null) {
                CmpSkeleton(modifier = Modifier.size(width = 90.dp, height = 36.dp))
            } else {
                CmpText(
                    text = value,
                    style = CmpTextStyle.Accent3,
                    color = if (valueActive) {
                        colors.foregroundOnDarkPrimaryDefault
                    } else {
                        colors.foregroundOnDarkSecondaryDefault
                    },
                    maxLines = 1,
                    autoSize = true,
                )
            }
        }
        SegmentBar(bars)
        HeaterSwap(key = caption, contentAlignment = Alignment.CenterStart) {
            CmpText(text = it, style = CmpTextStyle.Additional0, color = animatedHeaterColor(captionColor))
        }
    }
}

@Composable
private fun SegmentBar(bars: ImmutableList<Color?>) {
    val idle = CmpTheme.colors.borderHighlight
    val duration = if (cmpReduceMotion()) 0 else BAR_FADE_MS
    CmpRow(modifier = Modifier.height(10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        bars.forEach { color ->
            val shown by animateColorAsState(color ?: idle, tween(duration), label = "bar")
            CmpBox(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(shown, RoundedCornerShape(CmpRadius.checkbox)),
            )
        }
    }
}

/** Оборот за 1,4 с при нуле и за 0,4 с при 100 %. */
internal fun fanPeriodMs(powerPercent: Int): Int =
    ((FAN_SLOWEST_S - powerPercent.coerceIn(0, MAX_PERCENT) / PERCENT) * MS_IN_S).toInt()

private const val BARS = 10
private const val VOLT_FROM = 10f
private const val VOLT_STEP = 0.5f
private const val POWER_STEP = 10
private const val TENTHS = 10
private const val ACCENT_TINT = 0.18f
private const val BAR_FADE_MS = 400
private const val FAN_SLOWEST_S = 1.4f
private const val MAX_PERCENT = 100
private const val PERCENT = 100f
private const val MS_IN_S = 1000
