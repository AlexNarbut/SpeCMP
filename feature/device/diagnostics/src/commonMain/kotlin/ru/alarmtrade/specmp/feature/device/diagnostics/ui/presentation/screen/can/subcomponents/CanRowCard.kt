package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.subcomponents

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_status_move
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_status_noise
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandTone
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.effect.CmpAnimatedVisibility
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.CommandErrorNotice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandButton
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanCaution
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanGroup
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanRow
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanState

/** Группа команд: заголовок и карточка со строками, разделёнными линией. */
@Composable
internal fun CanGroupSection(
    group: CanGroup,
    state: CanState,
    onCommand: (CanCommand) -> Unit,
    onOpenFirmware: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    CmpColumn(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(GroupTitleGap)) {
        CmpText(
            text = stringResource(group.title()),
            style = CmpTextStyle.Headline3,
            color = colors.foregroundOnDarkSecondaryDefault,
            modifier = Modifier.semantics { heading() },
        )
        CmpCard(
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(CmpBorderWidth.listItem, colors.borderHighlight),
            containerColor = colors.backgroundSurfaceCard,
        ) {
            CanRow.entries.filter { it.group == group }.forEachIndexed { index, row ->
                if (index > 0) CmpDivider()
                CanRowContent(row, state, onCommand, onOpenFirmware)
            }
        }
    }
}

@Composable
private fun CanRowContent(row: CanRow, state: CanState, onCommand: (CanCommand) -> Unit, onOpenFirmware: () -> Unit) {
    val error = row.commands.firstOrNull { state.status(it).isError() }
    // Плашка скрывается плавно с прежним текстом — держим последнюю ошибку строки (команду и статус).
    var lastError by remember { mutableStateOf(error?.let { it to state.status(it) }) }
    SideEffect { if (error != null) lastError = error to state.status(error) }
    CmpColumn(
        modifier = Modifier.fillMaxWidth().padding(CmpSpacing.space12),
    ) {
        row.rowTitle()?.let {
            CmpText(
                text = stringResource(it),
                style = CmpTextStyle.Paragraph2,
                modifier = Modifier.padding(start = CmpSpacing.space4, end = CmpSpacing.space4, bottom = RowGap),
            )
        }
        CmpRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            row.commands.forEach { command ->
                DiagnosticsCommandButton(
                    label = stringResource(command.label()),
                    icon = canCommandPainter(command),
                    status = state.status(command),
                    onClick = { onCommand(command) },
                    modifier = Modifier.weight(1f),
                    tone = if (row.caution != null) CmpCommandTone.Caution else CmpCommandTone.Normal,
                    caption = row.caution?.let { stringResource(it.caption()) },
                )
            }
        }
        // Отступ до плашки — внутри анимируемого блока, иначе он появляется и пропадает скачком.
        CmpAnimatedVisibility(visible = error != null) {
            val (command, status) = (error?.let { it to state.status(it) } ?: lastError) ?: return@CmpAnimatedVisibility
            CommandErrorNotice(
                status = status,
                command = stringResource(command.fullName()),
                onOpenFirmware = onOpenFirmware,
                modifier = Modifier.padding(top = RowGap),
            )
        }
    }
}

private fun DiagnosticsCommandStatus.isError() =
    this == DiagnosticsCommandStatus.UNSUPPORTED || this == DiagnosticsCommandStatus.FAILED

private fun CanCaution.caption() = when (this) {
    CanCaution.MOVE -> Strings.string.diagnostics_can_status_move
    CanCaution.NOISE -> Strings.string.diagnostics_can_status_noise
}

private val GroupTitleGap = 10.dp
private val RowGap = 10.dp
