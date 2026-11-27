package ru.alarmtrade.specmp.feature.communitymaps.domain.repository

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest

/** Свои заявки на народные карты. */
interface MapRequestsRepository {
    /** Все свои заявки — все страницы подряд (догрузки нет). */
    suspend fun allRequests(): Response<List<MapRequest>>
}
