package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel.subcomponents

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_format_level
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_hint_screen_on
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_title_level
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpSpacer
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpClickableSurface
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

@Composable
internal fun FuelLevelPicker(
    percents: ImmutableList<Int>,
    selected: Int?,
    enabled: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    CmpCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CmpRadius.cardLarge),
        border = BorderStroke(CmpBorderWidth.listItem, colors.borderHighlight),
        containerColor = colors.backgroundSurfaceCard,
    ) {
        CmpColumn(
            modifier = Modifier.fillMaxWidth().padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            CmpText(
                text = stringResource(Strings.string.diagnostics_fuel_title_level),
                style = CmpTextStyle.Headline2,
                color = colors.foregroundOnDarkPrimaryDefault,
            )
            LevelGrid(percents, selected, enabled, onSelect)
            CmpRow(
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CmpIcon(
                    icon = CmpIcons.BrightnessHigh,
                    contentDescription = null,
                    tint = colors.foregroundOnDarkSecondaryDefault,
                    modifier = Modifier.size(HintIcon),
                )
                CmpText(
                    text = stringResource(Strings.string.diagnostics_fuel_hint_screen_on),
                    style = CmpTextStyle.Paragraph3,
                    color = colors.foregroundOnDarkSecondaryDefault,
                )
            }
        }
    }
}

@Composable
private fun LevelGrid(percents: ImmutableList<Int>, selected: Int?, enabled: Boolean, onSelect: (Int) -> Unit) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gap = CmpSpacing.space8
        val columns = ((maxWidth + gap) / (MinCell + gap)).toInt().coerceIn(1, percents.size)
        CmpColumn(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            percents.indices.chunked(columns).forEach { row ->
                CmpRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { index ->
                        LevelCell(
                            percent = percents[index],
                            selected = index == selected,
                            enabled = enabled,
                            onClick = { onSelect(index) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - row.size) { CmpSpacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun LevelCell(percent: Int, selected: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = CmpTheme.colors
    val spec = if (cmpReduceMotion()) {
        snap()
    } else {
        tween<Color>(
            CmpMotion.STANDARD_MS,
            easing = CmpMotion.standardEasing,
        )
    }
    val container by animateColorAsState(
        if (selected) colors.brandPrimaryDefault else colors.backgroundSurfaceHighlight,
        spec,
        label = "fuelLevelContainer",
    )
    val content by animateColorAsState(
        if (selected) colors.onBrand else colors.foregroundOnDarkPrimaryDefault,
        spec,
        label = "fuelLevelContent",
    )
    CmpClickableSurface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .height(CmpSize.buttonXl)
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            },
        shape = RoundedCornerShape(CmpRadius.controls),
        color = container,
        contentColor = content,
    ) {
        CmpBox(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CmpText(
                text = stringResource(Strings.string.diagnostics_fuel_format_level, percent),
                style = CmpTextStyle.Headline3,
                color = content,
            )
        }
    }
}

private val MinCell = 64.dp
private val HintIcon = 20.dp
