package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterPhase
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterType
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice

/** [heater] = null — ждём первого ответа блока. */
@Immutable
data class HeaterState(
    val device: DiagnosticsDevice? = null,
    val heater: HeaterView? = null,
    val pending: HeaterCommand? = null,
    val notice: HeaterNotice? = null,
) {
    val toggleBlocked: Boolean get() = pending != null || notice is HeaterNotice.Waiting
}

@Immutable
data class HeaterView(
    val type: HeaterType,
    val phase: HeaterPhase,
    val temperature: Int,
    val voltage: Float,
    val powerPercent: Int,
    val errors: ImmutableList<Int> = persistentListOf(),
) {
    val isOn: Boolean get() = phase != HeaterPhase.OFF
    val voltageLow: Boolean get() = voltage < LOW_VOLTAGE
}

@Immutable
sealed interface HeaterNotice {
    data class Waiting(val on: Boolean) : HeaterNotice

    data object Failed : HeaterNotice

    data object Cleared : HeaterNotice
}

internal fun HeaterStatus.toView(): HeaterView = HeaterView(
    type = type,
    phase = phase,
    temperature = temperature,
    voltage = voltage,
    powerPercent = powerPercent,
    errors = errors.toImmutableList(),
)

internal const val LOW_VOLTAGE = 11.8f
