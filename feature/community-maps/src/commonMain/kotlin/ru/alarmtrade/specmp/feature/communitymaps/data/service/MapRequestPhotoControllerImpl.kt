package ru.alarmtrade.specmp.feature.communitymaps.data.service

import co.touchlab.kermit.Logger
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.onError
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoFile
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUpload
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUploadStatus
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.MapRequestsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestPhotoController

internal class MapRequestPhotoControllerImpl(
    private val repository: MapRequestsRepository,
    private val writes: MapRequestWrites,
    private val appScope: CoroutineScope,
    private val dispatchers: AppDispatchers,
) : MapRequestPhotoController {

    private val logger = Logger.withTag(this::class.simpleName.orEmpty())

    private val entries = MutableStateFlow<Map<String, Entry>>(emptyMap())

    override fun uploads(requestId: Int): Flow<Response<List<MapRequestPhotoUpload>>> = entries
        .map { all -> all.values.filter { it.upload.requestId == requestId }.map { it.upload } }
        .distinctUntilChanged()
        .map { Response.Success(it) }

    override suspend fun upload(requestId: Int, photos: List<MapRequestPhotoFile>): Response<List<String>> {
        val added = photos.map { photo ->
            val key = "$KEY_PREFIX${Random.nextLong().toULong().toString(KEY_RADIX)}"
            val upload = MapRequestPhotoUpload(
                key = key,
                requestId = requestId,
                fileId = photo.fileId,
                bytes = photo.bytes,
                status = MapRequestPhotoUploadStatus.Uploading,
            )
            key to Entry(upload, photo)
        }
        entries.update { it + added }
        added.forEach { (key, _) -> start(key) }
        return Response.Success(added.map { it.first })
    }

    override fun retry(key: String) {
        val before = entries.getAndUpdate { all ->
            val entry = all[key]?.takeIf { it.upload.status is MapRequestPhotoUploadStatus.Failed }
            if (entry == null) all else all + (key to entry.with(MapRequestPhotoUploadStatus.Uploading))
        }
        if (before[key]?.upload?.status is MapRequestPhotoUploadStatus.Failed) start(key)
    }

    override fun consume(key: String) {
        entries.update { all ->
            if (all[key]?.upload?.status is MapRequestPhotoUploadStatus.Done) all - key else all
        }
    }

    override fun cancel(key: String) {
        val removed = entries.getAndUpdate { it - key }[key] ?: return
        val fileId = removed.upload.fileId ?: return
        // По очереди записей: идущая загрузка сначала закончит свой запрос.
        appScope.launch(dispatchers.io) { writes.run { deleteQuietly(fileId) } }
    }

    override suspend fun delete(fileId: Int): Response<Unit> =
        appScope.async(dispatchers.io) { writes.run { repository.deletePhoto(fileId) } }.await()

    private fun start(key: String) {
        appScope.launch(dispatchers.io) { writes.run { send(key) } }
    }

    /** Запись файла, известную загрузке, при отмене удаляет [cancel]; созданную, но не записанную, — сама загрузка. */
    private suspend fun send(key: String) {
        val entry = entries.value[key] ?: return
        val requestId = entry.upload.requestId
        val fileId = entry.upload.fileId ?: when (val info = repository.savePhotoInfo(requestId, entry.file)) {
            is Response.Success -> info.value.id.also { id ->
                if (!update(key) { it.withFileId(id) }) {
                    deleteQuietly(id)
                    return
                }
            }

            is Response.Error -> {
                update(key) { it.with(MapRequestPhotoUploadStatus.Failed(info.exception)) }
                return
            }
        }
        val response = repository.uploadPhoto(requestId, fileId, entry.file)
        update(key) {
            when (response) {
                is Response.Success -> it.done(MapRequestPhotoUploadStatus.Done(response.value))
                is Response.Error -> it.with(MapRequestPhotoUploadStatus.Failed(response.exception))
            }
        }
    }

    private suspend fun deleteQuietly(fileId: Int) {
        repository.deletePhoto(fileId).onError { logger.w(it) { "Failed to delete the file record $fileId" } }
    }

    /** `false` — загрузку уже сняли. */
    private fun update(key: String, transform: (Entry) -> Entry): Boolean =
        key in entries.updateAndGet { all -> all[key]?.let { all + (key to transform(it)) } ?: all }

    /** [file] — что отправить (байты держатся до конца загрузки, для повтора). */
    private class Entry(val upload: MapRequestPhotoUpload, val file: MapRequestPhotoFile) {
        fun with(status: MapRequestPhotoUploadStatus) = Entry(upload.copy(status = status), file)

        fun withFileId(fileId: Int) = Entry(upload.copy(fileId = fileId), file.copy(fileId = fileId))

        fun done(status: MapRequestPhotoUploadStatus.Done) =
            Entry(upload.copy(status = status, bytes = ByteArray(0)), file.copy(bytes = ByteArray(0)))
    }

    private companion object {
        const val KEY_PREFIX = "upload-"
        const val KEY_RADIX = 36
    }
}

private fun MapRequestPhotoUpload.copy(
    status: MapRequestPhotoUploadStatus = this.status,
    fileId: Int? = this.fileId,
    bytes: ByteArray = this.bytes,
) = MapRequestPhotoUpload(key, requestId, fileId, bytes, status)

private fun MapRequestPhotoFile.copy(fileId: Int? = this.fileId, bytes: ByteArray = this.bytes) =
    MapRequestPhotoFile(fileId, order, caption, fileName, bytes)
