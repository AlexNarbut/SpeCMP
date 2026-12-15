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
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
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
    val actions = remember(viewModel, onBack, onOpenFirmwareUpdate) {
        OutputsActions(
            onBack = onBack,
            onOpenFirmware = onOpenFirmwareUpdate,
            onRetry = viewModel::onRetry,
            onPulseStep = viewModel::onPulseStep,
            onPulsePreset = viewModel::onPulsePreset,
            onUnlimitedChange = viewModel::onUnlimitedChange,
            onTimeEdit = viewModel::onTimeEdit,
            onTimeTextChange = viewModel::onTimeTextChange,
            onTimeConfirm = viewModel::onTimeConfirm,
            onTimeDismiss = viewModel::onTimeDismiss,
            onOutput = viewModel::onOutput,
        )
    }
    OutputsScreen(state, actions)
}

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
        CmpAdaptiveBox(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) { size ->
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
                OutputsContentBody(state, content, size, actions)
            }
        }
    }
    state.timeInput?.let { input ->
        PulseTimeSheet(input, actions.onTimeTextChange, actions.onTimeConfirm, actions.onTimeDismiss)
    }
}

@Composable
private fun OutputsContentBody(
    state: OutputsState,
    content: OutputsContent,
    size: CmpWindowSize,
    actions: OutputsActions,
) {
    when (content) {
        OutputsContent.Loading -> CmpBox(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CmpCircularProgressIndicator()
        }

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

        is OutputsContent.Loaded -> LoadedOutputs(state, content, size, actions)
    }
}

@Composable
private fun LoadedOutputs(
    state: OutputsState,
    content: OutputsContent.Loaded,
    size: CmpWindowSize,
    actions: OutputsActions,
) {
    val wide = size.atLeast(CmpWidthClass.Expanded)
    val padX = when {
        size.isCompact -> CmpSpacing.space16
        wide -> CmpSpacing.space32
        else -> CmpSpacing.space24
    }
    val padTop = if (size.isCompact) CmpSpacing.space16 else CmpSpacing.space24
    val editText = decimalSeconds(state.pulseTenths)
    val aside = @Composable { asideModifier: Modifier ->
        CmpColumn(modifier = asideModifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
            CmpText(
                text = stringResource(Strings.string.diagnostics_outputs_msg_description),
                style = CmpTextStyle.Paragraph2,
                color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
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
            modifier = Modifier.widthIn(max = MaxContentWidth).fillMaxSize().padding(horizontal = padX),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space24),
        ) {
            aside(
                Modifier.width(AsideWidth).fillMaxHeight().verticalScroll(rememberScrollState())
                    .padding(top = padTop, bottom = CmpSpacing.space24),
            )
            grid(
                Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                    .padding(top = padTop, bottom = CmpSpacing.space24),
            )
        }
    } else {
        CmpColumn(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = padX, end = padX, top = padTop, bottom = CmpSpacing.space24),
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
