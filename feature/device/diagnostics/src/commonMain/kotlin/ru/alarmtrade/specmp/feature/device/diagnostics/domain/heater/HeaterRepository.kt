package ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater

import kotlinx.coroutines.flow.Flow
import ru.alarmtrade.specmp.core.common.Response

interface HeaterRepository {
    /** Холодный поток: опрос блока стартует при сборе и останавливается при отмене; ошибки опроса поток не обрывают. */
    fun statuses(): Flow<Response<HeaterStatus>>

    suspend fun send(command: HeaterCommand): Response<HeaterCommandReply>
}
