package ru.alarmtrade.specmp.feature.communitymaps.domain.model

/**
 * Фото заявки [requestId] в загрузке. [key] — локальный ключ; [fileId] — запись файла на сервере (известна после её
 * создания или задана сразу при замене файла); [bytes] — JPEG, пока он нужен для повтора (у завершённой — пусто).
 */
class MapRequestPhotoUpload(
    val key: String,
    val requestId: Int,
    val fileId: Int?,
    val bytes: ByteArray,
    val status: MapRequestPhotoUploadStatus,
)

sealed interface MapRequestPhotoUploadStatus {
    /** В очереди или грузится: прогресса SDK не отдаёт. */
    data object Uploading : MapRequestPhotoUploadStatus

    data class Failed(val error: Throwable) : MapRequestPhotoUploadStatus

    /** Загружено: [photo] — файл, как его вернул сервер. */
    data class Done(val photo: MapRequestPhoto) : MapRequestPhotoUploadStatus
}

/** Новое фото для загрузки: [fileId] — заменить файл этой записи, иначе создать запись. */
class MapRequestPhotoFile(
    val fileId: Int?,
    val order: Int,
    val caption: String,
    val fileName: String,
    val bytes: ByteArray,
)
