package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate

import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateControl
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateSnapshot
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus

/** Команда ушла: прежние итоги кнопок той же строки сбрасываются (ошибка держится до следующей команды строки). */
internal fun ClimateState.sending(control: ClimateControl): ClimateState = copy(
    commands = (
        commands.filter { (key, status) ->
            key.function != control.function || status == DiagnosticsCommandStatus.SENDING
        } + (control to DiagnosticsCommandStatus.SENDING)
        ).toImmutableMap(),
    awaiting = (awaiting - control.function).toImmutableMap(),
)

/** Итог команды; принятая команда функции со статусом — ждём смены статуса. */
internal fun ClimateState.finished(control: ClimateControl, status: DiagnosticsCommandStatus): ClimateState {
    val function = control.function
    val wait = status == DiagnosticsCommandStatus.SENT && function.hasStatus
    return copy(
        commands = (commands + (control to status)).toImmutableMap(),
        awaiting = if (wait) {
            (awaiting + (function to AwaitingStatus(status(function), seq + 1))).toImmutableMap()
        } else {
            awaiting
        },
        seq = if (wait) seq + 1 else seq,
    )
}

/** Новый снимок: функции, чей статус сменился после команды, перестают ждать и подсвечиваются. */
internal fun ClimateState.received(next: ClimateSnapshot): ClimateState {
    val changed = awaiting.filter { (function, wait) -> next.statuses[function] != wait.before }
    // Команда ушла до первого снимка — сравнивать не с чем: ожидание снимаем без подсветки.
    val flashed = changed.filterValues { it.before != null }.keys
    return copy(
        snapshot = next,
        receivedSecondsAgo = 0,
        awaiting = (awaiting - changed.keys).toImmutableMap(),
        highlighted = (highlighted + flashed).toImmutableSet(),
    )
}

internal fun Response<ClimateCommandReply>?.toCommandStatus(): DiagnosticsCommandStatus = when (this) {
    is Response.Success -> when (value) {
        ClimateCommandReply.SUPPORTED -> DiagnosticsCommandStatus.SENT
        ClimateCommandReply.UNSUPPORTED -> DiagnosticsCommandStatus.UNSUPPORTED
    }

    is Response.Error, null -> DiagnosticsCommandStatus.FAILED
}

/** Целое число в [range], иначе `null`. */
internal fun parseTemperature(text: String, range: IntRange): Int? =
    text.trim().takeIf { TEMPERATURE_PATTERN.matches(it) }?.toIntOrNull()?.takeIf { it in range }

/** В поле — только цифры и минус в начале, не длиннее «−128». */
internal fun filterTemperature(text: String): String {
    val digits = text.filter { it.isDigit() }
    val sign = if (text.trimStart().startsWith('-') || text.trimStart().startsWith('−')) "-" else ""
    return (sign + digits).take(MAX_TEMPERATURE_LENGTH)
}

private val TEMPERATURE_PATTERN = Regex("-?\\d+")
private const val MAX_TEMPERATURE_LENGTH = 4
