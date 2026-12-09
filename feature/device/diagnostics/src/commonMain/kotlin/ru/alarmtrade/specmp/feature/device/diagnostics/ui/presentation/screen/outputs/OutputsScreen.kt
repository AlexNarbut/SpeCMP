package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_outputs_title
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsScaffold

@Composable
fun OutputsEntry(onBack: () -> Unit) {
    DiagnosticsScaffold(title = stringResource(Strings.string.diagnostics_outputs_title), onBack = onBack) {}
}
