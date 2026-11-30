package ru.alarmtrade.specmp.feature.communitymaps.domain.model

/**
 * Поля формы заявки; [id] = `null` — заявки на сервере ещё нет (создаётся первым сохранением с названием).
 * [phoneDigits] — цифры с кодом страны без `+`; [photos] — файлы заявки в нужном порядке.
 */
data class MapRequestDraft(
    val id: Int?,
    val title: String,
    val description: String,
    val brand: String,
    val model: String,
    val year: Int?,
    val code: String?,
    val name: String,
    val phoneDigits: String,
    val photos: List<MapRequestPhoto>,
)

enum class MapRequestField { TITLE, DESCRIPTION, BRAND, MODEL, YEAR, CODE, NAME, PHONE, PHOTOS, PHOTO }

enum class MapRequestErrorCode { EMPTY, TOO_LONG, OUT_OF_RANGE, INVALID_FORMAT, TOO_MANY, NOT_UPLOADED }

/** [photoId] — у ошибок подписи и файла фото ([MapRequestField.PHOTO]). */
data class MapRequestFieldError(val field: MapRequestField, val code: MapRequestErrorCode, val photoId: Int? = null)

/** Лимиты полей формы — те же, что проверяет SDK при отправке. */
object MapRequestLimits {
    const val TITLE_MAX_LENGTH = 250
    const val DESCRIPTION_MAX_LENGTH = 500
    const val VEHICLE_TEXT_MAX_LENGTH = 500
    const val YEAR_MIN = 1901
    const val YEAR_MAX = 2099
    const val YEAR_LENGTH = 4
    const val CODE_LENGTH = 4
    const val NAME_MAX_LENGTH = 100
    const val PHOTOS_MAX_COUNT = 8
    const val PHOTO_CAPTION_MAX_LENGTH = 500
    const val PHOTO_MAX_BYTES = 30 * 1024 * 1024
}

/** Отправка отклонена проверкой полей. */
class MapRequestInvalidException(val errors: List<MapRequestFieldError>) :
    Exception("Map request is not valid: $errors")

/** Заявка уже не в черновике и не на доработке — правка и отправка невозможны. */
class MapRequestNotEditableException(val status: MapRequestStatus) :
    Exception("Map request in status $status can not be edited")

/** Заявка [requestId] создана, но поля сохранить не удалось. */
class MapRequestNotSavedException(val requestId: Int, cause: Throwable) : Exception(cause.message, cause)
