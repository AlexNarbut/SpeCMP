package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_error_failed
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_hint_retry
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_btn_start
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_btn_stop
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_hint_wait_status
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_msg_cleared
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_msg_sent
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_title
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.effect.CmpAnimatedVisibility
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsNotice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsNoticeTone
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsResultPanel
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsScaffold
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.diagnosticsDeviceSubtitle
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.subcomponents.HeaterErrorCard
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.subcomponents.HeaterHeroCard
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.subcomponents.HeaterSwap
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.subcomponents.HeaterTiles

@Composable
fun HeaterEntry(onBack: () -> Unit) {
    val viewModel = koinViewModel<HeaterViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    HeaterScreen(
        state = state,
        onBack = onBack,
        onToggle = viewModel::onToggle,
        onClearErrors = viewModel::onClearErrors,
    )
}

@Composable
internal fun HeaterScreen(
    state: HeaterState,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onClearErrors: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DiagnosticsScaffold(
        title = stringResource(Strings.string.diagnostics_heater_title),
        onBack = onBack,
        modifier = modifier,
        subtitle = diagnosticsDeviceSubtitle(state.device),
        bottomBar = { HeaterBottomBar(state = state, onToggle = onToggle) },
    ) { padding ->
        HeaterContent(state = state, padding = padding, onClearErrors = onClearErrors)
    }
}

@Composable
private fun HeaterContent(state: HeaterState, padding: PaddingValues, onClearErrors: () -> Unit) {
    CmpAdaptiveBox(modifier = Modifier.fillMaxSize().padding(padding)) { window ->
        val wide = window.atLeast(CmpWidthClass.Expanded)
        val compact = window.isCompact
        val sidePadding = when {
            compact -> CmpSpacing.space16
            wide -> CmpSpacing.space32
            else -> CmpSpacing.space24
        }
        CmpColumn(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CmpColumn(
                modifier = Modifier
                    .widthIn(max = if (wide) WideMaxWidth else Dp.Unspecified)
                    .fillMaxWidth()
                    .padding(horizontal = sidePadding)
                    .padding(
                        top = if (compact) CmpSpacing.space16 else CmpSpacing.space24,
                        bottom = CmpSpacing.space32,
                    ),
            ) {
                HeaterErrorCard(
                    errors = state.heater?.errors ?: persistentListOf(),
                    clearing = state.pending == HeaterCommand.CLEAR_ERRORS,
                    enabled = state.pending == null,
                    onClear = onClearErrors,
                    modifier = Modifier.fillMaxWidth(),
                )
                HeaterBody(state = state, wide = wide, ringMaxWidth = if (compact) RingMaxCompact else RingMax)
            }
        }
    }
}

@Composable
private fun HeaterBody(state: HeaterState, wide: Boolean, ringMaxWidth: Dp) {
    val heater = state.heater
    if (wide) {
        CmpRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
            verticalAlignment = Alignment.Top,
        ) {
            HeaterHeroCard(heater = heater, ringMaxWidth = ringMaxWidth, modifier = Modifier.weight(1f))
            HeaterTiles(heater = heater, modifier = Modifier.weight(1f))
        }
    } else {
        CmpColumn(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
            HeaterHeroCard(heater = heater, ringMaxWidth = ringMaxWidth, modifier = Modifier.fillMaxWidth())
            HeaterTiles(heater = heater, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun HeaterBottomBar(state: HeaterState, onToggle: () -> Unit) {
    val heater = state.heater
    val notices = heaterNotices(state.notice)
    CmpAnimatedVisibility(visible = heater != null || notices.isNotEmpty(), from = Alignment.Bottom) {
        DiagnosticsResultPanel(notices = notices) {
            if (heater != null) {
                HeaterSwap(key = heater.isOn, modifier = Modifier.weight(1f)) { stop ->
                    CmpButton(
                        text = stringResource(if (stop) StopLabel else StartLabel),
                        onClick = onToggle,
                        enabled = !state.toggleBlocked,
                        type = if (stop) CmpButtonType.Danger else CmpButtonType.Accent,
                        loading = state.pending == HeaterCommand.START || state.pending == HeaterCommand.STOP,
                        icon = if (stop) CmpIcons.Stop else CmpIcons.LocalFireDepartment,
                        fullWidth = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun heaterNotices(notice: HeaterNotice?): ImmutableList<DiagnosticsNotice> = when (notice) {
    null -> persistentListOf()

    is HeaterNotice.Waiting -> persistentListOf(
        DiagnosticsNotice(
            tone = DiagnosticsNoticeTone.WAITING,
            title = stringResource(Strings.string.diagnostics_heater_msg_sent),
            subtitle = stringResource(Strings.string.diagnostics_heater_hint_wait_status),
        ),
    )

    HeaterNotice.Failed -> persistentListOf(
        DiagnosticsNotice(
            tone = DiagnosticsNoticeTone.ERROR,
            title = stringResource(Strings.string.diagnostics_common_error_failed),
            subtitle = stringResource(Strings.string.diagnostics_common_hint_retry),
        ),
    )

    HeaterNotice.Cleared -> persistentListOf(
        DiagnosticsNotice(
            tone = DiagnosticsNoticeTone.SUCCESS,
            title = stringResource(Strings.string.diagnostics_heater_msg_cleared),
        ),
    )
}

private val WideMaxWidth = 1200.dp
private val RingMaxCompact = 300.dp
private val RingMax = 340.dp
private val StartLabel = Strings.string.diagnostics_heater_btn_start
private val StopLabel = Strings.string.diagnostics_heater_btn_stop
