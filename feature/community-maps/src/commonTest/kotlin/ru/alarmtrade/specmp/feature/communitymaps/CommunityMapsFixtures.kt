package ru.alarmtrade.specmp.feature.communitymaps

import kotlinx.datetime.Instant
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapVehicle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapsPage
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
