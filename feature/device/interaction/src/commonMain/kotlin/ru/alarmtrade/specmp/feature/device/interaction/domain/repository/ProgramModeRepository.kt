package ru.alarmtrade.specmp.feature.device.interaction.domain.repository

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ProgramModeResult

interface ProgramModeRepository {
    /**
     * BLE: SDK пробует сохранённый PIN или заводской (`1111`, у Микробота `2222`); неверный —
     * [ProgramModeResult.WRONG_PIN], не ошибка. Мешает состояние блока —
     * `Response.Error(ProgramModeBlockedException)`, команда и PIN не отправлялись. USB: PIN не нужен, состояние не
     * проверяется.
     */
    suspend fun enter(): Response<ProgramModeResult>

    /** Выйти из режима программирования (блок перезагружается). Только BLE. */
    suspend fun exit(): Response<Unit>
}
