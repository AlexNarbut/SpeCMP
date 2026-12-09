package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.subcomponents

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_a11y_edit_time
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_a11y_less
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_a11y_more
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_hint_pulse
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_hint_unlimited
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_label_pulse_scope
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_label_unlimited
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_title_pulse
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpStepButton
import ru.alarmtrade.specmp.core.ui.view.chip.CmpChip
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.input.CmpSwitch
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpFlowRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputPulse
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.PulsePresets
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.secondsText

/** Карточка времени импульса: ±0,1 с, быстрые значения, тап по значению — точный ввод, «Без ограничения». */
@Composable
internal fun PulseCard(
    pulseTenths: Int,
    unlimited: Boolean,
    onStep: (Int) -> Unit,
    onPreset: (Int) -> Unit,
    onEdit: () -> Unit,
    onUnlimitedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val presetsAlpha by animateFloatAsState(
        targetValue = if (unlimited) DISABLED_ALPHA else 1f,
        animationSpec = if (cmpReduceMotion()) snap() else tween(FADE_MS, easing = CmpMotion.standardEasing),
        label = "presetsAlpha",
    )
    val colors = CmpTheme.colors
    CmpCard(modifier = modifier.fillMaxWidth()) {
        CmpColumn(
            modifier = Modifier.padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CardGap),
        ) {
            CmpFlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                CmpText(stringResource(Strings.string.diagnostics_outputs_title_pulse), style = CmpTextStyle.Headline2)
                CmpText(
                    text = stringResource(Strings.string.diagnostics_outputs_label_pulse_scope),
                    style = CmpTextStyle.Paragraph3,
                    color = colors.foregroundOnDarkSecondaryDefault,
                )
            }
            PulseStepper(pulseTenths, unlimited, onStep, onEdit)
            CmpFlowRow(
                modifier = Modifier.alpha(presetsAlpha),
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            ) {
                PulsePresets.forEach { preset ->
                    CmpChip(
                        text = secondsText(preset),
                        onClick = { if (!unlimited) onPreset(preset) },
                        selected = !unlimited && preset == pulseTenths,
                    )
                }
            }
            CmpText(
                text = stringResource(Strings.string.diagnostics_outputs_hint_pulse),
                style = CmpTextStyle.Paragraph3,
                color = colors.foregroundOnDarkSecondaryDefault,
            )
            CmpDivider()
            UnlimitedSwitch(unlimited, onUnlimitedChange)
        }
    }
}

@Composable
private fun PulseStepper(pulseTenths: Int, unlimited: Boolean, onStep: (Int) -> Unit, onEdit: () -> Unit) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    val editLabel = stringResource(Strings.string.diagnostics_outputs_a11y_edit_time)
    CmpRow(
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpStepButton(
            icon = CmpIcons.Remove,
            contentDescription = stringResource(Strings.string.diagnostics_outputs_a11y_less),
            onStep = { onStep(-1) },
            enabled = !unlimited && pulseTenths > OutputPulse.MIN,
        )
        CmpRow(
            modifier = Modifier
                .weight(1f)
                .height(StepperHeight)
                .background(colors.backgroundSurfaceHighlight, shape)
                .cmpPressable(onClick = onEdit, enabled = !unlimited, shape = shape)
                .semantics { contentDescription = editLabel },
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Crossfade(
                targetState = unlimited,
                animationSpec = if (cmpReduceMotion()) snap() else tween(FADE_MS, easing = CmpMotion.standardEasing),
                label = "pulseValue",
            ) { shownUnlimited ->
                CmpRow(
                    horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (shownUnlimited) {
                        CmpText(
                            stringResource(Strings.string.diagnostics_outputs_label_unlimited),
                            style = CmpTextStyle.Headline2,
                        )
                    } else {
                        CmpText(secondsText(pulseTenths), style = CmpTextStyle.Title2)
                        CmpIcon(
                            icon = CmpIcons.Edit,
                            contentDescription = null,
                            tint = colors.foregroundOnDarkSecondaryDefault,
                        )
                    }
                }
            }
        }
        CmpStepButton(
            icon = CmpIcons.Add,
            contentDescription = stringResource(Strings.string.diagnostics_outputs_a11y_more),
            onStep = { onStep(1) },
            enabled = !unlimited && pulseTenths < OutputPulse.MAX,
        )
    }
}

@Composable
private fun UnlimitedSwitch(unlimited: Boolean, onChange: (Boolean) -> Unit) {
    CmpRow(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = CmpSize.hold)
            .toggleable(value = unlimited, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TextGap)) {
            CmpText(stringResource(Strings.string.diagnostics_outputs_label_unlimited), style = CmpTextStyle.Headline3)
            CmpText(
                text = stringResource(Strings.string.diagnostics_outputs_hint_unlimited),
                style = CmpTextStyle.Paragraph3,
                color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            )
        }
        CmpSwitch(checked = unlimited, onCheckedChange = null)
    }
}

private val CardGap = 14.dp
private val TextGap = 2.dp
private val StepperHeight = CmpSize.hold
private const val DISABLED_ALPHA = 0.4f
private const val FADE_MS = 250
