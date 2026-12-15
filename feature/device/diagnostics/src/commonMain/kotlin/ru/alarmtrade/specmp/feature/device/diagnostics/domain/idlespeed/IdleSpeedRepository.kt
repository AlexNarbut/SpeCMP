package ru.alarmtrade.specmp.feature.device.diagnostics.domain.idlespeed

import kotlinx.coroutines.flow.Flow
import ru.alarmtrade.specmp.core.common.Response

interface IdleSpeedRepository {
    /** Обороты: опрос блока идёт, пока поток собирают; ошибки опроса поток не обрывают. */
    fun rpm(): Flow<Response<Int>>

    /** Блок запоминает текущие обороты как холостой ход. */
    suspend fun saveIdleSpeed(): Response<IdleSpeedSaveResult>
}

enum class IdleSpeedSaveResult { SAVED, REJECTED }
