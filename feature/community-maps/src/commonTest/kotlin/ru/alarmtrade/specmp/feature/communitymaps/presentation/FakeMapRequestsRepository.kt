package ru.alarmtrade.specmp.feature.communitymaps.presentation

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestErrorCode
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestFieldError
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoFile
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.MapRequestsRepository
import ru.alarmtrade.specmp.feature.communitymaps.toRequest

/**
 * Ответы — по очереди; пустая очередь списка — заявок нет; загруженный список попадает в [cached], как в SDK. [gate] задерживает ответ списка, [saveGate] — сохранения.
 * Сохранение без ответа в очереди — успех: заявка из черновика (новая получает [nextId]). [validation] — что вернёт
 * проверка (по умолчанию — только пустое название). Фото: запись файла без ответа в очереди — новая с [nextFileId],
 * загрузка — файл `https://x/file-<id>.jpg`, [uploadGate] задерживает загрузку; удаление — успех.
 */
internal class FakeMapRequestsRepository : MapRequestsRepository {
    val responses = ArrayDeque<Response<List<MapRequest>>>()
    var calls = 0
        private set
    var gate: CompletableDeferred<Unit>? = null

    val cached = MutableStateFlow<Response<List<MapRequest>>>(Response.Success(emptyList()))

    val requestResponses = ArrayDeque<Response<MapRequest>>()
    val saveResponses = ArrayDeque<Response<MapRequest>>()
    val submitResponses = ArrayDeque<Response<MapRequest>>()
    val saved = mutableListOf<MapRequestDraft>()
    val submitted = mutableListOf<Int>()
    var saveGate: CompletableDeferred<Unit>? = null
    var nextId = 500
    var validation: (MapRequestDraft) -> List<MapRequestFieldError> = { draft ->
        if (draft.title.isBlank()) {
            listOf(
                MapRequestFieldError(MapRequestField.TITLE, MapRequestErrorCode.EMPTY),
            )
        } else {
            emptyList()
        }
    }

    override suspend fun allRequests(): Response<List<MapRequest>> {
        calls++
        gate?.await()
        val response = responses.removeFirstOrNull() ?: Response.Success(emptyList())
        // Как SDK: загруженный список становится заявками в памяти.
        if (response is Response.Success) cached.update { response }
        return response
    }

    override fun requests(): Flow<Response<List<MapRequest>>> = cached

    override suspend fun request(id: Int): Response<MapRequest> =
        requestResponses.removeFirstOrNull() ?: Response.Error(NoSuchElementException("request $id"))

    override suspend fun saveDraft(draft: MapRequestDraft): Response<MapRequest> {
        saved += draft
        saveGate?.await()
        return saveResponses.removeFirstOrNull() ?: Response.Success(draft.toRequest(draft.id ?: nextId))
    }

    override suspend fun submit(id: Int): Response<MapRequest> {
        submitted += id
        return submitResponses.removeFirstOrNull() ?: Response.Error(IllegalStateException("no submit response"))
    }

    override suspend fun validate(draft: MapRequestDraft): Response<List<MapRequestFieldError>> =
        Response.Success(validation(draft))

    val photoInfoResponses = ArrayDeque<Response<MapRequestPhoto>>()
    val uploadResponses = ArrayDeque<Response<MapRequestPhoto>>()
    val deleteResponses = ArrayDeque<Response<Unit>>()
    val photoInfos = mutableListOf<Pair<Int, MapRequestPhotoFile>>()
    val uploaded = mutableListOf<Pair<Int, MapRequestPhotoFile>>()
    val deleted = mutableListOf<Int>()
    var uploadGate: CompletableDeferred<Unit>? = null
    var nextFileId = 900

    override suspend fun savePhotoInfo(requestId: Int, photo: MapRequestPhotoFile): Response<MapRequestPhoto> {
        photoInfos += requestId to photo
        return photoInfoResponses.removeFirstOrNull()
            ?: Response.Success(MapRequestPhoto(photo.fileId ?: nextFileId++, null, photo.caption.ifBlank { null }))
    }

    override suspend fun uploadPhoto(
        requestId: Int,
        fileId: Int,
        photo: MapRequestPhotoFile,
    ): Response<MapRequestPhoto> {
        uploaded += fileId to photo
        uploadGate?.await()
        return uploadResponses.removeFirstOrNull()
            ?: Response.Success(MapRequestPhoto(fileId, "https://x/file-$fileId.jpg", photo.caption.ifBlank { null }))
    }

    override suspend fun deletePhoto(fileId: Int): Response<Unit> {
        deleted += fileId
        return deleteResponses.removeFirstOrNull() ?: Response.Success(Unit)
    }

    fun emit(requests: List<MapRequest>) {
        cached.update { Response.Success(requests) }
    }
}
