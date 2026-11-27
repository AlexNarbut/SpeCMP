package ru.alarmtrade.specmp.feature.communitymaps.presentation

import kotlinx.coroutines.CompletableDeferred
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.MapRequestsRepository

/** Ответы — по очереди; пустая очередь — заявок нет. [gate] задерживает ответ. */
internal class FakeMapRequestsRepository : MapRequestsRepository {
    val responses = ArrayDeque<Response<List<MapRequest>>>()
    var calls = 0
        private set
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun allRequests(): Response<List<MapRequest>> {
        calls++
        gate?.await()
        return responses.removeFirstOrNull() ?: Response.Success(emptyList())
    }
}
