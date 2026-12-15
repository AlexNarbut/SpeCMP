package ru.alarmtrade.specmp.feature.communitymaps.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestValidator
import ru.alarmtrade.specialist.interactors.userManual.requests.UpdateUserManualRequestFileData
import ru.alarmtrade.specialist.interactors.userManual.requests.UpdateUserManualRequestFileInfo
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.common.mapIfError
import ru.alarmtrade.specmp.core.common.phone.PhoneNumbers
import ru.alarmtrade.specmp.core.common.safeFlowRun
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse
import ru.alarmtrade.specmp.feature.communitymaps.data.datasource.MapRequestsDataSource
import ru.alarmtrade.specmp.feature.communitymaps.data.mapper.toDomain
import ru.alarmtrade.specmp.feature.communitymaps.data.mapper.toMapRequestFailure
import ru.alarmtrade.specmp.feature.communitymaps.data.mapper.toSdk
import ru.alarmtrade.specmp.feature.communitymaps.data.mapper.uploadedFiles
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestErrorCode
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestFieldError
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoFile
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.MapRequestsRepository

internal class SpecialistMapRequestsRepository(private val dataSource: MapRequestsDataSource) : MapRequestsRepository {
    override suspend fun allRequests(): Response<List<MapRequest>> =
        dataSource.allRequests().toResponse().map { requests -> requests.map { it.toDomain() } }

    override fun requests(): Flow<Response<List<MapRequest>>> = flow {
        emitAll(
            safeFlowRun {
                dataSource.requests().map { response ->
                    response.toResponse().map { requests -> requests.map { it.toDomain() } }
                }
            },
        )
    }

    override suspend fun request(id: Int): Response<MapRequest> =
        dataSource.request(id).toResponse().map { it.toDomain() }

    override suspend fun saveDraft(draft: MapRequestDraft): Response<MapRequest> =
        dataSource.saveDraft(draft.toSdk()).toResponse().failuresToDomain().map { it.toDomain() }

    override suspend fun submit(id: Int): Response<MapRequest> =
        dataSource.submit(id).toResponse().failuresToDomain().map { it.toDomain() }

    override suspend fun validate(draft: MapRequestDraft): Response<List<MapRequestFieldError>> = safeRun {
        val errors = UserManualRequestValidator.validate(draft.toSdk(), draft.uploadedFiles()).map { it.toDomain() }
        val phoneInvalid = draft.phoneDigits.isNotEmpty() && !PhoneNumbers.isValid(draft.phoneDigits)
        if (phoneInvalid) {
            errors + MapRequestFieldError(MapRequestField.PHONE, MapRequestErrorCode.INVALID_FORMAT)
        } else {
            errors
        }
    }

    override suspend fun savePhotoInfo(requestId: Int, photo: MapRequestPhotoFile): Response<MapRequestPhoto> =
        dataSource.saveFileInfo(
            UpdateUserManualRequestFileInfo(photo.fileId, requestId, photo.order, photo.caption.trim()),
        ).toResponse().map { it.toDomain() }

    override suspend fun uploadPhoto(
        requestId: Int,
        fileId: Int,
        photo: MapRequestPhotoFile,
    ): Response<MapRequestPhoto> = dataSource.uploadFile(
        UpdateUserManualRequestFileData(
            id = fileId,
            request = requestId,
            order = photo.order,
            fileName = photo.fileName,
            data = photo.bytes,
            description = photo.caption.trim(),
        ),
    ).toResponse().map { it.toDomain() }

    override suspend fun deletePhoto(fileId: Int): Response<Unit> = dataSource.deleteFile(fileId).toResponse().map {}

    private fun <T> Response<T>.failuresToDomain(): Response<T> =
        mapIfError { error -> Response.Error(error.exception.toMapRequestFailure(), error.message) }
}
