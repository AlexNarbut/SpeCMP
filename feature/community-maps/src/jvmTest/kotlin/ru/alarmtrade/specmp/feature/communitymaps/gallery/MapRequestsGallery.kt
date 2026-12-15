package ru.alarmtrade.specmp.feature.communitymaps.gallery

import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.Instant
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapVehicle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestContact
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestVehicle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.CommunityMapsTab
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.MapsList
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.MapsVehicle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.groupRequests
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.section.CommunityMapsSectionScreen
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

/**
 * Раздел «Народные карты» с вкладками и «Мои заявки»: `./gradlew :feature:community-maps:jvmTest --tests '*Gallery*'`
 * → `build/state-gallery/community-maps`.
 */
class MapRequestsGallery {

    private val out = File("build/state-gallery/community-maps")

    private val mapsActions = CommunityMapsActions({}, {}, {}, {}, {}, {}, {}, {})
    private val withForm = MapRequestsActions(onRetry = {}, onRefresh = {}, onCreate = {}, onOpen = {})
    private val withoutForm = MapRequestsActions(onRetry = {}, onRefresh = {}, onCreate = null, onOpen = null)

    private val car = CarSummary(42, "Kia", "Sportage V", "2.0 MPI AT", 2021..2024, "2154", null)
    private val maps = CommunityMapsState(
        vehicle = MapsVehicle.Selected(42, "Kia Sportage V", car),
        list = MapsList(
            LCEState.Content(
                listOf(
                    CommunityMap(
                        id = 1,
                        title = "Сигнализация с автозапуском: CAN по OBD, обход штатный",
                        description = "Всё подключение — под панелью слева от рулевой колонки.",
                        createdAt = Instant.parse("2026-10-26T10:00:00Z"),
                        vehicle = CommunityMapVehicle("Kia", "Sportage V", null, null),
                        photos = listOf(CommunityMapPhoto(1, "https://x/1.jpg", null)),
                        files = emptyList(),
                    ),
                ).toImmutableList(),
            ),
        ),
    )

    private val requests = listOf(
        request(
            1287,
            MapRequestStatus.DRAFT,
            "2026-11-26T11:05:00Z",
            "Kia Sportage 2024 — CAN по OBD и штатный обход",
            MapRequestVehicle("Kia", "Sportage", 2024, "2041"),
            photos = 3,
        ),
        request(
            1279,
            MapRequestStatus.REVISION,
            "2026-11-24T15:40:00Z",
            "Hyundai Creta 2022 — замки по CAN, багажник проводом",
            MapRequestVehicle("Hyundai", "Creta", 2022, "1186"),
            photos = 4,
            comment = "Фото 3 размытое, разъём не читается. Переснимите его и добавьте фото, куда подключена масса.",
        ),
        request(
            1265,
            MapRequestStatus.REVIEW,
            "2026-11-20T07:12:00Z",
            "Toyota Camry XV70 — автозапуск без обходчика",
            MapRequestVehicle("Toyota", "Camry", 2021, "3107"),
            photos = 5,
        ),
        request(
            1240,
            MapRequestStatus.PUBLISHED,
            "2026-11-12T13:30:00Z",
            "Lada Vesta 2023 — сигнализация с автозапуском",
            MapRequestVehicle("Lada", "Vesta", 2023, "0712"),
            photos = 6,
        ),
        request(
            1198,
            MapRequestStatus.REJECTED,
            "2026-11-02T06:05:00Z",
            "Haval Jolion 2022 — точки CAN",
            MapRequestVehicle("Haval", "Jolion", 2022, "2210"),
            photos = 2,
            comment = "Такая карта уже опубликована для этого авто. Если нашли новые точки подключения, создайте " +
                "заявку и опишите только их.",
        ),
        request(
            1150,
            MapRequestStatus.UNKNOWN,
            "2026-10-15T10:20:00Z",
            null,
            MapRequestVehicle(null, null, null, null),
            photos = 0,
        ),
    )

    @Suppress("LongParameterList") // фабрика тестовой заявки
    private fun request(
        id: Int,
        status: MapRequestStatus,
        at: String,
        title: String?,
        vehicle: MapRequestVehicle,
        photos: Int,
        comment: String? = null,
    ) = MapRequest(
        id = id,
        status = status,
        moderatorComment = comment,
        title = title,
        description = if (title == null) {
            null
        } else {
            "CAN брал на разъёме OBD, обход иммобилайзера — штатный по CAN, метку не трогал. Массу посадил на болт " +
                "кузова за левой стойкой."
        },
        vehicle = vehicle,
        contact = MapRequestContact("Алексей", "+79001234567"),
        createdAt = Instant.parse(at),
        photos = (1..photos).map { MapRequestPhoto(id * 10 + it, "https://x/$it.jpg", null) },
    )

    private val content = LCEState.Content<_, CommunityMapsError>(groupRequests(requests))

    private fun section(
        name: String,
        state: MapRequestsState,
        tab: CommunityMapsTab = CommunityMapsTab.REQUESTS,
        actions: MapRequestsActions = withForm,
    ) = StateGallery.render(out, name) {
        CommunityMapsSectionScreen(
            tab = tab,
            onTabSelect = {},
            maps = maps,
            mapsActions = mapsActions,
            requests = state,
            requestsActions = actions,
            snackbar = CmpSnackbarHostState(),
            onBack = {},
        )
    }

    @Test
    fun `20 requests list`() = section("20-requests-list", MapRequestsState(content))

    @Test
    fun `21 requests list without form`() =
        section("21-requests-no-form", MapRequestsState(content), actions = withoutForm)

    @Test
    fun `22 requests loading`() = section("22-requests-loading", MapRequestsState(LCEState.Loading))

    @Test
    fun `23 requests empty`() = section(
        "23-requests-empty",
        MapRequestsState(LCEState.Content(groupRequests(emptyList()))),
    )

    @Test
    fun `24 requests error`() = section(
        "24-requests-error",
        MapRequestsState(LCEState.Error(CommunityMapsError.Common(ApiError.NoConnection))),
    )

    @Test
    fun `25 requests offline`() = section(
        "25-requests-offline",
        MapRequestsState(content.copy(updateError = CommunityMapsError.Common(ApiError.NoConnection))),
    )

    @Test
    fun `26 requests refreshing`() =
        section("26-requests-refreshing", MapRequestsState(content.copy(isUpdating = true)))

    @Test
    fun `27 maps tab in section`() = section("27-section-maps", MapRequestsState(content), tab = CommunityMapsTab.MAPS)
}
