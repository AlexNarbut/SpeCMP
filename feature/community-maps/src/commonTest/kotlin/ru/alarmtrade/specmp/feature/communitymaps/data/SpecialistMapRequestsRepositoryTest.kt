package ru.alarmtrade.specmp.feature.communitymaps.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.common.core.exceptions.NetworkIsNotAvailableException
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequest
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestDraftNotSavedException
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestErrorCode
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestField
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestFieldError
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestFile
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestLimits
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestNotEditableException
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestStatus
import ru.alarmtrade.specialist.domain.userManuals.request.UserManualRequestValidationException
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.appError
import ru.alarmtrade.specmp.feature.communitymaps.data.mapper.toDomain
import ru.alarmtrade.specmp.feature.communitymaps.data.repository.SpecialistMapRequestsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestContact
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestErrorCode
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestFieldError
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestInvalidException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestLimits
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestNotEditableException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestNotSavedException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoFile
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
                contact = MapRequestContact("Сергей", "+79123456780"),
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

    @Test
    fun draftGoesToSdkTrimmedWithPhoneInE164AndCaptionsInOrder() = runTest {
        source.saveResponse = SpecialistResponse.Success(sdkRequest(id = 7))
        val draft = MapRequestDraft(
            id = null,
            title = " Kia ",
            description = "CAN",
            brand = "Kia",
            model = "Sportage",
            year = 2024,
            code = "",
            name = "Иван",
            phoneDigits = "79001234567",
            photos = listOf(MapRequestPhoto(2, "https://x/2.jpg", "Разъём"), MapRequestPhoto(1, null, null)),
        )

        assertIs<Response.Success<MapRequest>>(repository.saveDraft(draft))

        val sent = source.savedDrafts.single()
        assertNull(sent.id)
        assertEquals("Kia", sent.title)
        assertNull(sent.vehicleCode)
        assertEquals("+79001234567", sent.phone)
        assertEquals(listOf(2 to "Разъём", 1 to ""), sent.files.map { it.id to it.description })
    }

    @Test
    fun emptyPhoneStaysEmpty() = runTest {
        source.saveResponse = SpecialistResponse.Success(sdkRequest(id = 7))

        repository.saveDraft(validDraft().copy(phoneDigits = ""))

        assertEquals("", source.savedDrafts.single().phone)
    }

    @Test
    fun sdkDraftFailuresBecomeFeatureFailures() = runTest {
        source.saveResponse = SpecialistResponse.Error.General(
            UserManualRequestDraftNotSavedException(42, NetworkIsNotAvailableException()),
        )
        val notSaved = assertIs<MapRequestNotSavedException>(
            assertIs<Response.Error>(repository.saveDraft(validDraft())).exception,
        )
        assertEquals(42, notSaved.requestId)
        assertEquals(ApiError.NoConnection, notSaved.cause?.appError)

        source.submitResponse = SpecialistResponse.Error.General(
            UserManualRequestNotEditableException(UserManualRequestStatus.SENT),
        )
        val notEditable = assertIs<MapRequestNotEditableException>(
            assertIs<Response.Error>(repository.submit(7)).exception,
        )
        assertEquals(MapRequestStatus.REVIEW, notEditable.status)

        source.submitResponse = SpecialistResponse.Error.General(
            UserManualRequestValidationException(
                listOf(
                    UserManualRequestFieldError(UserManualRequestField.FILES, UserManualRequestErrorCode.EMPTY),
                    UserManualRequestFieldError(
                        UserManualRequestField.FILE_DESCRIPTION,
                        UserManualRequestErrorCode.EMPTY,
                        fileId = 3,
                    ),
                ),
            ),
        )
        val invalid = assertIs<MapRequestInvalidException>(assertIs<Response.Error>(repository.submit(7)).exception)
        assertEquals(
            listOf(
                MapRequestFieldError(MapRequestField.PHOTOS, MapRequestErrorCode.EMPTY),
                MapRequestFieldError(MapRequestField.PHOTO, MapRequestErrorCode.EMPTY, photoId = 3),
            ),
            invalid.errors,
        )
    }

    @Test
    fun validationUsesSdkRulesAndPhoneMask() = runTest {
        val valid = validDraft()
        assertEquals(
            emptyList(),
            assertIs<Response.Success<List<MapRequestFieldError>>>(repository.validate(valid)).value,
        )

        val errors = assertIs<Response.Success<List<MapRequestFieldError>>>(
            repository.validate(
                valid.copy(title = "", year = 1900, code = "12G4", phoneDigits = "7900", photos = emptyList()),
            ),
        ).value

        assertEquals(
            setOf(
                MapRequestFieldError(MapRequestField.TITLE, MapRequestErrorCode.EMPTY),
                MapRequestFieldError(MapRequestField.YEAR, MapRequestErrorCode.OUT_OF_RANGE),
                MapRequestFieldError(MapRequestField.CODE, MapRequestErrorCode.INVALID_FORMAT),
                MapRequestFieldError(MapRequestField.PHONE, MapRequestErrorCode.INVALID_FORMAT),
                MapRequestFieldError(MapRequestField.PHOTOS, MapRequestErrorCode.EMPTY),
            ),
            errors.toSet(),
        )
    }

    @Test
    fun photoWithoutFileOrCaptionIsInvalid() = runTest {
        val errors = assertIs<Response.Success<List<MapRequestFieldError>>>(
            repository.validate(validDraft().copy(photos = listOf(MapRequestPhoto(5, null, null)))),
        ).value

        assertEquals(
            setOf(
                MapRequestFieldError(MapRequestField.PHOTO, MapRequestErrorCode.EMPTY, photoId = 5),
                MapRequestFieldError(MapRequestField.PHOTO, MapRequestErrorCode.NOT_UPLOADED, photoId = 5),
            ),
            errors.toSet(),
        )
    }

    @Test
    fun photoRecordIsCreatedWithoutIdAndTrimmedCaption() = runTest {
        source.fileResponse = SpecialistResponse.Success(sdkFile(31, order = 2, url = "", caption = "Разъём"))

        val photo = repository.savePhotoInfo(7, photoFile(fileId = null, caption = "  Разъём "))

        assertEquals(MapRequestPhoto(31, null, "Разъём"), assertIs<Response.Success<MapRequestPhoto>>(photo).value)
        val info = source.fileInfos.single()
        assertEquals(listOf<Any?>(null, 7, 2, "Разъём"), listOf(info.id, info.request, info.order, info.description))
    }

    @Test
    fun photoFileIsUploadedIntoItsRecordAndFailuresStayErrors() = runTest {
        source.fileResponse = SpecialistResponse.Success(sdkFile(31, order = 2, url = "https://x/31.jpg"))
        val bytes = byteArrayOf(1, 2, 3)

        val photo = repository.uploadPhoto(7, 31, photoFile(fileId = 31, caption = "", bytes = bytes))

        assertEquals("https://x/31.jpg", assertIs<Response.Success<MapRequestPhoto>>(photo).value.url)
        val upload = source.fileUploads.single()
        assertEquals(
            listOf<Any?>(31, 7, 2, "IMG_1.jpg", ""),
            listOf(upload.id, upload.request, upload.order, upload.fileName, upload.description),
        )
        assertTrue(upload.data.contentEquals(bytes))

        source.fileResponse = SpecialistResponse.Error.Network(NetworkIsNotAvailableException())
        val failed = assertIs<Response.Error>(repository.uploadPhoto(7, 31, photoFile(fileId = 31, caption = "")))
        assertEquals(ApiError.NoConnection, failed.exception.appError)
    }

    @Test
    fun photoIsDeletedByItsRecord() = runTest {
        source.deleteResponse = SpecialistResponse.Success(31)

        assertIs<Response.Success<Unit>>(repository.deletePhoto(31))
        assertEquals(listOf(31), source.deletedFiles)
    }

    @Test
    fun limitsMatchSdk() {
        assertEquals(UserManualRequestLimits.TITLE_MAX_LENGTH, MapRequestLimits.TITLE_MAX_LENGTH)
        assertEquals(UserManualRequestLimits.DESCRIPTION_MAX_LENGTH, MapRequestLimits.DESCRIPTION_MAX_LENGTH)
        assertEquals(UserManualRequestLimits.VEHICLE_TEXT_MAX_LENGTH, MapRequestLimits.VEHICLE_TEXT_MAX_LENGTH)
        assertEquals(UserManualRequestLimits.VEHICLE_YEAR_MIN, MapRequestLimits.YEAR_MIN)
        assertEquals(UserManualRequestLimits.VEHICLE_YEAR_MAX, MapRequestLimits.YEAR_MAX)
        assertEquals(UserManualRequestLimits.VEHICLE_CODE_LENGTH, MapRequestLimits.CODE_LENGTH)
        assertEquals(UserManualRequestLimits.USER_NAME_MAX_LENGTH, MapRequestLimits.NAME_MAX_LENGTH)
        assertEquals(UserManualRequestLimits.FILES_MAX_COUNT, MapRequestLimits.PHOTOS_MAX_COUNT)
        assertEquals(UserManualRequestLimits.FILE_DESCRIPTION_MAX_LENGTH, MapRequestLimits.PHOTO_CAPTION_MAX_LENGTH)
    }

    @Test
    fun requestReadsContactAndLoadedListFollowsSdk() = runTest {
        source.request = SpecialistResponse.Success(sdkRequest(id = 7))
        source.requests = SpecialistResponse.Success(listOf(sdkRequest(id = 7), sdkRequest(id = 8)))

        val request = assertIs<Response.Success<MapRequest>>(repository.request(7)).value
        assertEquals(MapRequestContact("Сергей", "+79123456780"), request.contact)
        val cached = assertIs<Response.Success<List<MapRequest>>>(repository.requests().first()).value
        assertEquals(listOf(7, 8), cached.map { it.id })
    }

    private fun validDraft() = MapRequestDraft(
        id = 7,
        title = "Kia Sportage 2024",
        description = "CAN по OBD",
        brand = "Kia",
        model = "Sportage",
        year = 2024,
        code = "1A2F",
        name = "Иван",
        phoneDigits = "79001234567",
        photos = listOf(MapRequestPhoto(1, "https://x/1.jpg", "Разъём")),
    )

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

    private fun photoFile(fileId: Int?, caption: String, bytes: ByteArray = byteArrayOf(1)) =
        MapRequestPhotoFile(fileId = fileId, order = 2, caption = caption, fileName = "IMG_1.jpg", bytes = bytes)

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
