package ru.alarmtrade.specmp.feature.communitymaps.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequest
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestDraft
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestFile
import ru.alarmtrade.specialist.interactors.userManual.requests.UpdateUserManualRequestFileData
import ru.alarmtrade.specialist.interactors.userManual.requests.UpdateUserManualRequestFileInfo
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

    var fileResponse: SpecialistResponse<UserManualRequestFile>? = null
    var deleteResponse: SpecialistResponse<Int>? = null
    val fileInfos = mutableListOf<UpdateUserManualRequestFileInfo>()
    val fileUploads = mutableListOf<UpdateUserManualRequestFileData>()
    val deletedFiles = mutableListOf<Int>()

    override suspend fun saveFileInfo(
        info: UpdateUserManualRequestFileInfo,
    ): SpecialistResponse<UserManualRequestFile> {
        fileInfos += info
        return checkNotNull(fileResponse)
    }

    override suspend fun uploadFile(file: UpdateUserManualRequestFileData): SpecialistResponse<UserManualRequestFile> {
        fileUploads += file
        return checkNotNull(fileResponse)
    }

    override suspend fun deleteFile(id: Int): SpecialistResponse<Int> {
        deletedFiles += id
        return checkNotNull(deleteResponse)
    }
}
