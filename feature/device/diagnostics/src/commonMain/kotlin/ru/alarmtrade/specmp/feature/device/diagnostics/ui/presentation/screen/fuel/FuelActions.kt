package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel

import androidx.compose.runtime.Immutable

@Immutable
internal data class FuelActions(
    val onBack: () -> Unit = {},
    val onStart: () -> Unit = {},
    val onSelect: (Int) -> Unit = {},
    val onAdd: () -> Unit = {},
    val onDelete: () -> Unit = {},
)
