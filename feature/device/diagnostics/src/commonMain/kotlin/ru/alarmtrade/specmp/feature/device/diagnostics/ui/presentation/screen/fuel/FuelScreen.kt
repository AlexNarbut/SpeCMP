package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_title
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsScaffold

@Composable
fun FuelEntry(onBack: () -> Unit) {
    DiagnosticsScaffold(title = stringResource(Strings.string.diagnostics_fuel_title), onBack = onBack) {}
}
