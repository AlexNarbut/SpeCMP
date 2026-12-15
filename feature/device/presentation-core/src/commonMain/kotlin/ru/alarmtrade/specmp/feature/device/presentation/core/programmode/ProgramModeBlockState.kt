package ru.alarmtrade.specmp.feature.device.presentation.core.programmode

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlocker

/** Диалог «Блок не готов к программированию»: что мешает и ход снятия с охраны из диалога. */
@Immutable
data class ProgramModeBlockState(
    val blockers: Set<ProgramModeBlocker>,
    val disarming: Boolean = false,
    val disarmFailed: Boolean = false,
) {
    val canDisarm: Boolean
        get() = ProgramModeBlocker.ARMED in blockers

    fun disarmStarted(): ProgramModeBlockState = copy(disarming = true, disarmFailed = false)

    fun disarmFailed(): ProgramModeBlockState = copy(disarming = false, disarmFailed = true)
}
