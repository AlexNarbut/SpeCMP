package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can

import androidx.compose.foundation.layout.Arrangement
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
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_msg_description
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_title
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsHeader
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsIntro
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsScaffold
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.diagnosticsDeviceSubtitle
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.subcomponents.CanConfirmDialog
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.subcomponents.CanGroupSection
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.subcomponents.rowTitle

@Composable
fun CanEntry(onBack: () -> Unit, onOpenFirmwareUpdate: () -> Unit) {
    val viewModel = koinViewModel<CanViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CanScreen(
        state = state,
        onBack = onBack,
        onCommand = viewModel::onCommand,
        onConfirm = viewModel::onConfirm,
        onConfirmDismiss = viewModel::onConfirmDismiss,
        onOpenFirmware = onOpenFirmwareUpdate,
    )
}

/**
 * «Диагностика CAN» без своей шапки — вкладка другого экрана. VM — в скоупе записи навигации этого экрана:
 * переключение вкладок её не сбрасывает. [compactHeader] — низкое окно, без заголовка и описания.
 */
@Composable
fun CanPanel(onOpenFirmwareUpdate: () -> Unit, modifier: Modifier = Modifier, compactHeader: Boolean = false) {
    val viewModel = koinViewModel<CanViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    CanContent(
        state = state,
        header = if (compactHeader) DiagnosticsHeader.Compact else DiagnosticsHeader.Panel,
        onCommand = viewModel::onCommand,
        onConfirm = viewModel::onConfirm,
        onConfirmDismiss = viewModel::onConfirmDismiss,
        onOpenFirmware = onOpenFirmwareUpdate,
        modifier = modifier,
    )
}

@Composable
internal fun CanScreen(
    state: CanState,
    onBack: () -> Unit,
    onCommand: (CanCommand) -> Unit,
    onConfirm: () -> Unit,
    onConfirmDismiss: () -> Unit,
    onOpenFirmware: () -> Unit,
) {
    DiagnosticsScaffold(
        title = stringResource(Strings.string.diagnostics_can_title),
        onBack = onBack,
        subtitle = diagnosticsDeviceSubtitle(state.device),
    ) { padding ->
        CanContent(
            state = state,
            header = DiagnosticsHeader.Screen,
            onCommand = onCommand,
            onConfirm = onConfirm,
            onConfirmDismiss = onConfirmDismiss,
            onOpenFirmware = onOpenFirmware,
            modifier = Modifier.padding(padding),
        )
    }
}

@Composable
internal fun CanContent(
    state: CanState,
    header: DiagnosticsHeader,
    onCommand: (CanCommand) -> Unit,
    onConfirm: () -> Unit,
    onConfirmDismiss: () -> Unit,
    onOpenFirmware: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CmpAdaptiveBox(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) { window ->
        val layout = CanLayout.of(window.widthClass)
        val columns = remember(layout, window.width) { balancedColumns(layout.columnCount(window.width)) }
        CmpColumn(
            modifier = Modifier
                .widthIn(max = layout.maxWidth)
                .fillMaxWidth()
                .padding(horizontal = layout.paddingH)
                .padding(top = layout.paddingTop, bottom = CmpSpacing.space32),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space24),
        ) {
            DiagnosticsIntro(
                header = header,
                title = stringResource(Strings.string.diagnostics_can_title),
                description = stringResource(Strings.string.diagnostics_can_msg_description),
                modifier = Modifier.widthIn(max = DescriptionMaxWidth),
            )
            CmpRow(horizontalArrangement = Arrangement.spacedBy(ColumnGap)) {
                columns.forEach { groups ->
                    CmpColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space24),
                    ) {
                        groups.forEach { group ->
                            CanGroupSection(group, state, onCommand, onOpenFirmware)
                        }
                    }
                }
            }
        }
    }
    state.confirm?.let { CanConfirmDialog(it, onConfirm, onConfirmDismiss) }
}

private enum class CanLayout(val paddingH: Dp, val paddingTop: Dp, val maxWidth: Dp) {
    Compact(CmpSpacing.space16, CmpSpacing.space16, Dp.Unspecified),
    Medium(CmpSpacing.space24, CmpSpacing.space24, Dp.Unspecified),
    Wide(CmpSpacing.space32, CmpSpacing.space24, 1200.dp),
    ;

    // Колонок столько, сколько влезает по ширине: пара кнопок с подписью «Выключить» не уже MinColumnWidth.
    fun columnCount(window: Dp): Int {
        val content = (if (maxWidth == Dp.Unspecified) window else minOf(window, maxWidth)) - paddingH * 2
        return ((content + ColumnGap) / (MinColumnWidth + ColumnGap)).toInt().coerceIn(1, MAX_COLUMNS)
    }

    companion object {
        fun of(widthClass: CmpWidthClass): CanLayout = when (widthClass) {
            CmpWidthClass.Compact -> Compact
            CmpWidthClass.Medium -> Medium
            CmpWidthClass.Expanded, CmpWidthClass.Large -> Wide
        }
    }
}

// Как CSS columns в макете: группы идут по порядку сверху вниз; высота колонки — наименьшая, при которой все
// группы помещаются (вес — примерная высота в dp: заголовок группы, строки с подписью и без).
private fun balancedColumns(count: Int): List<List<CanGroup>> {
    val heights = CanGroup.entries.map { group ->
        GROUP_HEIGHT + CanRow.entries.filter { it.group == group }
            .sumOf { if (it.rowTitle() != null) TITLED_ROW_HEIGHT else ROW_HEIGHT }
    }
    var limit = heights.max()
    while (true) {
        val columns = fill(heights, limit)
        if (columns.size <= count) return columns.map { column -> column.map { CanGroup.entries[it] } }
        limit += LIMIT_STEP
    }
}

private fun fill(heights: List<Int>, limit: Int): List<List<Int>> {
    val columns = mutableListOf(mutableListOf<Int>())
    var used = 0
    heights.forEachIndexed { index, height ->
        if (used + height > limit && columns.last().isNotEmpty()) {
            columns += mutableListOf<Int>()
            used = 0
        }
        columns.last() += index
        used += height
    }
    return columns
}

private const val GROUP_HEIGHT = 58
private const val ROW_HEIGHT = 80
private const val TITLED_ROW_HEIGHT = 114
private const val LIMIT_STEP = 4
private val DescriptionMaxWidth = 720.dp
private val ColumnGap = CmpSpacing.space20
private val MinColumnWidth = 340.dp
private const val MAX_COLUMNS = 3
