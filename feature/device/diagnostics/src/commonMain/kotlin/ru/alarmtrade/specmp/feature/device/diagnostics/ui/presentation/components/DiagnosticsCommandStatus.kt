package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components

/** Итог команды диагностики: блок отвечает только «поддерживается» ([SENT]) или «не поддерживается». */
enum class DiagnosticsCommandStatus { IDLE, SENDING, SENT, UNSUPPORTED }
