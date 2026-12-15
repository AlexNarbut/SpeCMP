package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelLevel
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice

/**
 * [active] — проверка пройдена, идёт выбор уровня; [checking] — проверка перед калибровкой; [sending] — точка
 * уходит в блок; [notice] — итог последнего действия в нижней панели.
 */
@Immutable
internal data class FuelState(
    val levels: ImmutableList<FuelLevel>,
    val device: DiagnosticsDevice? = null,
    val active: Boolean = false,
    val checking: Boolean = false,
    val selected: FuelLevel? = null,
    val sending: FuelCalibrationAction? = null,
    val notice: FuelNotice? = null,
)

@Immutable
internal sealed interface FuelNotice {
    data object EngineNotStarted : FuelNotice

    data object ProgramModeExited : FuelNotice

    data class Saved(val action: FuelCalibrationAction, val percent: Int) : FuelNotice

    data object Unsupported : FuelNotice

    data object Failed : FuelNotice
}
