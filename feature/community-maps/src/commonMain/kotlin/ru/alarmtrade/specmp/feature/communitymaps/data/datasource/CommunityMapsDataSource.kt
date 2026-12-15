package ru.alarmtrade.specmp.feature.communitymaps.data.datasource

import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.userManuals.UserManual
import ru.alarmtrade.specialist.domain.userManuals.UserManualsPage
import ru.alarmtrade.specialist.interactors.userManual.UserManualInteractor
import ru.alarmtrade.specialist.interactors.userManual.requests.GetUserManualFlowRequest
import ru.alarmtrade.specialist.interactors.userManual.requests.GetUserManualRequest

internal interface CommunityMapsDataSource {
    suspend fun loadFirstPage(request: GetUserManualFlowRequest): SpecialistResponse<UserManualsPage>
    suspend fun loadNextPage(request: GetUserManualFlowRequest): SpecialistResponse<UserManualsPage>
    suspend fun manual(request: GetUserManualRequest): SpecialistResponse<UserManual>
}

internal class SpecialistCommunityMapsDataSource(private val interactor: UserManualInteractor) :
    CommunityMapsDataSource {
    override suspend fun loadFirstPage(request: GetUserManualFlowRequest): SpecialistResponse<UserManualsPage> =
        interactor.loadFirstUserManualsPageUseCase.execute(request)

    override suspend fun loadNextPage(request: GetUserManualFlowRequest): SpecialistResponse<UserManualsPage> =
        interactor.loadNextVehicleUserManualsPageUseCase.execute(request)

    override suspend fun manual(request: GetUserManualRequest): SpecialistResponse<UserManual> =
        interactor.getUserManualUseCase.execute(request)
}
