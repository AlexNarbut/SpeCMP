package ru.alarmtrade.specmp.feature.device.interaction.testing

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.interaction.domain.repository.DisarmRepository

/** Ответы [disarm] — [results] по порядку, последний повторяется. */
class FakeDisarmRepository : DisarmRepository {
    var results: List<Response<Unit>> = listOf(Response.Success(Unit))
    var calls = 0
        private set

    override suspend fun disarm(): Response<Unit> = results[minOf(calls++, results.lastIndex)]
}
