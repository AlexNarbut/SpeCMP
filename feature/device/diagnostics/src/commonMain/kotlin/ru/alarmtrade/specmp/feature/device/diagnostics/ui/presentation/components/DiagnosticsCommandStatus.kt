package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components

/**
 * Итог команды диагностики: блок отвечает «поддерживается» ([SENT]) или «не поддерживается» ([UNSUPPORTED]);
 * [FAILED] — блок не ответил.
 */
enum class DiagnosticsCommandStatus { IDLE, SENDING, SENT, UNSUPPORTED, FAILED }
