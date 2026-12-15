package ru.alarmtrade.specmp.feature.communitymaps.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestFieldError
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoFile

/** Свои заявки на народные карты. */
interface MapRequestsRepository {
    /** Все свои заявки — все страницы подряд (догрузки нет). */
    suspend fun allRequests(): Response<List<MapRequest>>

    /** Загруженные заявки в памяти SDK: обновляются после чтения, сохранения и отправки любой заявки. */
    fun requests(): Flow<Response<List<MapRequest>>>

    suspend fun request(id: Int): Response<MapRequest>

    /**
     * Создаёт заявку (без id — по названию) и сохраняет поля. Ошибки: [MapRequestNotEditableException],
     * [MapRequestNotSavedException] — создана, но поля не сохранены.
     */
    suspend fun saveDraft(draft: MapRequestDraft): Response<MapRequest>

    /**
     * На проверку то, что сохранено на сервере. Ошибки: [MapRequestInvalidException],
     * [MapRequestNotEditableException].
     */
    suspend fun submit(id: Int): Response<MapRequest>

    /** Проверка полей перед отправкой (правила SDK; телефон — по маске страны). */
    suspend fun validate(draft: MapRequestDraft): Response<List<MapRequestFieldError>>

    /** Запись файла заявки без самого файла: создаёт новую ([MapRequestPhotoFile.fileId] `null`) или обновляет. */
    suspend fun savePhotoInfo(requestId: Int, photo: MapRequestPhotoFile): Response<MapRequestPhoto>

    /** Файл в запись [fileId] (подпись и место записи обновляются тем же запросом). */
    suspend fun uploadPhoto(requestId: Int, fileId: Int, photo: MapRequestPhotoFile): Response<MapRequestPhoto>

    suspend fun deletePhoto(fileId: Int): Response<Unit>
}
