package ru.alarmtrade.specmp.feature.communitymaps.data.mapper

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequest
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestDraft
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestDraftFile
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestDraftNotSavedException
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestErrorCode
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestField
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestFieldError
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestFile
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestNotEditableException
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestStatus
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestValidationException
import ru.alarmtrade.specmp.core.common.AppException
import ru.alarmtrade.specmp.core.common.phone.PhoneNumbers
import ru.alarmtrade.specmp.core.specialist.sdk.sdkAppError
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestContact
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestErrorCode
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestFieldError
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestInvalidException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestNotEditableException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestNotSavedException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestVehicle

internal fun UserManualRequest.toDomain(): MapRequest = MapRequest(
    id = id,
    status = status.toDomain(),
    moderatorComment = statusComment.ifBlank { null },
    title = title.ifBlank { null },
    description = description.ifBlank { null },
    vehicle = MapRequestVehicle(
        brand = vehicleBrand.ifBlank { null },
        model = vehicleModel.ifBlank { null },
        year = vehicleYear,
        code = vehicleCode?.ifBlank { null },
    ),
    contact = MapRequestContact(name = ownerName.ifBlank { null }, phone = ownerPhone.ifBlank { null }),
    createdAt = createDate.toInstant(TimeZone.UTC),
    photos = files.values.sortedBy { it.order }.map { it.toDomain() },
)

internal fun UserManualRequestFile.toDomain(): MapRequestPhoto =
    MapRequestPhoto(id = id, url = fileUrl.ifBlank { null }, caption = description.ifBlank { null })

internal fun UserManualRequestStatus.toDomain(): MapRequestStatus = when (this) {
    UserManualRequestStatus.EDITING -> MapRequestStatus.DRAFT
    UserManualRequestStatus.SENT, UserManualRequestStatus.REVIEW -> MapRequestStatus.REVIEW
    UserManualRequestStatus.REVISION -> MapRequestStatus.REVISION
    UserManualRequestStatus.APPROVED -> MapRequestStatus.PUBLISHED
    UserManualRequestStatus.REVIEW_FAILED -> MapRequestStatus.REJECTED
    UserManualRequestStatus.UNKNOWN -> MapRequestStatus.UNKNOWN
}

/** Пустой телефон уходит пустым, иначе — `+` и цифры, как в техпомощи. */
internal fun MapRequestDraft.toSdk(): UserManualRequestDraft = UserManualRequestDraft(
    id = id,
    title = title.trim(),
    description = description.trim(),
    vehicleBrand = brand.trim(),
    vehicleModel = model.trim(),
    vehicleYear = year,
    vehicleCode = code?.trim()?.ifEmpty { null },
    userName = name.trim(),
    phone = phoneDigits.takeIf { it.isNotEmpty() }?.let(PhoneNumbers::toE164).orEmpty(),
    files = photos.map { UserManualRequestDraftFile(it.id, it.caption.orEmpty()) },
)

/** Файлы черновика в виде, в котором SDK проверяет «файл загружен». */
internal fun MapRequestDraft.uploadedFiles(): List<UserManualRequestFile> = photos.mapIndexed { order, photo ->
    UserManualRequestFile(
        id = photo.id,
        requestId = id ?: 0,
        order = order,
        description = photo.caption.orEmpty(),
        fileName = "",
        fileUrl = photo.url.orEmpty(),
    )
}

internal fun UserManualRequestFieldError.toDomain(): MapRequestFieldError =
    MapRequestFieldError(field = field.toDomain(), code = code.toDomain(), photoId = fileId)

private fun UserManualRequestField.toDomain(): MapRequestField = when (this) {
    UserManualRequestField.TITLE -> MapRequestField.TITLE
    UserManualRequestField.DESCRIPTION -> MapRequestField.DESCRIPTION
    UserManualRequestField.VEHICLE_BRAND -> MapRequestField.BRAND
    UserManualRequestField.VEHICLE_MODEL -> MapRequestField.MODEL
    UserManualRequestField.VEHICLE_YEAR -> MapRequestField.YEAR
    UserManualRequestField.VEHICLE_CODE -> MapRequestField.CODE
    UserManualRequestField.USER_NAME -> MapRequestField.NAME
    UserManualRequestField.PHONE -> MapRequestField.PHONE
    UserManualRequestField.FILES -> MapRequestField.PHOTOS
    UserManualRequestField.FILE_DESCRIPTION, UserManualRequestField.FILE_CONTENT -> MapRequestField.PHOTO
}

private fun UserManualRequestErrorCode.toDomain(): MapRequestErrorCode = when (this) {
    UserManualRequestErrorCode.EMPTY -> MapRequestErrorCode.EMPTY
    UserManualRequestErrorCode.TOO_LONG -> MapRequestErrorCode.TOO_LONG
    UserManualRequestErrorCode.OUT_OF_RANGE -> MapRequestErrorCode.OUT_OF_RANGE
    UserManualRequestErrorCode.INVALID_FORMAT -> MapRequestErrorCode.INVALID_FORMAT
    UserManualRequestErrorCode.TOO_MANY -> MapRequestErrorCode.TOO_MANY
    UserManualRequestErrorCode.NOT_UPLOADED -> MapRequestErrorCode.NOT_UPLOADED
}

/** Исключения сценария черновика SDK — в исключения фичи; прочие (связь, сервер) — как есть. */
internal fun Throwable.toMapRequestFailure(): Throwable = when (this) {
    is UserManualRequestValidationException -> MapRequestInvalidException(errors.map { it.toDomain() })
    is UserManualRequestNotEditableException -> MapRequestNotEditableException(status.toDomain())
    is UserManualRequestDraftNotSavedException -> MapRequestNotSavedException(requestId, (cause ?: this).withAppError())
    else -> this
}

// Причина внутри исключения SDK не проходит маппинг toResponse(): «нет сети» распознаём здесь.
private fun Throwable.withAppError(): Throwable = sdkAppError()?.let { AppException(it, this) } ?: this
