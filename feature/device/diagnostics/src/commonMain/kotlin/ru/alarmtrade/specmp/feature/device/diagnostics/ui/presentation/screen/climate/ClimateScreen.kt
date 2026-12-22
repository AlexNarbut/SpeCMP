package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_title
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.input.signedNumberKeyboard
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsInputSheet
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsScaffold
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.diagnosticsDeviceSubtitle
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.subcomponents.ClimateFunctionCard
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.subcomponents.ClimateGroup
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.subcomponents.ClimateStatusStrip
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.subcomponents.temperatureInputTexts

@Composable
fun ClimateEntry(onBack: () -> Unit, onOpenFirmwareUpdate: () -> Unit) {
    val viewModel = koinViewModel<ClimateViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack, onOpenFirmwareUpdate) { viewModel.actions(onBack, onOpenFirmwareUpdate) }
    ClimateScreen(state = state, actions = actions)
    ClimateTemperatureSheet(state, actions)
}

/**
 * «Управление климатом» без своей шапки и полосы статуса — вкладка другого экрана, заголовок — на вкладке.
 * VM — в скоупе записи навигации этого экрана: переключение вкладок её не сбрасывает, опрос идёт, пока вкладка на
 * экране. Компактной шапки нет: шапки у панели нет ни в каком окне.
 */
@Composable
fun ClimatePanel(onOpenFirmwareUpdate: () -> Unit, modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<ClimateViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onOpenFirmwareUpdate) { viewModel.actions(onBack = {}, onOpenFirmwareUpdate) }
    ClimateContent(state = state, actions = actions, modifier = modifier, statusStrip = false)
    ClimateTemperatureSheet(state, actions)
}

private fun ClimateViewModel.actions(onBack: () -> Unit, onOpenFirmwareUpdate: () -> Unit) = ClimateActions(
    onBack = onBack,
    onCommand = ::onCommand,
    onOpenFirmware = onOpenFirmwareUpdate,
    onTemperatureOpen = ::onTemperatureOpen,
    onTemperatureChange = ::onTemperatureChange,
    onTemperatureSubmit = ::onTemperatureSubmit,
    onTemperatureDismiss = ::onTemperatureDismiss,
)

@Composable
private fun ClimateTemperatureSheet(state: ClimateState, actions: ClimateActions) {
    val input = state.temperatureInput ?: return
    DiagnosticsInputSheet(
        value = input.text,
        isError = input.error,
        texts = temperatureInputTexts(state.temperatureRange),
        keyboardType = signedNumberKeyboard(),
        onChange = actions.onTemperatureChange,
        onConfirm = actions.onTemperatureSubmit,
        onDismiss = actions.onTemperatureDismiss,
    )
}

@Composable
internal fun ClimateScreen(state: ClimateState, actions: ClimateActions, modifier: Modifier = Modifier) {
    DiagnosticsScaffold(
        title = stringResource(Strings.string.diagnostics_climate_title),
        onBack = actions.onBack,
        modifier = modifier,
        subtitle = diagnosticsDeviceSubtitle(state.device),
    ) { padding ->
        ClimateContent(state = state, actions = actions, modifier = Modifier.padding(padding))
    }
}

@Composable
internal fun ClimateContent(
    state: ClimateState,
    actions: ClimateActions,
    modifier: Modifier = Modifier,
    statusStrip: Boolean = true,
) {
    CmpAdaptiveBox(modifier = modifier.fillMaxSize()) { window ->
        val layout = ClimateLayout.of(window)
        CmpColumn(modifier = Modifier.fillMaxSize()) {
            if (statusStrip) {
                ClimateStatusStrip(
                    loading = state.loading,
                    stale = state.stale,
                    receivedSecondsAgo = state.receivedSecondsAgo,
                    padding = PaddingValues(horizontal = layout.paddingH),
                )
            }
            CmpColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CmpColumn(
                    modifier = Modifier
                        .widthIn(max = ContentMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = layout.paddingH)
                        .padding(top = layout.paddingTop, bottom = CmpSpacing.space32),
                    verticalArrangement = Arrangement.spacedBy(CmpSpacing.space24),
                ) {
                    ClimateGroup.entries.forEach { group ->
                        GroupSection(group = group, columns = layout.columns, state = state, actions = actions)
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupSection(group: ClimateGroup, columns: Int, state: ClimateState, actions: ClimateActions) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        CmpText(
            text = stringResource(group.title),
            style = CmpTextStyle.Headline3,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
        )
        group.functions.chunked(columns).forEach { row ->
            CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
                row.forEach { function ->
                    ClimateFunctionCard(
                        function = function,
                        state = state,
                        onCommand = actions.onCommand,
                        onSetTemperature = actions.onTemperatureOpen,
                        onOpenFirmware = actions.onOpenFirmware,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - row.size) { CmpColumn(modifier = Modifier.weight(1f)) {} }
            }
        }
    }
}

/** Раскладка по ширине окна: колонки карточек и поля, как в макете (412 / 800 / 1280). */
private enum class ClimateLayout(val columns: Int, val paddingH: Dp, val paddingTop: Dp) {
    Compact(columns = 1, CmpSpacing.space16, CmpSpacing.space16),
    Medium(columns = 2, CmpSpacing.space24, CmpSpacing.space24),
    Expanded(columns = EXPANDED_COLUMNS, CmpSpacing.space32, CmpSpacing.space24),
    ;

    companion object {
        fun of(window: CmpWindowSize): ClimateLayout = when (window.widthClass) {
            CmpWidthClass.Compact -> Compact
            CmpWidthClass.Medium -> Medium
            CmpWidthClass.Expanded, CmpWidthClass.Large -> Expanded
        }
    }
}

private val ContentMaxWidth = 1200.dp

private const val EXPANDED_COLUMNS = 3
