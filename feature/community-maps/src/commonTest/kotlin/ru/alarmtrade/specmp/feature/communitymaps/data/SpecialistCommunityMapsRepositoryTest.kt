package ru.alarmtrade.specmp.feature.communitymaps.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.common.core.exceptions.NetworkIsNotAvailableException
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.userManuals.UserManual
import ru.alarmtrade.specialist.domain.userManuals.UserManualFile
import ru.alarmtrade.specialist.domain.userManuals.UserManualsPage
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.appError
import ru.alarmtrade.specmp.feature.communitymaps.data.repository.SpecialistCommunityMapsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapsPage

class SpecialistCommunityMapsRepositoryTest {

    private val source = FakeCommunityMapsDataSource()
    private val repository = SpecialistCommunityMapsRepository(source)

    @Test
    fun firstPageGoesForEquipmentAndKeepsHasMore() = runTest {
        source.firstPage = SpecialistResponse.Success(UserManualsPage(listOf(sdkManual(7)), hasMore = true))

        val page = assertIs<Response.Success<CommunityMapsPage>>(repository.loadFirstPage(42)).value

        assertEquals(listOf(42), source.firstPageRequests)
        assertEquals(listOf(7), page.items.map { it.id })
        assertEquals(true, page.hasMore)
    }

    @Test
    fun nextPageGoesForEquipment() = runTest {
        source.nextPage = SpecialistResponse.Success(UserManualsPage(listOf(sdkManual(8), sdkManual(9)), false))

        val page = assertIs<Response.Success<CommunityMapsPage>>(repository.loadNextPage(42)).value

        assertEquals(listOf(42), source.nextPageRequests)
        assertEquals(listOf(8, 9), page.items.map { it.id })
        assertEquals(false, page.hasMore)
    }

    @Test
    fun networkFailureIsCommonError() = runTest {
        source.firstPage = SpecialistResponse.Error.Network(NetworkIsNotAvailableException())

        val error = assertIs<Response.Error>(repository.loadFirstPage(1))

        assertEquals(ApiError.NoConnection, error.exception.appError)
    }

    @Test
    fun mapSplitsImagesAndFilesByExtensionInServerOrder() = runTest {
        source.manual = SpecialistResponse.Success(
            sdkManual(
                id = 5,
                files = listOf(
                    sdkFile(3, order = 3, name = "scheme.PDF", url = "https://x/f/3"),
                    sdkFile(2, order = 2, name = "", url = "https://x/f/2.png?size=big", description = "Разъём"),
                    sdkFile(1, order = 1, name = "panel.jpeg", url = "https://x/f/1"),
                    sdkFile(4, order = 4, name = "notes", url = "https://x/f/4"),
                    sdkFile(5, order = 5, name = "lost.jpg", url = ""),
                ),
            ),
        )

        val map = assertIs<Response.Success<CommunityMap>>(repository.map(5)).value

        assertEquals(listOf(5), source.manualRequests)
        assertEquals(listOf(1, 2), map.photos.map { it.id })
        assertNull(map.photos.first().caption)
        assertEquals("Разъём", map.photos[1].caption)
        assertEquals(listOf(3, 4), map.files.map { it.id })
        assertEquals("pdf", map.files.first().extension)
        assertNull(map.files[1].extension)
    }

    @Test
    fun serverDateIsUtcAndBlankFieldsAreNull() = runTest {
        source.manual = SpecialistResponse.Success(sdkManual(6, description = " ", equipment = "", image = ""))

        val map = assertIs<Response.Success<CommunityMap>>(repository.map(6)).value

        assertEquals(Instant.parse("2026-10-26T14:05:00Z"), map.createdAt)
        assertNull(map.description)
        assertNull(map.vehicle.equipment)
        assertNull(map.vehicle.imageUrl)
        assertEquals("Kia", map.vehicle.brand)
    }

    private fun sdkManual(
        id: Int,
        files: List<UserManualFile> = emptyList(),
        description: String = "Описание",
        equipment: String = "2.0 MPI AT",
        image: String = "https://x/car.jpg",
    ) = UserManual(
        id = id,
        vehicleBrand = "Kia",
        vehicleModel = "Sportage",
        vehicleEquipment = equipment,
        vehicleImageUrl = image,
        title = "Карта $id",
        description = description,
        createDate = LocalDateTime(2026, 10, 26, 14, 5),
        files = files,
    )

    private fun sdkFile(id: Int, order: Int, name: String, url: String, description: String = "") =
        UserManualFile(id = id, manualId = 5, order = order, description = description, fileName = name, fileUrl = url)
}
