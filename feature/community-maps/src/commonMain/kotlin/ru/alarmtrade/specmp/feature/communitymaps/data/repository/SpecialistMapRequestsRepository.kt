package ru.alarmtrade.specmp.feature.communitymaps.data.repository

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse
import ru.alarmtrade.specmp.feature.communitymaps.data.datasource.MapRequestsDataSource
import ru.alarmtrade.specmp.feature.communitymaps.data.mapper.toDomain
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.MapRequestsRepository

internal class SpecialistMapRequestsRepository(private val dataSource: MapRequestsDataSource) : MapRequestsRepository {
    override suspend fun allRequests(): Response<List<MapRequest>> =
        dataSource.allRequests().toResponse().map { requests -> requests.map { it.toDomain() } }
}
