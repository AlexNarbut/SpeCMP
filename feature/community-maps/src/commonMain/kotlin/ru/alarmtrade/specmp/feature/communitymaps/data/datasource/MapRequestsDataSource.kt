package ru.alarmtrade.specmp.feature.communitymaps.data.datasource

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequest
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestDraft
import ru.alarmtrade.specialist.interactors.userManual.UserManualInteractor
import ru.alarmtrade.specialist.interactors.userManual.requests.GetUserManualRequest
import ru.alarmtrade.specialist.interactors.userManual.requests.SaveUserManualRequestDraft
import ru.alarmtrade.specialist.interactors.userManual.requests.SubmitUserManualRequest

internal interface MapRequestsDataSource {
    suspend fun allRequests(): SpecialistResponse<List<UserManualRequest>>

    fun requests(): Flow<SpecialistResponse<List<UserManualRequest>>>

    suspend fun request(id: Int): SpecialistResponse<UserManualRequest>

    suspend fun saveDraft(draft: UserManualRequestDraft): SpecialistResponse<UserManualRequest>

    suspend fun submit(id: Int): SpecialistResponse<UserManualRequest>
}

internal class SpecialistMapRequestsDataSource(private val interactor: UserManualInteractor) : MapRequestsDataSource {
    override suspend fun allRequests(): SpecialistResponse<List<UserManualRequest>> =
        interactor.loadAllUserManualRequestsUseCase.execute()

    override fun requests(): Flow<SpecialistResponse<List<UserManualRequest>>> =
        flow { emitAll(interactor.getUserManualsRequestsFlowableUseCase.execute()) }

    override suspend fun request(id: Int): SpecialistResponse<UserManualRequest> =
        interactor.getUserManualRequestUseCase.execute(GetUserManualRequest(id))

    override suspend fun saveDraft(draft: UserManualRequestDraft): SpecialistResponse<UserManualRequest> =
        interactor.saveUserManualRequestDraftUseCase.execute(SaveUserManualRequestDraft(draft))

    override suspend fun submit(id: Int): SpecialistResponse<UserManualRequest> =
        interactor.submitUserManualRequestUseCase.execute(SubmitUserManualRequest(id))
}
