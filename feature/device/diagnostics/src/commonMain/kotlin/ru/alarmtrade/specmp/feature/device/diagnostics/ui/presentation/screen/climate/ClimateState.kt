package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate

import androidx.compose.runtime.Immutable
import kotlin.time.TimeMark
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateControl
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunctionStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateSnapshot
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice

/**
 * [snapshot] `null` — ждём первого ответа блока (скелетон). [receivedSecondsAgo] — возраст последнего снимка.
 * [awaiting] — команда принята, ждём смены статуса функции (значение — статус на момент отправки и номер ожидания);
 * [highlighted] — статус сменился после команды, карточка подсвечена.
 */
@Immutable
data class ClimateState(
    val temperatureRange: IntRange,
    val device: DiagnosticsDevice? = null,
    val snapshot: ClimateSnapshot? = null,
    val lastSnapshot: TimeMark? = null,
    val receivedSecondsAgo: Int = 0,
    val commands: ImmutableMap<ClimateControl, DiagnosticsCommandStatus> = persistentMapOf(),
    val awaiting: ImmutableMap<ClimateFunction, AwaitingStatus> = persistentMapOf(),
    val highlighted: ImmutableSet<ClimateFunction> = persistentSetOf(),
    val temperatureInput: TemperatureInput? = null,
    val seq: Int = 0,
) {
    val loading: Boolean get() = snapshot == null
    val stale: Boolean get() = snapshot != null && receivedSecondsAgo >= STALE_AFTER_SECONDS

    fun status(function: ClimateFunction): ClimateFunctionStatus? = snapshot?.statuses?.get(function)

    fun command(control: ClimateControl): DiagnosticsCommandStatus = commands[control] ?: DiagnosticsCommandStatus.IDLE
}

@Immutable
data class AwaitingStatus(val before: ClimateFunctionStatus?, val seq: Int)

/** Лист ввода температуры: [text] — как ввёл монтажник, [error] — вне диапазона или не целое число. */
@Immutable
data class TemperatureInput(val text: String, val error: Boolean = false)

const val STALE_AFTER_SECONDS = 10
