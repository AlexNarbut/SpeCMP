package ru.alarmtrade.specmp.feature.communitymaps.gallery

import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.datetime.Instant
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapFile
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapVehicle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CarCommunityMapsScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsBody
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.MapsList
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.MapsVehicle
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

/**
 * Галерея состояний читателя народных карт: `./gradlew :feature:community-maps:jvmTest --tests '*Gallery*'` →
 * `build/state-gallery/community-maps`. Вкладка «Карты» — содержимое без хоста вкладок (хост — `MapRequestsGallery`).
 */
class CommunityMapsGallery {

    private val out = File("build/state-gallery/community-maps")

    private val car = CarSummary(42, "Kia", "Sportage V", "2.0 MPI AT", 2021..2024, "2154", null)
    private val selected = MapsVehicle.Selected(42, "Kia Sportage V", car)
    private val maps = listOf(
        map(1, "Сигнализация с автозапуском: CAN по OBD, обход штатный", 4),
        map(2, "Разборка панели и точка массы под рулём", 3),
        map(3, "Концевик капота: куда ставить", 2),
        map(4, "Где искать метку иммобилайзера", 4),
    ).toImmutableList()

    private val mapsActions = CommunityMapsActions({}, {}, {}, {}, {}, {}, {}, {})
    private val mapActions = CommunityMapActions({}, {}, {}, {}, {}, {})

    private fun map(id: Int, title: String, photos: Int) = CommunityMap(
        id = id,
        title = title,
        description = "Всё подключение — под панелью слева от рулевой колонки. CAN берём на разъёме OBD, обход " +
            "иммобилайзера штатный по CAN, метку не трогаем.",
        createdAt = Instant.parse("2026-10-26T10:00:00Z"),
        vehicle = CommunityMapVehicle("Kia", "Sportage V", "2.0 MPI AT · ключ-кнопка", null),
        photos = (1..photos).map {
            CommunityMapPhoto(id * 10 + it, "https://x/$it.jpg", "Снимаем нижнюю панель слева")
        },
        files = if (id == 1) {
            listOf(CommunityMapFile(9, "https://x/obd.pdf", "obd.pdf", "Распиновка разъёма OBD", "pdf"))
        } else {
            emptyList()
        },
    )

    private fun tab(name: String, state: CommunityMapsState) = StateGallery.render(out, name) {
        CmpScaffold { padding ->
            CommunityMapsBody(state = state, actions = mapsActions, showVehicle = true, contentPadding = padding)
        }
    }

    private fun car(name: String, list: MapsList) = StateGallery.render(out, name) {
        CarCommunityMapsScreen(
            state = CommunityMapsState(vehicle = MapsVehicle.Selected(42, "Kia Sportage V", null), list = list),
            carTitle = "Kia Sportage V",
            actions = mapsActions,
            snackbar = CmpSnackbarHostState(),
            onBack = {},
        )
    }

    @Test
    fun `01 tab list`() = tab("01-tab-list", CommunityMapsState(selected, MapsList(LCEState.Content(maps))))

    @Test
    fun `02 tab no vehicle`() = tab("02-tab-no-vehicle", CommunityMapsState(MapsVehicle.None))

    @Test
    fun `03 tab loading`() = tab("03-tab-loading", CommunityMapsState(selected, MapsList(LCEState.Loading)))

    @Test
    fun `04 tab empty`() =
        tab("04-tab-empty", CommunityMapsState(selected, MapsList(LCEState.Content(persistentListOf()))))

    @Test
    fun `05 tab error`() = tab(
        "05-tab-error",
        CommunityMapsState(selected, MapsList(LCEState.Error(CommunityMapsError.Common(ApiError.NoConnection)))),
    )

    @Test
    fun `06 car all maps loading more`() =
        car("06-car-more", MapsList(LCEState.Content(maps), hasMore = true, loadingMore = true))

    @Test
    fun `07 car all maps more error`() = car(
        "07-car-more-error",
        MapsList(LCEState.Content(maps), hasMore = true, moreError = CommunityMapsError.Unknown),
    )

    @Test
    fun `10 map`() = StateGallery.render(out, "10-map") {
        CommunityMapScreen(state = CommunityMapState(map = LCEState.Content(maps.first())), actions = mapActions)
    }

    @Test
    fun `11 map error`() = StateGallery.render(out, "11-map-error") {
        CommunityMapScreen(
            state = CommunityMapState(map = LCEState.Error(CommunityMapsError.Common(ApiError.ServerError))),
            actions = mapActions,
        )
    }
}
