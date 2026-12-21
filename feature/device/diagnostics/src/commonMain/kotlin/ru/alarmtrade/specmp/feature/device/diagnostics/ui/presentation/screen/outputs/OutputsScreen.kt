package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_error_load
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_msg_description
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_msg_empty
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_msg_empty_unknown
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_status_unlimited
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_title
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_title_empty
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateBox
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateTone
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsHeader
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsIntro
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsScaffold
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.diagnosticsDeviceSubtitle
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.subcomponents.OutputCard
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.subcomponents.PulseCard
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.subcomponents.PulseTimeSheet
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.subcomponents.isNarrowOutputCard

@Composable
fun OutputsEntry(onBack: () -> Unit, onOpenFirmwareUpdate: () -> Unit) {
    val viewModel = koinViewModel<OutputsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack, onOpenFirmwareUpdate) { viewModel.actions(onBack, onOpenFirmwareUpdate) }
    OutputsScreen(state, actions)
}

/**
 * «Диагностика выходов» без своей шапки — вкладка другого экрана. VM — в скоупе записи навигации этого экрана:
 * переключение вкладок её не сбрасывает, а настройки читаются, только пока вкладка видна. [compactHeader] — низкое
 * окно, без заголовка и описания.
 */
@Composable
fun OutputsPanel(onOpenFirmwareUpdate: () -> Unit, modifier: Modifier = Modifier, compactHeader: Boolean = false) {
    val viewModel = koinViewModel<OutputsViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    OutputsBody(
        state = state,
        header = if (compactHeader) DiagnosticsHeader.Compact else DiagnosticsHeader.Panel,
        actions = remember(viewModel, onOpenFirmwareUpdate) { viewModel.actions({}, onOpenFirmwareUpdate) },
        modifier = modifier,
    )
}

private fun OutputsViewModel.actions(onBack: () -> Unit, onOpenFirmware: () -> Unit) = OutputsActions(
    onBack = onBack,
    onOpenFirmware = onOpenFirmware,
    onRetry = ::onRetry,
    onPulseStep = ::onPulseStep,
    onPulsePreset = ::onPulsePreset,
    onUnlimitedChange = ::onUnlimitedChange,
    onTimeEdit = ::onTimeEdit,
    onTimeTextChange = ::onTimeTextChange,
    onTimeConfirm = ::onTimeConfirm,
    onTimeDismiss = ::onTimeDismiss,
    onOutput = ::onOutput,
)

@Immutable
internal class OutputsActions(
    val onBack: () -> Unit,
    val onOpenFirmware: () -> Unit,
    val onRetry: () -> Unit,
    val onPulseStep: (Int) -> Unit,
    val onPulsePreset: (Int) -> Unit,
    val onUnlimitedChange: (Boolean) -> Unit,
    val onTimeEdit: (String) -> Unit,
    val onTimeTextChange: (String) -> Unit,
    val onTimeConfirm: () -> Unit,
    val onTimeDismiss: () -> Unit,
    val onOutput: (Int) -> Unit,
)

@Composable
internal fun OutputsScreen(state: OutputsState, actions: OutputsActions, modifier: Modifier = Modifier) {
    DiagnosticsScaffold(
        title = stringResource(Strings.string.diagnostics_outputs_title),
        onBack = actions.onBack,
        modifier = modifier,
        subtitle = diagnosticsDeviceSubtitle(state.device),
    ) { padding ->
        OutputsBody(state, DiagnosticsHeader.Screen, actions, Modifier.padding(padding))
    }
}

@Composable
internal fun OutputsBody(
    state: OutputsState,
    header: DiagnosticsHeader,
    actions: OutputsActions,
    modifier: Modifier = Modifier,
) {
    CmpAdaptiveBox(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { size ->
        val reduce = cmpReduceMotion()
        AnimatedContent(
            targetState = state.content,
            transitionSpec = {
                if (reduce) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    fadeIn(tween(FADE_MS, easing = CmpMotion.standardEasing)) togetherWith
                        fadeOut(tween(FADE_MS, easing = CmpMotion.standardEasing))
                }
            },
            contentKey = { it::class },
            label = "outputsContent",
        ) { content ->
            if (content is OutputsContent.Loaded) {
                LoadedOutputs(state, content, size, header, actions)
            } else {
                OutputsStatePane(content, size, header, actions)
            }
        }
    }
    state.timeInput?.let { input ->
        PulseTimeSheet(input, actions.onTimeTextChange, actions.onTimeConfirm, actions.onTimeDismiss)
    }
}

// Загрузка, ошибка и «нет выходов» — по центру; во вкладке без шапки над ними остаётся название раздела.
@Composable
private fun OutputsStatePane(
    content: OutputsContent,
    size: CmpWindowSize,
    header: DiagnosticsHeader,
    actions: OutputsActions,
) {
    CmpColumn(modifier = Modifier.fillMaxSize()) {
        if (header == DiagnosticsHeader.Panel) {
            val pad = OutputsPadding.of(size)
            CmpText(
                text = stringResource(Strings.string.diagnostics_outputs_title),
                style = CmpTextStyle.Headline1,
                modifier = Modifier.padding(start = pad.horizontal, end = pad.horizontal, top = pad.top),
            )
        }
        CmpBox(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            OutputsStateBox(content, actions)
        }
    }
}

@Composable
private fun OutputsStateBox(content: OutputsContent, actions: OutputsActions) {
    when (content) {
        OutputsContent.Loading -> CmpCircularProgressIndicator()

        OutputsContent.Failed -> CmpStateBox(
            modifier = Modifier.fillMaxSize().wrapContentHeight(),
            icon = CmpIcons.Cable,
            title = stringResource(Strings.string.diagnostics_outputs_error_load),
            tone = CmpStateTone.Error,
        ) {
            CmpButton(
                text = stringResource(Strings.string.diagnostics_outputs_btn_retry),
                onClick = actions.onRetry,
                type = CmpButtonType.Secondary,
            )
        }

        is OutputsContent.Empty -> CmpStateBox(
            modifier = Modifier.fillMaxSize().wrapContentHeight(),
            icon = CmpIcons.Cable,
            title = stringResource(Strings.string.diagnostics_outputs_title_empty),
            text = content.deviceName?.let { stringResource(Strings.string.diagnostics_outputs_msg_empty, it) }
                ?: stringResource(Strings.string.diagnostics_outputs_msg_empty_unknown),
        )

        is OutputsContent.Loaded -> Unit
    }
}

private class OutputsPadding(val horizontal: Dp, val top: Dp) {
    companion object {
        fun of(size: CmpWindowSize) = OutputsPadding(
            horizontal = when {
                size.isCompact -> CmpSpacing.space16
                size.atLeast(CmpWidthClass.Expanded) -> CmpSpacing.space32
                else -> CmpSpacing.space24
            },
            top = if (size.isCompact) CmpSpacing.space16 else CmpSpacing.space24,
        )
    }
}

@Composable
private fun LoadedOutputs(
    state: OutputsState,
    content: OutputsContent.Loaded,
    size: CmpWindowSize,
    header: DiagnosticsHeader,
    actions: OutputsActions,
) {
    val wide = size.atLeast(CmpWidthClass.Expanded)
    val pad = OutputsPadding.of(size)
    val editText = decimalSeconds(state.pulseTenths)
    val aside = @Composable { asideModifier: Modifier ->
        CmpColumn(modifier = asideModifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
            DiagnosticsIntro(
                header = header,
                title = stringResource(Strings.string.diagnostics_outputs_title),
                description = stringResource(Strings.string.diagnostics_outputs_msg_description),
            )
            PulseCard(
                pulseTenths = state.pulseTenths,
                unlimited = state.unlimited,
                onStep = actions.onPulseStep,
                onPreset = actions.onPulsePreset,
                onEdit = { actions.onTimeEdit(editText) },
                onUnlimitedChange = actions.onUnlimitedChange,
            )
        }
    }
    val grid = @Composable { gridModifier: Modifier ->
        OutputsGrid(
            state = state,
            content = content,
            columns = if (size.isCompact) 1 else 2,
            buttonWidth = ButtonWidth,
            actions = actions,
            modifier = gridModifier,
        )
    }
    if (wide) {
        CmpRow(
            modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxSize().padding(horizontal = pad.horizontal),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space24),
        ) {
            aside(
                Modifier.width(AsideWidth).fillMaxHeight().verticalScroll(rememberScrollState())
                    .padding(top = pad.top, bottom = CmpSpacing.space24),
            )
            grid(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                    .padding(top = pad.top, bottom = CmpSpacing.space24),
            )
        }
    } else {
        CmpColumn(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = pad.horizontal, end = pad.horizontal, top = pad.top, bottom = CmpSpacing.space24),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space24),
        ) {
            aside(Modifier.fillMaxWidth())
            grid(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun OutputsGrid(
    state: OutputsState,
    content: OutputsContent.Loaded,
    columns: Int,
    buttonWidth: Dp,
    actions: OutputsActions,
    modifier: Modifier = Modifier,
) {
    val idleCaption = if (state.unlimited) {
        stringResource(Strings.string.diagnostics_outputs_status_unlimited)
    } else {
        secondsText(state.pulseTenths)
    }
    val rowModifier = if (columns > 1) Modifier.fillMaxWidth().height(IntrinsicSize.Max) else Modifier.fillMaxWidth()
    val cardHeight = if (columns > 1) Modifier.fillMaxHeight() else Modifier
    val gap = CmpSpacing.space12
    // Ширина считается здесь, а не в карточке: строка из двух карточек меряется по IntrinsicSize, а
    // BoxWithConstraints (SubcomposeLayout) интринсики не поддерживает.
    BoxWithConstraints(modifier = modifier) {
        val stacked = isNarrowOutputCard((maxWidth - gap * (columns - 1)) / columns)
        CmpColumn(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
            content.outputs.chunked(columns).forEach { line ->
                CmpRow(modifier = rowModifier, horizontalArrangement = Arrangement.spacedBy(gap)) {
                    line.forEach { output ->
                        OutputCard(
                            output = output,
                            row = state.row(output.position),
                            idleCaption = idleCaption,
                            buttonWidth = buttonWidth,
                            stacked = stacked,
                            onPulse = { actions.onOutput(output.position) },
                            onOpenFirmware = actions.onOpenFirmware,
                            modifier = Modifier.weight(1f).then(cardHeight),
                        )
                    }
                    repeat(columns - line.size) { CmpBox(Modifier.weight(1f)) }
                }
            }
        }
    }
}

private const val FADE_MS = 250
private val MaxContentWidth = 1200.dp
private val AsideWidth = 380.dp
private val ButtonWidth = 176.dp
