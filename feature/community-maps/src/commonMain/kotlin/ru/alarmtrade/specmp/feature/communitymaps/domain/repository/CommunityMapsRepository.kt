package ru.alarmtrade.specmp.feature.communitymaps.domain.repository

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapsPage

interface CommunityMapsRepository {
    /** Сбрасывает постраничную загрузку: первая страница карт комплектации [equipmentId]. */
    suspend fun loadFirstPage(equipmentId: Int): Response<CommunityMapsPage>

    /** Следующая страница последнего [loadFirstPage]: постраничное состояние в SDK одно на приложение. */
    suspend fun loadNextPage(): Response<CommunityMapsPage>

    suspend fun map(id: Int): Response<CommunityMap>
}
