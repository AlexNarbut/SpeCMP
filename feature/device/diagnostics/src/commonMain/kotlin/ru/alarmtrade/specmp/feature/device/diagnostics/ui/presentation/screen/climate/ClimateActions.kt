package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateControl

@Immutable
internal data class ClimateActions(
    val onBack: () -> Unit = {},
    val onCommand: (ClimateControl) -> Unit = {},
    val onOpenFirmware: () -> Unit = {},
    val onTemperatureOpen: () -> Unit = {},
    val onTemperatureChange: (String) -> Unit = {},
    val onTemperatureSubmit: () -> Unit = {},
    val onTemperatureDismiss: () -> Unit = {},
)
