package ru.alarmtrade.specmp.feature.communitymaps.data.mapper

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequest
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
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
    createdAt = createDate.toInstant(TimeZone.UTC),
    photos = files.values.sortedBy { it.order }.map {
        MapRequestPhoto(id = it.id, url = it.fileUrl.ifBlank { null }, caption = it.description.ifBlank { null })
    },
)

internal fun UserManualRequestStatus.toDomain(): MapRequestStatus = when (this) {
    UserManualRequestStatus.EDITING -> MapRequestStatus.DRAFT
    UserManualRequestStatus.SENT, UserManualRequestStatus.REVIEW -> MapRequestStatus.REVIEW
    UserManualRequestStatus.REVISION -> MapRequestStatus.REVISION
    UserManualRequestStatus.APPROVED -> MapRequestStatus.PUBLISHED
    UserManualRequestStatus.REVIEW_FAILED -> MapRequestStatus.REJECTED
    UserManualRequestStatus.UNKNOWN -> MapRequestStatus.UNKNOWN
}
