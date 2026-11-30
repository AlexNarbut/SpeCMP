package ru.alarmtrade.specmp.feature.communitymaps.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequest
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.data.datasource.MapRequestsDataSource

internal class FakeMapRequestsDataSource : MapRequestsDataSource {
    var requests: SpecialistResponse<List<UserManualRequest>> = SpecialistResponse.Success(emptyList())
    var calls = 0
        private set
    var request: SpecialistResponse<UserManualRequest>? = null
    var saveResponse: SpecialistResponse<UserManualRequest>? = null
    var submitResponse: SpecialistResponse<UserManualRequest>? = null
    val savedDrafts = mutableListOf<UserManualRequestDraft>()

    override suspend fun allRequests(): SpecialistResponse<List<UserManualRequest>> {
        calls++
        return requests
    }

    override fun requests(): Flow<SpecialistResponse<List<UserManualRequest>>> = flowOf(requests)

    override suspend fun request(id: Int): SpecialistResponse<UserManualRequest> = checkNotNull(request)

    override suspend fun saveDraft(draft: UserManualRequestDraft): SpecialistResponse<UserManualRequest> {
        savedDrafts += draft
        return checkNotNull(saveResponse)
    }

    override suspend fun submit(id: Int): SpecialistResponse<UserManualRequest> = checkNotNull(submitResponse)
}
