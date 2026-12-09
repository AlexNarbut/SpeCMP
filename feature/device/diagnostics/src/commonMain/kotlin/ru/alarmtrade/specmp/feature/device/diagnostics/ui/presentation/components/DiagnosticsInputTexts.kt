package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components

import androidx.compose.runtime.Immutable

@Immutable
internal class DiagnosticsInputTexts(
    val title: String,
    val subtitle: String,
    val label: String,
    val unit: String?,
    val hint: String,
    val error: String,
    val cancel: String,
    val confirm: String,
)
