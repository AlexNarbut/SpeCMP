package ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate

import kotlinx.coroutines.flow.Flow
import ru.alarmtrade.specmp.core.common.Response

interface ClimateRepository {
    /** Холодный поток: опрос стартует при сборе и останавливается при отмене; ошибки опроса поток не обрывают. */
    fun statuses(): Flow<Response<ClimateSnapshot>>

    suspend fun send(command: ClimateCommand): Response<ClimateCommandReply>
}
