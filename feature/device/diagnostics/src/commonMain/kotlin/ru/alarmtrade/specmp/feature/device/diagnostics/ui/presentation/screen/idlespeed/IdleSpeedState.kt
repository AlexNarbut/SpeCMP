package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice

/**
 * [rpm] `null` — ждём первый снимок блока (или связь потеряна); [confirmRpm] — открыт диалог записи этих оборотов;
 * [savedRpm] — записано в блок (метка на тахометре); [device] — блок для подзаголовка шапки.
 */
@Immutable
data class IdleSpeedState(
    val rpm: Int? = null,
    val saving: Boolean = false,
    val confirmRpm: Int? = null,
    val savedRpm: Int? = null,
    val result: IdleSpeedResult? = null,
    val device: DiagnosticsDevice? = null,
) {
    val canSave: Boolean get() = rpm != null && rpm > 0
    val invalidRpm: Boolean get() = rpm != null && rpm <= 0
}

@Immutable
sealed interface IdleSpeedResult {
    @Immutable
    data class Saved(val rpm: Int) : IdleSpeedResult

    data object Failed : IdleSpeedResult
}
