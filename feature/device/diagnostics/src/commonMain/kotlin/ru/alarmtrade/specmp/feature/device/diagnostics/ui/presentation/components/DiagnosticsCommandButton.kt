package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_status_failed
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_status_sending
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_status_sent
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_status_unsupported
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandStatus
import ru.alarmtrade.specmp.core.ui.view.button.CmpCommandTone

/**
 * Кнопка команды диагностики (строка 56dp). Строка состояния — по [status]; в покое — [caption] (например,
 * «Движение» у опасной команды) или ничего. Пока команда отправляется, повторное нажатие заблокировано.
 */
@Composable
internal fun DiagnosticsCommandButton(
    label: String,
    icon: Painter,
    status: DiagnosticsCommandStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tone: CmpCommandTone = CmpCommandTone.Normal,
    caption: String? = null,
) {
    CmpCommandButton(
        label = label,
        icon = icon,
        onClick = onClick,
        modifier = modifier,
        status = when (status) {
            DiagnosticsCommandStatus.IDLE -> CmpCommandStatus.Idle
            DiagnosticsCommandStatus.SENDING -> CmpCommandStatus.Sending
            DiagnosticsCommandStatus.SENT -> CmpCommandStatus.Done
            DiagnosticsCommandStatus.UNSUPPORTED, DiagnosticsCommandStatus.FAILED -> CmpCommandStatus.Failed
        },
        caption = when (status) {
            DiagnosticsCommandStatus.IDLE -> caption
            DiagnosticsCommandStatus.SENDING -> stringResource(Strings.string.diagnostics_common_status_sending)
            DiagnosticsCommandStatus.SENT -> stringResource(Strings.string.diagnostics_common_status_sent)
            DiagnosticsCommandStatus.UNSUPPORTED -> stringResource(Strings.string.diagnostics_common_status_unsupported)
            DiagnosticsCommandStatus.FAILED -> stringResource(Strings.string.diagnostics_common_status_failed)
        },
        enabled = enabled,
        tone = tone,
    )
}
