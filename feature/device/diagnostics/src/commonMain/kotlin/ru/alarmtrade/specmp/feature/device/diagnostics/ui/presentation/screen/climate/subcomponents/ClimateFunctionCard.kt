package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.subcomponents

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_a11y_loading
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_current_temperature
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_status_no_status
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_status_waiting
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_value_level
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_value_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_value_off_temperature
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_value_on
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_value_on_temperature
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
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
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.progress.CmpSkeleton
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateControl
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunctionStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.TEMPERATURE_CONTROL
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.CommandErrorNotice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandButton
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.ClimateState

/** Карточка функции: значок, название, живой статус, кнопки команд и плашка ошибки строки. */
@Composable
internal fun ClimateFunctionCard(
    function: ClimateFunction,
    state: ClimateState,
    onCommand: (ClimateControl) -> Unit,
    onSetTemperature: () -> Unit,
    onOpenFirmware: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    val status = state.status(function)
    val active = status.isActive()
    val highlighted = function in state.highlighted
    val reduceMotion = cmpReduceMotion()
    val background by animateColorAsState(
        targetValue = if (highlighted) colors.successHighlight else colors.backgroundSurfaceCard,
        animationSpec = if (reduceMotion) snap() else tween(CmpMotion.STANDARD_MS),
        label = "climate-card",
    )
    val statusAlpha by animateFloatAsState(
        targetValue = if (state.stale && function.hasStatus) STALE_ALPHA else 1f,
        animationSpec = if (reduceMotion) snap() else tween(CmpMotion.STANDARD_MS),
        label = "climate-stale",
    )
    val controls = function.actions.map { ClimateControl(function, it) } +
        listOfNotNull(TEMPERATURE_CONTROL.takeIf { function == ClimateFunction.CLIMATE })
    val failed = controls.firstOrNull { state.command(it).isError() }
    CmpCard(modifier = modifier, containerColor = background) {
        CmpColumn(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (reduceMotion) Modifier else Modifier.animateContentSize(resizeSpec()))
                .padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            CmpRow(
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FunctionIcon(function, active, reduceMotion)
                CmpColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
                ) {
                    CmpText(
                        text = stringResource(function.label()),
                        style = CmpTextStyle.Headline2,
                        color = colors.foregroundOnDarkPrimaryDefault,
                    )
                    StatusLine(
                        function = function,
                        status = status,
                        loading = state.loading,
                        awaiting = function in state.awaiting,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.alpha(statusAlpha),
                    )
                }
            }
            CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
                function.actions.forEach { action ->
                    val control = ClimateControl(function, action)
                    DiagnosticsCommandButton(
                        label = stringResource(action.label()),
                        icon = action.painter(),
                        status = state.command(control),
                        onClick = { onCommand(control) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (function == ClimateFunction.CLIMATE) {
                val temperature = (status as? ClimateFunctionStatus.Climate)?.temperature
                DiagnosticsCommandButton(
                    label = stringResource(ClimateAction.SET_TEMPERATURE.label()),
                    icon = ClimateAction.SET_TEMPERATURE.painter(),
                    status = state.command(TEMPERATURE_CONTROL),
                    onClick = onSetTemperature,
                    modifier = Modifier.fillMaxWidth(),
                    caption = temperature?.let {
                        stringResource(Strings.string.diagnostics_climate_label_current_temperature, it)
                    },
                )
            }
            CommandErrorNotice(
                status = failed?.let(state::command) ?: DiagnosticsCommandStatus.IDLE,
                command = failed?.fullName().orEmpty(),
                onOpenFirmware = onOpenFirmware,
            )
        }
    }
}

@Composable
private fun FunctionIcon(function: ClimateFunction, active: Boolean, reduceMotion: Boolean) {
    val colors = CmpTheme.colors
    val spec = if (reduceMotion) snap<Color>() else tween(CmpMotion.STANDARD_MS)
    val background by animateColorAsState(
        targetValue = if (active) colors.brandPrimaryHighlight else colors.backgroundSurfaceHighlight,
        animationSpec = spec,
        label = "climate-icon-bg",
    )
    val tint by animateColorAsState(
        targetValue = if (active) colors.brandPrimaryDefault else colors.foregroundOnDarkSecondaryDefault,
        animationSpec = spec,
        label = "climate-icon-tint",
    )
    CmpBox(
        modifier = Modifier
            .size(IconBoxSize)
            .background(background, RoundedCornerShape(CmpRadius.cardSmall)),
        contentAlignment = Alignment.Center,
    ) {
        CmpIcon(
            painter = painterResource(function.icon()),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(if (function.pandoraIcon) PandoraIconSize else MaterialIconSize),
        )
    }
}

@Composable
private fun StatusLine(
    function: ClimateFunction,
    status: ClimateFunctionStatus?,
    loading: Boolean,
    awaiting: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val view = StatusView(hasStatus = function.hasStatus, loading = loading || status == null, awaiting, status)
    AnimatedContent(
        targetState = view,
        modifier = modifier,
        transitionSpec = {
            if (reduceMotion) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn(tween(CmpMotion.STANDARD_MS)) togetherWith fadeOut(tween(CmpMotion.STANDARD_MS)) using
                    SizeTransform(clip = false) { _, _ -> resizeSpec() }
            }
        },
        contentAlignment = Alignment.CenterStart,
        label = "climate-status",
    ) { target -> StatusContent(target) }
}

private data class StatusView(
    val hasStatus: Boolean,
    val loading: Boolean,
    val awaiting: Boolean,
    val status: ClimateFunctionStatus?,
)

@Composable
private fun StatusContent(view: StatusView) {
    val colors = CmpTheme.colors
    val status = view.status
    CmpRow(
        modifier = Modifier.heightIn(min = CmpSize.iconM),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            !view.hasStatus -> {
                CmpIcon(
                    icon = CmpIcons.Visibility,
                    contentDescription = null,
                    tint = colors.foregroundOnDarkSecondaryDefault,
                    modifier = Modifier.size(SmallIconSize),
                )
                CmpText(
                    text = stringResource(Strings.string.diagnostics_climate_status_no_status),
                    style = CmpTextStyle.Paragraph2,
                    color = colors.foregroundOnDarkSecondaryDefault,
                )
            }

            view.loading || status == null -> {
                val description = stringResource(Strings.string.diagnostics_climate_a11y_loading)
                CmpSkeleton(
                    modifier = Modifier
                        .width(SkeletonWidth)
                        .height(SkeletonHeight)
                        .semantics { contentDescription = description },
                )
            }

            view.awaiting -> {
                CmpCircularProgressIndicator(
                    modifier = Modifier.size(SmallSpinnerSize),
                    strokeWidth = SmallSpinnerStroke,
                    color = colors.brandPrimaryDefault,
                    trackColor = colors.brandPrimaryDefault.copy(alpha = TRACK_ALPHA),
                )
                CmpText(
                    text = stringResource(Strings.string.diagnostics_climate_status_waiting),
                    style = CmpTextStyle.Paragraph2,
                    color = colors.foregroundOnDarkPrimaryDefault,
                )
            }

            status is ClimateFunctionStatus.Level && status.level > 0 -> {
                LevelBars(status.level)
                CmpText(
                    text = stringResource(Strings.string.diagnostics_climate_value_level, status.level),
                    style = CmpTextStyle.Headline3,
                    color = colors.foregroundOnDarkPrimaryDefault,
                )
            }

            else -> SwitchStatus(status)
        }
    }
}

@Composable
private fun SwitchStatus(status: ClimateFunctionStatus) {
    val colors = CmpTheme.colors
    val active = status.isActive()
    CmpBox(
        modifier = Modifier
            .size(DotSize)
            .background(if (active) colors.successDefault else colors.borderTertiary, CircleShape),
    )
    val text = when (status) {
        is ClimateFunctionStatus.Climate -> stringResource(
            if (status.on) {
                Strings.string.diagnostics_climate_value_on_temperature
            } else {
                Strings.string.diagnostics_climate_value_off_temperature
            },
            status.temperature,
        )

        else -> stringResource(
            if (active) Strings.string.diagnostics_climate_value_on else Strings.string.diagnostics_climate_value_off,
        )
    }
    CmpText(
        text = text,
        style = CmpTextStyle.Headline3,
        color = if (active) colors.foregroundOnDarkPrimaryDefault else colors.foregroundOnDarkSecondaryDefault,
    )
}

@Composable
private fun LevelBars(level: Int) {
    val colors = CmpTheme.colors
    CmpRow(horizontalArrangement = Arrangement.spacedBy(BarGap), verticalAlignment = Alignment.Bottom) {
        for (bar in 1..MAX_LEVEL) {
            CmpBox(
                modifier = Modifier
                    .width(BarWidth)
                    .height(BarBaseHeight + BarStep * bar)
                    .background(
                        if (bar <= level) colors.brandPrimaryDefault else colors.borderTertiary,
                        RoundedCornerShape(BarRadius),
                    ),
            )
        }
    }
}

private fun ClimateFunctionStatus?.isActive(): Boolean = when (this) {
    is ClimateFunctionStatus.Level -> level > 0
    is ClimateFunctionStatus.Switch -> on
    is ClimateFunctionStatus.Climate -> on
    null -> false
}

private fun <T> resizeSpec() = tween<T>(RESIZE_MS, easing = CmpMotion.standardEasing)

private fun DiagnosticsCommandStatus.isError() =
    this == DiagnosticsCommandStatus.UNSUPPORTED || this == DiagnosticsCommandStatus.FAILED

private const val RESIZE_MS = 320
private const val STALE_ALPHA = 0.5f
private const val TRACK_ALPHA = 0.25f
private const val MAX_LEVEL = 3
private val IconBoxSize = CmpSize.buttonM
private val PandoraIconSize = 42.dp
private val MaterialIconSize = 30.dp
private val SmallIconSize = 20.dp
private val SkeletonWidth = 120.dp
private val SkeletonHeight = CmpSize.iconS
private val SmallSpinnerSize = CmpSize.iconS
private val SmallSpinnerStroke = 2.5.dp
private val DotSize = 10.dp
private val BarWidth = 6.dp
private val BarBaseHeight = 6.dp
private val BarStep = CmpSpacing.space4
private val BarGap = 3.dp
private val BarRadius = 2.dp
