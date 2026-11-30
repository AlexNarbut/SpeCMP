package ru.alarmtrade.specmp.feature.communitymaps.presentation

import kotlinx.coroutines.CompletableDeferred
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapsPage
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.CommunityMapsRepository

/** Ответы — по очереди; пустая очередь — пустая последняя страница. [firstPageGate] задерживает первую страницу. */
internal class FakeCommunityMapsRepository : CommunityMapsRepository {
    val firstPages = ArrayDeque<Response<CommunityMapsPage>>()
    val nextPages = ArrayDeque<Response<CommunityMapsPage>>()
    val maps = ArrayDeque<Response<CommunityMap>>()
    val firstPageCalls = mutableListOf<Int>()
    val nextPageCalls = mutableListOf<Int>()
    val mapCalls = mutableListOf<Int>()
    var firstPageGate: CompletableDeferred<Unit>? = null

    override suspend fun loadFirstPage(equipmentId: Int): Response<CommunityMapsPage> {
        firstPageCalls += equipmentId
        firstPageGate?.await()
        return firstPages.removeFirstOrNull() ?: Response.Success(CommunityMapsPage(emptyList(), hasMore = false))
    }

    override suspend fun loadNextPage(equipmentId: Int): Response<CommunityMapsPage> {
        nextPageCalls += equipmentId
        return nextPages.removeFirstOrNull() ?: Response.Success(CommunityMapsPage(emptyList(), hasMore = false))
    }

    override suspend fun map(id: Int): Response<CommunityMap> {
        mapCalls += id
        return maps.removeFirst()
    }
}
