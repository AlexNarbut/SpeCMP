package ru.alarmtrade.specmp.feature.communitymaps.data.repository

import ru.alarmtrade.specialist.interactors.userManual.requests.GetUserManualFlowRequest
import ru.alarmtrade.specialist.interactors.userManual.requests.GetUserManualRequest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse
import ru.alarmtrade.specmp.feature.communitymaps.data.datasource.CommunityMapsDataSource
import ru.alarmtrade.specmp.feature.communitymaps.data.mapper.toDomain
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapsPage
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.CommunityMapsRepository

internal class SpecialistCommunityMapsRepository(private val dataSource: CommunityMapsDataSource) :
    CommunityMapsRepository {

    override suspend fun loadFirstPage(equipmentId: Int): Response<CommunityMapsPage> =
        dataSource.loadFirstPage(GetUserManualFlowRequest(equipmentId)).toResponse().map { it.toDomain() }

    override suspend fun loadNextPage(equipmentId: Int): Response<CommunityMapsPage> =
        dataSource.loadNextPage(GetUserManualFlowRequest(equipmentId)).toResponse().map { it.toDomain() }

    override suspend fun map(id: Int): Response<CommunityMap> =
        dataSource.manual(GetUserManualRequest(id)).toResponse().map { it.toDomain() }
}
