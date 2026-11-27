package ru.alarmtrade.specmp.feature.communitymaps.data

import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequest
import ru.alarmtrade.specmp.feature.communitymaps.data.datasource.MapRequestsDataSource

internal class FakeMapRequestsDataSource : MapRequestsDataSource {
    var requests: SpecialistResponse<List<UserManualRequest>> = SpecialistResponse.Success(emptyList())
    var calls = 0
        private set

    override suspend fun allRequests(): SpecialistResponse<List<UserManualRequest>> {
        calls++
        return requests
    }
}
