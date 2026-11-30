package ru.alarmtrade.specmp.feature.communitymaps.domain.repository

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapsPage

interface CommunityMapsRepository {
    /** Сбрасывает постраничную загрузку: первая страница карт комплектации [equipmentId]. */
    suspend fun loadFirstPage(equipmentId: Int): Response<CommunityMapsPage>

    /** Следующая страница карт [equipmentId] после его [loadFirstPage]; списки разных авто независимы. */
    suspend fun loadNextPage(equipmentId: Int): Response<CommunityMapsPage>

    suspend fun map(id: Int): Response<CommunityMap>
}
