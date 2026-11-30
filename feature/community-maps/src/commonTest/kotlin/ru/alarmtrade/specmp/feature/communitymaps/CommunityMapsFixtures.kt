package ru.alarmtrade.specmp.feature.communitymaps

import kotlinx.datetime.Instant
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapVehicle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapsPage
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestContact
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestVehicle
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

internal fun communityMap(id: Int, photos: Int = 1) = CommunityMap(
    id = id,
    title = "Карта $id",
    description = "Описание $id",
    createdAt = Instant.parse("2026-10-26T10:00:00Z"),
    vehicle = CommunityMapVehicle("Kia", "Sportage", "2.0 MPI AT", null),
    photos = (1..photos).map { CommunityMapPhoto(id * 100 + it, "https://x/$id-$it.jpg", "Фото $it") },
    files = emptyList(),
)

internal fun page(vararg ids: Int, hasMore: Boolean) = CommunityMapsPage(ids.map { communityMap(it) }, hasMore)

internal val sportage = CarSummary(
    id = 42,
    brand = "Kia",
    model = "Sportage V",
    name = "2.0 MPI AT",
    years = 2021..2024,
    canCode = "2154",
    imageUrl = "https://x/car.jpg",
)

/** [day] — день ноября 2026: чем больше, тем новее. */
internal fun mapRequest(id: Int, status: MapRequestStatus, day: Int = 1, photos: Int = 0) = MapRequest(
    id = id,
    status = status,
    moderatorComment = null,
    title = "Заявка $id",
    description = "Описание $id",
    vehicle = MapRequestVehicle("Kia", "Sportage", 2024, null),
    contact = MapRequestContact("Иван", "+79001234567"),
    createdAt = Instant.parse("2026-11-${day.toString().padStart(2, '0')}T10:00:00Z"),
    photos = (1..photos).map { MapRequestPhoto(id * 100 + it, "https://x/$id-$it.jpg", "Фото $it") },
)

/** Заявка, какой её вернёт сервер после сохранения черновика. */
internal fun MapRequestDraft.toRequest(id: Int, status: MapRequestStatus = MapRequestStatus.DRAFT) = MapRequest(
    id = id,
    status = status,
    moderatorComment = null,
    title = title.ifBlank { null },
    description = description.ifBlank { null },
    vehicle = MapRequestVehicle(brand.ifBlank { null }, model.ifBlank { null }, year, code),
    contact = MapRequestContact(name.ifBlank { null }, phoneDigits.ifEmpty { null }?.let { "+$it" }),
    createdAt = Instant.parse("2026-11-28T10:00:00Z"),
    photos = photos,
)
