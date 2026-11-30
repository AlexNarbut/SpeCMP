package ru.alarmtrade.specmp.feature.communitymaps.presentation.model

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_brand
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_code
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_description
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_model
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_name
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_phone
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_photo_caption
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_photo_file
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_photos_empty
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_photos_many
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_photos_uploading
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_title
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_too_long
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_year
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_status_published
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_status_rejected
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_status_review
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_status_unknown
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestErrorCode
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestLimits
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.PhotosProblem
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.photosProblem

/** Текст ошибки поля формы: «слишком длинно» — с реальным лимитом поля, остальное — по полю. */
@Composable
internal fun MapRequestErrorCode.text(field: MapRequestField): String = when {
    this == MapRequestErrorCode.TOO_LONG && field.maxLength != null ->
        stringResource(Strings.string.communitymaps_request_error_too_long, field.maxLength ?: 0)

    else -> when (field) {
        MapRequestField.TITLE -> stringResource(Strings.string.communitymaps_request_error_title)

        MapRequestField.DESCRIPTION -> stringResource(Strings.string.communitymaps_request_error_description)

        MapRequestField.BRAND -> stringResource(Strings.string.communitymaps_request_error_brand)

        MapRequestField.MODEL -> stringResource(Strings.string.communitymaps_request_error_model)

        MapRequestField.YEAR -> stringResource(
            Strings.string.communitymaps_request_error_year,
            MapRequestLimits.YEAR_MIN,
            MapRequestLimits.YEAR_MAX,
        )

        MapRequestField.CODE -> stringResource(Strings.string.communitymaps_request_error_code)

        MapRequestField.NAME -> stringResource(Strings.string.communitymaps_request_error_name)

        MapRequestField.PHONE -> stringResource(Strings.string.communitymaps_request_error_phone)

        MapRequestField.PHOTOS, MapRequestField.PHOTO -> photosProblem(this, field).text()
    }
}

@Composable
internal fun PhotosProblem.text(): String = when (this) {
    PhotosProblem.EMPTY -> stringResource(Strings.string.communitymaps_request_error_photos_empty)

    PhotosProblem.TOO_MANY ->
        stringResource(Strings.string.communitymaps_request_error_photos_many, MapRequestLimits.PHOTOS_MAX_COUNT)

    PhotosProblem.UPLOADING -> stringResource(Strings.string.communitymaps_request_error_photos_uploading)

    PhotosProblem.NOT_UPLOADED -> stringResource(Strings.string.communitymaps_request_error_photo_file)

    PhotosProblem.NO_CAPTION -> stringResource(Strings.string.communitymaps_request_error_photo_caption)
}

private val MapRequestField.maxLength: Int?
    get() = when (this) {
        MapRequestField.TITLE -> MapRequestLimits.TITLE_MAX_LENGTH

        MapRequestField.DESCRIPTION -> MapRequestLimits.DESCRIPTION_MAX_LENGTH

        MapRequestField.BRAND, MapRequestField.MODEL -> MapRequestLimits.VEHICLE_TEXT_MAX_LENGTH

        MapRequestField.NAME -> MapRequestLimits.NAME_MAX_LENGTH

        MapRequestField.YEAR, MapRequestField.CODE, MapRequestField.PHONE, MapRequestField.PHOTOS,
        MapRequestField.PHOTO,
        -> null
    }

/** Пояснение к статусу в режиме просмотра; у черновика и доработки его нет (они открываются формой). */
@Composable
internal fun MapRequestStatus.note(): String? = when (this) {
    MapRequestStatus.REVIEW -> stringResource(Strings.string.communitymaps_request_msg_status_review)
    MapRequestStatus.PUBLISHED -> stringResource(Strings.string.communitymaps_request_msg_status_published)
    MapRequestStatus.REJECTED -> stringResource(Strings.string.communitymaps_request_msg_status_rejected)
    MapRequestStatus.UNKNOWN -> stringResource(Strings.string.communitymaps_request_msg_status_unknown)
    MapRequestStatus.DRAFT, MapRequestStatus.REVISION -> null
}
