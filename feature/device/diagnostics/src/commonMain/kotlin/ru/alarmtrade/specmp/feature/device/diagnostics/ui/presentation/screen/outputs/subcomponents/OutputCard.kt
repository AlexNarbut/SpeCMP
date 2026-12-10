package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.subcomponents

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_btn_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_btn_pulse
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_btn_running
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_item_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_item_pulse
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_label_pin
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_label_timer_channels
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_label_wireless
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_status_left
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_status_on
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_status_running
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_value_not_assigned
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandTone
import ru.alarmtrade.specmp.core.ui.view.effect.CmpAnimatedVisibility
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpFlowRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpTag
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.CommandErrorNotice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandButton
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputItem
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputRowState
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputRun
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputWireItem
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.decimalSeconds

/** Уже — кнопка импульса под именем на всю ширину: справа под имя оставалось бы меньше одного слова. */
internal fun isNarrowOutputCard(width: Dp): Boolean = width < NarrowCardWidth

/**
 * Строка выхода: имя, функции, кнопка импульса, таймерные каналы, провода;
 * пока выход работает — рамка и отметка под именем.
 * [stacked] — кнопка под именем на всю ширину карточки ([isNarrowOutputCard]).
 */
@Composable
internal fun OutputCard(
    output: OutputItem,
    row: OutputRowState,
    idleCaption: String,
    buttonWidth: Dp,
    stacked: Boolean,
    onPulse: () -> Unit,
    onOpenFirmware: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    val running = row.run != null
    val reduce = cmpReduceMotion()
    val borderColor by animateColorAsState(
        targetValue = if (running) colors.brandPrimaryDefault else colors.borderHighlight,
        animationSpec = if (reduce) snap() else tween(COLOR_MS, easing = CmpMotion.standardEasing),
        label = "outputBorder",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (running) RunningBorder else CmpBorderWidth.listItem,
        animationSpec = if (reduce) snap() else tween(COLOR_MS, easing = CmpMotion.standardEasing),
        label = "outputBorderWidth",
    )
    CmpCard(modifier = modifier, border = BorderStroke(borderWidth, borderColor)) {
        CmpColumn(
            modifier = Modifier.padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            if (stacked) {
                OutputTitle(output, row, Modifier.fillMaxWidth())
                OutputButton(row, idleCaption, onPulse, Modifier.fillMaxWidth())
            } else {
                CmpRow(
                    horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutputTitle(output, row, Modifier.weight(1f))
                    OutputButton(row, idleCaption, onPulse, Modifier.width(buttonWidth))
                }
            }
            output.timerChannelsText?.let { text ->
                TimerChannels(text, count = output.timerChannels.orEmpty().size)
            }
            if (output.isWireless) {
                CmpTag(text = stringResource(Strings.string.diagnostics_outputs_label_wireless), uppercase = false)
            } else {
                CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
                    output.wires.forEach { WireRow(it) }
                }
            }
            CommandErrorNotice(
                status = row.status,
                command = if (row.run == OutputRun.Unlimited) {
                    stringResource(Strings.string.diagnostics_outputs_item_off, output.name)
                } else {
                    stringResource(Strings.string.diagnostics_outputs_item_pulse, output.name)
                },
                onOpenFirmware = onOpenFirmware,
            )
        }
    }
}

@Composable
private fun OutputTitle(output: OutputItem, row: OutputRowState, modifier: Modifier) {
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(NameGap)) {
        CmpText(output.name, style = if (output.technical) CmpTextStyle.Mono0 else CmpTextStyle.Headline1)
        OutputFunctions(output)
        var shownRun by remember { mutableStateOf(row.run) }
        SideEffect { if (row.run != null) shownRun = row.run }
        CmpAnimatedVisibility(visible = row.run != null) {
            shownRun?.let { RunningMark(it) }
        }
    }
}

@Composable
private fun OutputFunctions(output: OutputItem) {
    val colors = CmpTheme.colors
    val functions = output.functions
    when {
        !functions.isNullOrEmpty() -> CmpText(
            text = functions.joinToString(),
            style = CmpTextStyle.Paragraph2,
            color = colors.brandPrimaryDefault,
            maxLines = FUNCTIONS_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
        )

        output.notAssigned -> CmpText(
            text = stringResource(Strings.string.diagnostics_outputs_value_not_assigned),
            style = CmpTextStyle.Paragraph2,
            color = colors.foregroundOnDarkSecondaryDefault,
            maxLines = FUNCTIONS_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TimerChannels(text: String, count: Int) {
    val colors = CmpTheme.colors
    CmpRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.backgroundSurfaceHighlight, RoundedCornerShape(CmpRadius.tags))
            .padding(horizontal = CmpSpacing.space12, vertical = TimerPaddingV),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(
            icon = CmpIcons.Schedule,
            contentDescription = null,
            modifier = Modifier.size(CmpSize.iconS),
            tint = colors.brandPrimaryDefault,
        )
        CmpText(
            text = pluralStringResource(Strings.plurals.diagnostics_outputs_label_timer_channels, count, text),
            style = CmpTextStyle.Paragraph2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RunningMark(run: OutputRun) {
    val color = CmpTheme.colors.brandPrimaryDefault
    CmpRow(horizontalArrangement = Arrangement.spacedBy(MarkGap), verticalAlignment = Alignment.CenterVertically) {
        CmpBox(modifier = Modifier.size(MarkDot).background(color, CircleShape))
        CmpText(
            text = stringResource(
                if (run == OutputRun.Unlimited) {
                    Strings.string.diagnostics_outputs_status_on
                } else {
                    Strings.string.diagnostics_outputs_status_running
                },
            ),
            style = CmpTextStyle.Additional0,
            color = color,
        )
    }
}

@Composable
private fun OutputButton(row: OutputRowState, idleCaption: String, onPulse: () -> Unit, modifier: Modifier) {
    val reduce = cmpReduceMotion()
    AnimatedContent(
        targetState = row,
        modifier = modifier,
        transitionSpec = {
            if (reduce) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn(tween(COLOR_MS, easing = CmpMotion.standardEasing)) togetherWith
                    fadeOut(tween(COLOR_MS, easing = CmpMotion.standardEasing))
            }
        },
        contentKey = { it.run?.let { run -> run::class } },
        label = "outputButton",
    ) { shown ->
        OutputButtonContent(shown, idleCaption, onPulse, Modifier.fillMaxWidth())
    }
}

@Composable
private fun OutputButtonContent(row: OutputRowState, idleCaption: String, onPulse: () -> Unit, modifier: Modifier) {
    when (val run = row.run) {
        is OutputRun.Timed -> CmpCommandButton(
            label = stringResource(Strings.string.diagnostics_outputs_btn_running),
            icon = rememberVectorPainter(CmpIcons.Bolt.imageVector()),
            onClick = null,
            modifier = modifier,
            caption = stringResource(
                Strings.string.diagnostics_outputs_status_left,
                decimalSeconds(run.remainingTenths),
            ),
            holdProgress = run.progress,
        )

        OutputRun.Unlimited -> DiagnosticsCommandButton(
            label = stringResource(Strings.string.diagnostics_outputs_btn_off),
            icon = rememberVectorPainter(CmpIcons.PowerSettingsNew.imageVector()),
            status = row.status,
            onClick = onPulse,
            modifier = modifier,
            tone = CmpCommandTone.Danger,
        )

        null -> DiagnosticsCommandButton(
            label = stringResource(Strings.string.diagnostics_outputs_btn_pulse),
            icon = rememberVectorPainter(CmpIcons.Bolt.imageVector()),
            status = row.status,
            onClick = onPulse,
            modifier = modifier,
            caption = idleCaption,
        )
    }
}

@Composable
private fun WireRow(wire: OutputWireItem) {
    CmpFlowRow(
        horizontalArrangement = Arrangement.spacedBy(WireGap),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        WireSwatch(wire.colors)
        CmpText(wire.name, style = CmpTextStyle.Headline3)
        wire.pin?.let { pin ->
            CmpText(
                text = stringResource(Strings.string.diagnostics_outputs_label_pin, pin),
                style = CmpTextStyle.Mono2,
                modifier = Modifier
                    .background(CmpTheme.colors.backgroundSurfaceHighlight, RoundedCornerShape(CmpRadius.tags))
                    .padding(horizontal = CmpSpacing.space8, vertical = PinPaddingV),
            )
        }
    }
}

private val RunningBorder = 2.dp
private val NarrowCardWidth = 380.dp
private const val COLOR_MS = 250
private const val FUNCTIONS_MAX_LINES = 2
private val NameGap = 2.dp
private val MarkGap = 6.dp
private val MarkDot = 10.dp
private val WireGap = 10.dp
private val PinPaddingV = 2.dp
private val TimerPaddingV = 6.dp
