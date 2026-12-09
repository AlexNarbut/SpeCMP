package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_title
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsScaffold

@Composable
fun CanEntry(onBack: () -> Unit) {
    DiagnosticsScaffold(title = stringResource(Strings.string.diagnostics_can_title), onBack = onBack) {}
}
