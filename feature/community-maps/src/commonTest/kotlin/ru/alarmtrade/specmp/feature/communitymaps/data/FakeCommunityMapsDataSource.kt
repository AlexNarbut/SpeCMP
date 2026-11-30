package ru.alarmtrade.specmp.feature.communitymaps.data

import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.userManuals.UserManual
import ru.alarmtrade.specialist.domain.userManuals.UserManualsPage
import ru.alarmtrade.specialist.interactors.userManual.requests.GetUserManualFlowRequest
import ru.alarmtrade.specialist.interactors.userManual.requests.GetUserManualRequest
import ru.alarmtrade.specmp.feature.communitymaps.data.datasource.CommunityMapsDataSource

internal class FakeCommunityMapsDataSource : CommunityMapsDataSource {
    var firstPage: SpecialistResponse<UserManualsPage> = SpecialistResponse.Success(UserManualsPage(emptyList(), false))
    var nextPage: SpecialistResponse<UserManualsPage> = SpecialistResponse.Success(UserManualsPage(emptyList(), false))
    var manual: SpecialistResponse<UserManual>? = null
    val firstPageRequests = mutableListOf<Int>()
    val manualRequests = mutableListOf<Int>()
    val nextPageRequests = mutableListOf<Int>()

    override suspend fun loadFirstPage(request: GetUserManualFlowRequest): SpecialistResponse<UserManualsPage> {
        firstPageRequests += request.equipmentId
        return firstPage
    }

    override suspend fun loadNextPage(request: GetUserManualFlowRequest): SpecialistResponse<UserManualsPage> {
        nextPageRequests += request.equipmentId
        return nextPage
    }

    override suspend fun manual(request: GetUserManualRequest): SpecialistResponse<UserManual> {
        manualRequests += request.id
        return requireNotNull(manual) { "manual response is not set" }
    }
}
