package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.subcomponents

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.KeyboardType
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_btn_done
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_error_time
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_hint_time
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_label_time
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_label_unit_seconds
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_subtitle_time
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_title_pulse
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsInputSheet
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsInputTexts
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.TimeInput

@Composable
internal fun PulseTimeSheet(
    input: TimeInput,
    onChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    DiagnosticsInputSheet(
        value = input.text,
        isError = input.error,
        texts = pulseTimeTexts(),
        keyboardType = KeyboardType.Decimal,
        onChange = onChange,
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun pulseTimeTexts(): DiagnosticsInputTexts = DiagnosticsInputTexts(
    title = stringResource(Strings.string.diagnostics_outputs_title_pulse),
    subtitle = stringResource(Strings.string.diagnostics_outputs_subtitle_time),
    label = stringResource(Strings.string.diagnostics_outputs_label_time),
    unit = stringResource(Strings.string.diagnostics_outputs_label_unit_seconds),
    hint = stringResource(Strings.string.diagnostics_outputs_hint_time),
    error = stringResource(Strings.string.diagnostics_outputs_error_time),
    cancel = stringResource(Strings.string.diagnostics_outputs_btn_cancel),
    confirm = stringResource(Strings.string.diagnostics_outputs_btn_done),
)
