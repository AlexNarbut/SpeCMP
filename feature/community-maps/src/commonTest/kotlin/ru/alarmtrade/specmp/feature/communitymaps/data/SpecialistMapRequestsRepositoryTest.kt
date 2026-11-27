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
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequest
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestFile
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestStatus
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.appError
import ru.alarmtrade.specmp.feature.communitymaps.data.mapper.toDomain
import ru.alarmtrade.specmp.feature.communitymaps.data.repository.SpecialistMapRequestsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestVehicle

class SpecialistMapRequestsRepositoryTest {

    private val source = FakeMapRequestsDataSource()
    private val repository = SpecialistMapRequestsRepository(source)

    @Test
    fun statusesMapToWhatInstallerSees() {
        val expected = mapOf(
            UserManualRequestStatus.EDITING to MapRequestStatus.DRAFT,
            UserManualRequestStatus.SENT to MapRequestStatus.REVIEW,
            UserManualRequestStatus.REVIEW to MapRequestStatus.REVIEW,
            UserManualRequestStatus.REVISION to MapRequestStatus.REVISION,
            UserManualRequestStatus.APPROVED to MapRequestStatus.PUBLISHED,
            UserManualRequestStatus.REVIEW_FAILED to MapRequestStatus.REJECTED,
            UserManualRequestStatus.UNKNOWN to MapRequestStatus.UNKNOWN,
        )

        assertEquals(UserManualRequestStatus.entries.toSet(), expected.keys)
        expected.forEach { (sdk, app) -> assertEquals(app, sdk.toDomain(), "$sdk") }
    }

    @Test
    fun onlyDraftAndRevisionNeedAction() {
        assertEquals(
            setOf(MapRequestStatus.DRAFT, MapRequestStatus.REVISION),
            MapRequestStatus.entries.filter { it.needsAction }.toSet(),
        )
    }

    @Test
    fun allRequestsAreMappedWithPhotosInServerOrderAndUtcDate() = runTest {
        source.requests = SpecialistResponse.Success(
            listOf(
                sdkRequest(
                    id = 1287,
                    status = UserManualRequestStatus.REVISION,
                    comment = "Переснимите разъём",
                    files = listOf(sdkFile(11, order = 2, url = "https://x/b.jpg"), sdkFile(10, order = 1)),
                ),
            ),
        )

        val requests = assertIs<Response.Success<List<MapRequest>>>(repository.allRequests()).value

        assertEquals(1, source.calls)
        assertEquals(
            MapRequest(
                id = 1287,
                status = MapRequestStatus.REVISION,
                moderatorComment = "Переснимите разъём",
                title = "Kia Sportage 2024",
                description = "CAN по OBD",
                vehicle = MapRequestVehicle("Kia", "Sportage", 2024, "2041"),
                createdAt = Instant.parse("2026-11-26T14:05:00Z"),
                photos = listOf(
                    MapRequestPhoto(10, "https://x/10.jpg", "Фото 10"),
                    MapRequestPhoto(11, "https://x/b.jpg", "Фото 11"),
                ),
            ),
            requests.single(),
        )
    }

    @Test
    fun blankServerStringsBecomeNull() = runTest {
        source.requests = SpecialistResponse.Success(
            listOf(
                sdkRequest(
                    id = 1,
                    title = " ",
                    description = "",
                    brand = "",
                    model = "",
                    year = null,
                    code = "",
                    files = listOf(sdkFile(5, order = 1, url = "", caption = "")),
                ),
            ),
        )

        val request = assertIs<Response.Success<List<MapRequest>>>(repository.allRequests()).value.single()

        assertNull(request.title)
        assertNull(request.description)
        assertNull(request.moderatorComment)
        assertEquals(MapRequestVehicle(null, null, null, null), request.vehicle)
        assertEquals(listOf(MapRequestPhoto(5, null, null)), request.photos)
    }

    @Test
    fun networkFailureIsCommonError() = runTest {
        source.requests = SpecialistResponse.Error.Network(NetworkIsNotAvailableException())

        val error = assertIs<Response.Error>(repository.allRequests())

        assertEquals(ApiError.NoConnection, error.exception.appError)
    }

    @Suppress("LongParameterList") // фабрика тестовой заявки: всё по умолчанию
    private fun sdkRequest(
        id: Int,
        status: UserManualRequestStatus = UserManualRequestStatus.EDITING,
        comment: String = "",
        title: String = "Kia Sportage 2024",
        description: String = "CAN по OBD",
        brand: String = "Kia",
        model: String = "Sportage",
        year: Int? = 2024,
        code: String? = "2041",
        files: List<UserManualRequestFile> = emptyList(),
    ) = UserManualRequest(
        id = id,
        status = status,
        statusComment = comment,
        ownerName = "Сергей",
        ownerPhone = "+79123456780",
        vehicleBrand = brand,
        vehicleModel = model,
        vehicleYear = year,
        vehicleCode = code,
        title = title,
        description = description,
        createDate = LocalDateTime(2026, 11, 26, 14, 5),
        files = files.associateBy { it.id },
    )

    private fun sdkFile(id: Int, order: Int, url: String = "https://x/$id.jpg", caption: String = "Фото $id") =
        UserManualRequestFile(
            id = id,
            requestId = 1,
            order = order,
            description = caption,
            fileName = "$id.jpg",
            fileUrl = url,
        )
}
