package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.subcomponents

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_hint_flame
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_hint_ignition
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_hint_loading
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_hint_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_item_phase_flame
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_item_phase_ignition
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_item_phase_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_label_live
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_status_flame
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_status_ignition
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_status_loading
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_status_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_value_type_eberspacher
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_value_type_unknown
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_value_type_webasto
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpTag
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterPhase
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterType
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.HeaterView

/** Главная карточка: шкала температуры, статус словами и фазы «Выключен → Розжиг → Пламя». */
@Composable
internal fun HeaterHeroCard(heater: HeaterView?, ringMaxWidth: Dp, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardLarge)
    CmpColumn(
        modifier = modifier
            .background(colors.backgroundSurfaceCard, shape)
            .border(CmpBorderWidth.listItem, colors.borderHighlight, shape)
            .padding(
                start = CmpSpacing.space16,
                end = CmpSpacing.space16,
                top = CmpSpacing.space16,
                bottom = CmpSpacing.space20,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        HeroHeader(heater)
        HeaterTemperatureRing(heater = heater, maxWidth = ringMaxWidth)
        HeroStatus(heater, Modifier.offset(y = (-4).dp))
        PhaseSteps(heater, Modifier.fillMaxWidth().padding(top = CmpSpacing.space8))
    }
}

@Composable
private fun HeroHeader(heater: HeaterView?) {
    HeaterSwap(key = heater?.type, modifier = Modifier.fillMaxWidth().height(CmpSize.tag)) { type ->
        HeroHeaderRow(type)
    }
}

@Composable
private fun HeroHeaderRow(type: HeaterType?) {
    CmpRow(
        modifier = Modifier.fillMaxWidth().height(CmpSize.tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (type == null) {
            CmpBox {}
        } else {
            CmpTag(text = stringResource(type.label()), uppercase = false)
            CmpRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiveDot()
                CmpText(
                    text = stringResource(Strings.string.diagnostics_heater_label_live),
                    style = CmpTextStyle.Additional0,
                    color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                )
            }
        }
    }
}

@Composable
private fun HeroStatus(heater: HeaterView?, modifier: Modifier = Modifier) {
    val (title, hint) = when (heater?.phase) {
        null -> Strings.string.diagnostics_heater_status_loading to Strings.string.diagnostics_heater_hint_loading

        HeaterPhase.OFF -> Strings.string.diagnostics_heater_status_off to Strings.string.diagnostics_heater_hint_off

        HeaterPhase.IGNITION ->
            Strings.string.diagnostics_heater_status_ignition to Strings.string.diagnostics_heater_hint_ignition

        HeaterPhase.FLAME ->
            Strings.string.diagnostics_heater_status_flame to Strings.string.diagnostics_heater_hint_flame
    }
    HeaterSwap(key = title to hint, modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
        HeroStatusTexts(it.first, it.second)
    }
}

@Composable
private fun HeroStatusTexts(title: StringResource, hint: StringResource) {
    CmpColumn(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        CmpText(
            text = stringResource(title),
            style = CmpTextStyle.Headline1,
            color = CmpTheme.colors.foregroundOnDarkPrimaryDefault,
            textAlign = TextAlign.Center,
        )
        CmpText(
            text = stringResource(hint),
            style = CmpTextStyle.Paragraph3,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PhaseSteps(heater: HeaterView?, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val variant = colors.foregroundOnDarkSecondaryDefault
    val currentIndex = heater?.phase?.ordinal ?: -1
    val phaseColors = listOf(colors.foregroundOnDarkSecondaryDefault, colors.infoDefault, colors.warningDefault)
    val reached = if (currentIndex == HeaterPhase.FLAME.ordinal) colors.warningDefault else colors.infoDefault
    val lineColors = (1 until PHASES.size).map { i ->
        animatedHeaterColor(if (i <= currentIndex) reached else colors.borderHighlight)
    }
    CmpRow(
        modifier = modifier
            .alpha(if (heater == null) LOADING_ALPHA else 1f)
            .phaseConnectors(lineColors, PhaseSize / 2),
    ) {
        PHASES.forEachIndexed { index, (icon, label) ->
            val current = index == currentIndex
            CmpColumn(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val color = phaseColors[index]
                PhaseCircle(color = color, current = current, done = index < currentIndex, neutral = index == 0) {
                    CmpIcon(
                        icon = icon,
                        contentDescription = null,
                        modifier = Modifier.size(26.dp),
                        tint = animatedHeaterColor(
                            when {
                                current && index == 0 -> colors.foregroundOnDarkPrimaryDefault
                                current -> colors.staticWhite
                                index < currentIndex -> color
                                else -> colors.foregroundOnDarkSecondaryDefault
                            },
                        ),
                    )
                }
                CmpText(
                    text = stringResource(label),
                    style = if (current) CmpTextStyle.Additional0 else CmpTextStyle.Paragraph3,
                    color = animatedHeaterColor(if (current) colors.foregroundOnDarkPrimaryDefault else variant),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private fun HeaterType.label(): StringResource = when (this) {
    HeaterType.WEBASTO -> Strings.string.diagnostics_heater_value_type_webasto
    HeaterType.EBERSPACHER -> Strings.string.diagnostics_heater_value_type_eberspacher
    HeaterType.UNKNOWN -> Strings.string.diagnostics_heater_value_type_unknown
}

private val PHASES = listOf(
    CmpIcons.PowerSettingsNew to Strings.string.diagnostics_heater_item_phase_off,
    CmpIcons.Autorenew to Strings.string.diagnostics_heater_item_phase_ignition,
    CmpIcons.Whatshot to Strings.string.diagnostics_heater_item_phase_flame,
)

private const val LOADING_ALPHA = 0.35f
