package ru.alarmtrade.specmp.feature.communitymaps.data.datasource

import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequest
import ru.alarmtrade.specialist.interactors.userManual.UserManualInteractor

internal interface MapRequestsDataSource {
    suspend fun allRequests(): SpecialistResponse<List<UserManualRequest>>
}

internal class SpecialistMapRequestsDataSource(private val interactor: UserManualInteractor) : MapRequestsDataSource {
    override suspend fun allRequests(): SpecialistResponse<List<UserManualRequest>> =
        interactor.loadAllUserManualRequestsUseCase.execute()
}
