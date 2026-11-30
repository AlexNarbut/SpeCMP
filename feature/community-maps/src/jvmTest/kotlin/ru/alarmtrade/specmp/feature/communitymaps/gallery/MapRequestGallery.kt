package ru.alarmtrade.specmp.feature.communitymaps.gallery

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.Instant
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestContact
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestErrorCode
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestFieldError
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestVehicle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.FieldSource
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestForm
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestMode
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestSave
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestSubmit
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.FieldCallbacks
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.toFormPhoto

/** Форма заявки и просмотр: `./gradlew :feature:community-maps:jvmTest --tests '*Gallery*'` → `build/state-gallery`. */
@OptIn(ExperimentalFoundationApi::class)
class MapRequestGallery {

    private val out = File("build/state-gallery/community-maps")

    private val actions = MapRequestActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, NoPhotoActions)
    private val requesters = MapRequestField.entries.associateWith { BringIntoViewRequester() }
    private val fields = FieldCallbacks(onChange = { _, _ -> }, onBlur = {}, requester = { requesters.getValue(it) })
    private val edit = LCEState.Content<MapRequestMode, CommunityMapsError>(MapRequestMode.EDIT)
    private val savedAt = Instant.parse("2026-11-30T11:05:00Z")

    private val request = MapRequest(
        id = 1288,
        status = MapRequestStatus.DRAFT,
        moderatorComment = null,
        title = "Kia Sportage 2024 — CAN по OBD и штатный обход",
        description = "CAN брал на разъёме OBD, обход иммобилайзера — штатный по CAN, метку не трогал. Массу посадил " +
            "на болт кузова за левой стойкой.",
        vehicle = MapRequestVehicle("Kia", "Sportage V", 2024, "2041"),
        contact = MapRequestContact("Алексей Смирнов", "+79001234567"),
        createdAt = Instant.parse("2026-11-26T11:05:00Z"),
        photos = listOf(
            MapRequestPhoto(1, "https://x/1.jpg", "Разъём OBD под панелью слева"),
            MapRequestPhoto(2, "https://x/2.jpg", "Масса — болт за левой стойкой"),
            MapRequestPhoto(3, "https://x/3.jpg", null),
        ),
    )

    private val formPhotos = request.photos.map { it.toFormPhoto() }.toImmutableList()

    private val filledForm = MapRequestForm(
        title = request.title.orEmpty(),
        description = request.description.orEmpty(),
        brand = "Kia",
        model = "Sportage V",
        year = "2024",
        code = "2613",
        name = "Алексей Смирнов",
        phoneDigits = "79001234567",
        sources = persistentMapOf(
            MapRequestField.BRAND to FieldSource.CATALOG,
            MapRequestField.MODEL to FieldSource.CATALOG,
            MapRequestField.YEAR to FieldSource.CATALOG,
            MapRequestField.CODE to FieldSource.CATALOG,
            MapRequestField.NAME to FieldSource.PROFILE,
            MapRequestField.PHONE to FieldSource.PROFILE,
        ),
    )

    private fun render(name: String, state: MapRequestState) = StateGallery.render(out, name) {
        MapRequestScreen(state = state, actions = actions, fields = fields, snackbar = CmpSnackbarHostState())
    }

    @Test
    fun `30 request new empty`() = render("30-request-new-empty", MapRequestState(mode = edit))

    @Test
    fun `31 request filled with sources`() = render(
        "31-request-filled-sources",
        MapRequestState(
            mode = edit,
            requestId = request.id,
            request = request,
            photos = formPhotos,
            form = filledForm,
            save = MapRequestSave.Saved(savedAt),
        ),
    )

    @Test
    fun `32 request errors after submit attempt, not saved`() = render(
        "32-request-errors",
        MapRequestState(
            mode = edit,
            requestId = request.id,
            request = request.copy(photos = emptyList()),
            form = MapRequestForm(title = "Kia", year = "1890", code = "12", name = "Алексей", phoneDigits = "7900"),
            save = MapRequestSave.Failed(CommunityMapsError.Common(ApiError.NoConnection)),
            attempted = true,
            errors = listOf(
                MapRequestFieldError(MapRequestField.DESCRIPTION, MapRequestErrorCode.EMPTY),
                MapRequestFieldError(MapRequestField.BRAND, MapRequestErrorCode.EMPTY),
                MapRequestFieldError(MapRequestField.MODEL, MapRequestErrorCode.EMPTY),
                MapRequestFieldError(MapRequestField.YEAR, MapRequestErrorCode.OUT_OF_RANGE),
                MapRequestFieldError(MapRequestField.CODE, MapRequestErrorCode.INVALID_FORMAT),
                MapRequestFieldError(MapRequestField.PHONE, MapRequestErrorCode.INVALID_FORMAT),
                MapRequestFieldError(MapRequestField.PHOTOS, MapRequestErrorCode.EMPTY),
            ).toImmutableList(),
        ),
    )

    @Test
    fun `33 request saving`() = render(
        "33-request-saving",
        MapRequestState(
            mode = edit,
            requestId = request.id,
            request = request,
            photos = formPhotos,
            form = filledForm.copy(sources = persistentMapOf()),
            save = MapRequestSave.Pending,
            edited = persistentSetOf(MapRequestField.TITLE),
        ),
    )

    @Test
    fun `34 request revision with comment`() = render(
        "34-request-revision",
        MapRequestState(
            mode = edit,
            requestId = request.id,
            request = request.copy(
                status = MapRequestStatus.REVISION,
                moderatorComment = "Фото 3 размытое, разъём не читается. Переснимите его и добавьте подпись.",
            ),
            photos = formPhotos,
            form = filledForm.copy(sources = persistentMapOf()),
            save = MapRequestSave.Saved(at = null),
        ),
    )

    @Test
    fun `35 request view rejected with comment`() = render(
        "35-request-view-rejected",
        MapRequestState(
            mode = LCEState.Content(MapRequestMode.VIEW),
            requestId = request.id,
            request = request.copy(
                status = MapRequestStatus.REJECTED,
                moderatorComment = "Такая карта уже есть для этого авто.",
            ),
        ),
    )

    @Test
    fun `36 request view in review`() = render(
        "36-request-view-review",
        MapRequestState(
            mode = LCEState.Content(MapRequestMode.VIEW),
            requestId = request.id,
            request = request.copy(status = MapRequestStatus.REVIEW),
        ),
    )

    @Test
    fun `37 request loading`() = render("37-request-loading", MapRequestState(mode = LCEState.Loading, requestId = 7))

    @Test
    fun `38 request load error`() = render(
        "38-request-error",
        MapRequestState(mode = LCEState.Error(CommunityMapsError.Common(ApiError.NoConnection)), requestId = 7),
    )

    @Test
    fun `39 request confirm submit`() = render(
        "39-request-confirm",
        MapRequestState(
            mode = edit,
            requestId = request.id,
            request = request,
            photos = formPhotos,
            form = filledForm,
            save = MapRequestSave.Saved(savedAt),
            submit = MapRequestSubmit.CONFIRM,
        ),
    )

    @Test
    fun `40 request sending`() = render(
        "40-request-sending",
        MapRequestState(
            mode = edit,
            requestId = request.id,
            request = request,
            photos = formPhotos,
            form = filledForm.copy(sources = persistentMapOf()),
            save = MapRequestSave.Saved(savedAt),
            submit = MapRequestSubmit.SENDING,
        ),
    )
}
