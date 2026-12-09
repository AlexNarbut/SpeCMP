package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_error_failed
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_hint_retry
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_btn_add
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_btn_delete
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_btn_start
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_error_engine_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_error_unsupported
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_format_btn_add
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_format_btn_delete
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_hint_engine_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_hint_min_points
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_hint_program_mode
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_hint_unsupported
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_loading_check
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_msg_added
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_msg_deleted
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_msg_program_mode
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_title
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.effect.CmpAnimatedVisibility
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.core.ui.view.layout.cmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationAction
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsNotice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsNoticeTone
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsResultPanel
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsScaffold
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.diagnosticsDeviceSubtitle
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel.subcomponents.FuelInstructions
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel.subcomponents.FuelLevelPicker

@Composable
fun FuelEntry(onBack: () -> Unit) {
    val viewModel = koinViewModel<FuelViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack) {
        FuelActions(
            onBack = onBack,
            onStart = viewModel::onStartCalibration,
            onSelect = viewModel::onLevelSelect,
            onAdd = viewModel::onAdd,
            onDelete = viewModel::onDelete,
        )
    }
    FuelContent(state = state, actions = actions)
}

@Composable
internal fun FuelContent(state: FuelState, actions: FuelActions) {
    DiagnosticsScaffold(
        title = stringResource(Strings.string.diagnostics_fuel_title),
        onBack = actions.onBack,
        subtitle = diagnosticsDeviceSubtitle(state.device),
        bottomBar = { FuelPanel(state, actions) },
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(padding)) {
            val widthClass = cmpWindowSize.widthClass
            val compact = widthClass == CmpWidthClass.Compact
            val twoColumns = widthClass == CmpWidthClass.Large
            val horizontal = when {
                compact -> CmpSpacing.space16
                twoColumns -> CmpSpacing.space32
                else -> CmpSpacing.space24
            }
            val illustration by animateDpAsState(
                targetValue = when {
                    !compact -> IllustrationWide
                    state.active -> IllustrationActive
                    else -> IllustrationIdle
                },
                animationSpec = if (cmpReduceMotion()) snap() else tween(REVEAL_MS, easing = CmpMotion.standardEasing),
                label = "fuelIllustration",
            )
            CmpColumn(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val body = Modifier
                    .widthIn(max = ContentMaxWidth)
                    .fillMaxWidth()
                    .padding(
                        start = horizontal,
                        end = horizontal,
                        top = if (compact) CmpSpacing.space16 else CmpSpacing.space24,
                        bottom = CmpSpacing.space32,
                    )
                if (twoColumns) {
                    CmpRow(modifier = body, horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
                        FuelInstructions(illustration, Modifier.weight(1f))
                        CalibrationColumn(state, actions, Modifier.weight(1f))
                    }
                } else {
                    CmpColumn(modifier = body, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
                        FuelInstructions(illustration)
                        CalibrationColumn(state, actions)
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibrationColumn(state: FuelState, actions: FuelActions, modifier: Modifier = Modifier) {
    val percents = remember(state.levels) { state.levels.map { it.percent }.toImmutableList() }
    val selected = state.levels.indexOf(state.selected).takeIf { it >= 0 }
    CmpAnimatedVisibility(visible = state.active, modifier = modifier) {
        CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
            FuelLevelPicker(
                percents = percents,
                selected = selected,
                enabled = state.sending == null,
                onSelect = actions.onSelect,
            )
            MinPointsHint()
        }
    }
}

@Composable
private fun MinPointsHint() {
    val colors = CmpTheme.colors
    CmpRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.backgroundSurfaceUltraHighlight, RoundedCornerShape(CmpRadius.cardMedium))
            .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space12),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(
            icon = CmpIcons.Info,
            contentDescription = null,
            tint = colors.brandPrimaryDefault,
            modifier = Modifier.size(HintIcon),
        )
        CmpText(
            text = stringResource(Strings.string.diagnostics_fuel_hint_min_points),
            style = CmpTextStyle.Paragraph2,
            color = colors.foregroundOnDarkPrimaryDefault,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FuelPanel(state: FuelState, actions: FuelActions) {
    val reduce = cmpReduceMotion()
    DiagnosticsResultPanel(notices = noticesOf(state.notice)) {
        AnimatedContent(
            targetState = state.active,
            modifier = Modifier.weight(1f),
            transitionSpec = { fuelPanelTransition(reduce) },
            label = "fuelPanel",
        ) { active ->
            CmpRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            ) {
                if (!active) {
                    CmpButton(
                        text = stringResource(Strings.string.diagnostics_fuel_btn_start),
                        onClick = actions.onStart,
                        type = CmpButtonType.Accent,
                        icon = CmpIcons.PlayArrow,
                        loading = state.checking,
                        loadingText = stringResource(Strings.string.diagnostics_fuel_loading_check),
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    CalibrationButton(FuelCalibrationAction.DELETE, state, actions.onDelete, Modifier.weight(1f))
                    CalibrationButton(FuelCalibrationAction.ADD, state, actions.onAdd, Modifier.weight(1f))
                }
            }
        }
    }
}

private fun fuelPanelTransition(reduce: Boolean): ContentTransform = if (reduce) {
    EnterTransition.None togetherWith ExitTransition.None
} else {
    fadeIn(tween(REVEAL_MS - SWAP_OUT_MS, delayMillis = SWAP_OUT_MS, easing = CmpMotion.standardEasing)) togetherWith
        fadeOut(tween(SWAP_OUT_MS, easing = CmpMotion.standardEasing))
}

@Composable
private fun CalibrationButton(
    action: FuelCalibrationAction,
    state: FuelState,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val percent = state.selected?.percent
    val add = action == FuelCalibrationAction.ADD
    val text = when {
        percent == null && add -> stringResource(Strings.string.diagnostics_fuel_btn_add)
        percent == null -> stringResource(Strings.string.diagnostics_fuel_btn_delete)
        add -> stringResource(Strings.string.diagnostics_fuel_format_btn_add, percent)
        else -> stringResource(Strings.string.diagnostics_fuel_format_btn_delete, percent)
    }
    CmpButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        type = if (add) CmpButtonType.Accent else CmpButtonType.Secondary,
        icon = if (add) CmpIcons.Add else CmpIcons.Remove,
        enabled = percent != null && (state.sending == null || state.sending == action),
        loading = state.sending == action,
        loadingText = text,
    )
}

@Composable
private fun noticesOf(notice: FuelNotice?): ImmutableList<DiagnosticsNotice> {
    val item = when (notice) {
        null -> return persistentListOf()

        FuelNotice.EngineNotStarted -> DiagnosticsNotice(
            key = "fuel.engineOff",
            tone = DiagnosticsNoticeTone.ERROR,
            title = stringResource(Strings.string.diagnostics_fuel_error_engine_off),
            subtitle = stringResource(Strings.string.diagnostics_fuel_hint_engine_off),
        )

        FuelNotice.ProgramModeExited -> DiagnosticsNotice(
            key = "fuel.programMode",
            tone = DiagnosticsNoticeTone.WARNING,
            title = stringResource(Strings.string.diagnostics_fuel_msg_program_mode),
            subtitle = stringResource(Strings.string.diagnostics_fuel_hint_program_mode),
        )

        is FuelNotice.Saved -> DiagnosticsNotice(
            key = "fuel.saved.${notice.action}.${notice.percent}",
            tone = DiagnosticsNoticeTone.SUCCESS,
            title = when (notice.action) {
                FuelCalibrationAction.ADD -> stringResource(Strings.string.diagnostics_fuel_msg_added, notice.percent)

                FuelCalibrationAction.DELETE ->
                    stringResource(Strings.string.diagnostics_fuel_msg_deleted, notice.percent)
            },
        )

        FuelNotice.Unsupported -> DiagnosticsNotice(
            key = "fuel.unsupported",
            tone = DiagnosticsNoticeTone.ERROR,
            title = stringResource(Strings.string.diagnostics_fuel_error_unsupported),
            subtitle = stringResource(Strings.string.diagnostics_fuel_hint_unsupported),
        )

        FuelNotice.Failed -> DiagnosticsNotice(
            key = "fuel.failed",
            tone = DiagnosticsNoticeTone.ERROR,
            title = stringResource(Strings.string.diagnostics_common_error_failed),
            subtitle = stringResource(Strings.string.diagnostics_common_hint_retry),
        )
    }
    return persistentListOf(item)
}

private const val REVEAL_MS = 320
private const val SWAP_OUT_MS = 100
private val ContentMaxWidth = 1200.dp
private val IllustrationIdle: Dp = 240.dp
private val IllustrationActive: Dp = 160.dp
private val IllustrationWide: Dp = 320.dp
private val HintIcon = 22.dp
