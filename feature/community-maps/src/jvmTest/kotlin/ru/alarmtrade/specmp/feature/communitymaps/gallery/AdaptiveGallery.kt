package ru.alarmtrade.specmp.feature.communitymaps.gallery

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_section_msg_pick_map
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_section_msg_pick_request
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.feature.communitymaps.communityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.mapRequest
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.DetailPlaceholder
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.ListDetailPanes
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.isSplit
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.CommunityMapsTab
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CarCommunityMapsScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.MapsList
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.MapsVehicle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.FormPhoto
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestMode
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.EditablePhotos
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.FieldCallbacks
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.PhotoDragState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.withLoaded
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.groupRequests
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.section.CommunityMapsSectionScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.section.SectionDetail
import ru.alarmtrade.specmp.feature.communitymaps.sportage

/**
 * Этап 5 — широкое окно (список и карта или заявка рядом), перетаскивание фото:
 * `./gradlew :feature:community-maps:jvmTest --tests '*AdaptiveGallery*'` → `build/state-gallery/community-maps`.
 * На телефоне (412) — одна панель: список.
 */
@OptIn(ExperimentalFoundationApi::class)
class AdaptiveGallery {

    private val out = File("build/state-gallery/community-maps")

    private val mapsActions = CommunityMapsActions({}, {}, {}, {}, {}, {}, {}, {})
    private val mapActions = CommunityMapActions({}, {}, {}, {}, {}, {})
    private val requestsActions = MapRequestsActions(onRetry = {}, onRefresh = {}, onCreate = {}, onOpen = {})
    private val requestActions =
        MapRequestActions({}, {}, { _, _ -> }, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, NoPhotoActions)
    private val requesters = MapRequestField.entries.associateWith { BringIntoViewRequester() }
    private val fields = FieldCallbacks(onChange = { _, _ -> }, onBlur = {}, requester = { requesters.getValue(it) })

    private val maps = (1..4).map { communityMap(it, photos = it) }.toImmutableList()
    private val mapsState = CommunityMapsState(
        vehicle = MapsVehicle.Selected(42, "Kia Sportage V", sportage),
        list = MapsList(LCEState.Content(maps)),
    )
    private val requests = listOf(
        mapRequest(1287, MapRequestStatus.DRAFT, day = 26, photos = 3),
        mapRequest(1279, MapRequestStatus.REVISION, day = 24, photos = 2),
        mapRequest(1265, MapRequestStatus.REVIEW, day = 20, photos = 4),
        mapRequest(1240, MapRequestStatus.PUBLISHED, day = 12, photos = 1),
    )
    private val requestsState = MapRequestsState(LCEState.Content(groupRequests(requests)))
    private val form = MapRequestState(mode = LCEState.Content(MapRequestMode.EDIT)).withLoaded(requests.first())

    private fun split(name: String, list: @Composable () -> Unit, detail: @Composable () -> Unit) =
        StateGallery.render(out, name) {
            CmpAdaptiveBox(modifier = Modifier.fillMaxSize()) { window ->
                if (window.isSplit) ListDetailPanes(window = window, list = list, detail = detail) else list()
            }
        }

    @Composable
    private fun Section(tab: CommunityMapsTab, selected: SectionDetail?) {
        CommunityMapsSectionScreen(
            tab = tab,
            onTabSelect = {},
            maps = mapsState,
            mapsActions = mapsActions,
            requests = requestsState,
            requestsActions = requestsActions,
            snackbar = CmpSnackbarHostState(),
            onBack = {},
            listPane = true,
            selected = selected,
        )
    }

    @Test
    fun `70 wide requests with the form`() = split(
        "70-wide-requests-form",
        list = { Section(CommunityMapsTab.REQUESTS, SectionDetail.Request(1287)) },
        detail = {
            MapRequestScreen(
                state = form,
                actions = requestActions,
                fields = fields,
                snackbar = CmpSnackbarHostState(),
                inPane = true,
            )
        },
    )

    @Test
    fun `71 wide requests, nothing open`() = split(
        "71-wide-requests-empty",
        list = { Section(CommunityMapsTab.REQUESTS, null) },
        detail = {
            DetailPlaceholder(
                icon = CmpIcons.Description,
                text = stringResource(Strings.string.communitymaps_section_msg_pick_request),
            )
        },
    )

    @Test
    fun `72 wide request under review`() = split(
        "72-wide-request-view",
        list = { Section(CommunityMapsTab.REQUESTS, SectionDetail.Request(1265)) },
        detail = {
            MapRequestScreen(
                state = MapRequestState(mode = LCEState.Loading).withLoaded(requests[2]),
                actions = requestActions,
                fields = fields,
                snackbar = CmpSnackbarHostState(),
                inPane = true,
            )
        },
    )

    @Test
    fun `73 wide maps with a map`() = split(
        "73-wide-maps-map",
        list = { Section(CommunityMapsTab.MAPS, SectionDetail.Map(2)) },
        detail = {
            CommunityMapScreen(
                state = CommunityMapState(map = LCEState.Content<_, CommunityMapsError>(maps[1])),
                actions = mapActions,
                inPane = true,
            )
        },
    )

    @Test
    fun `74 wide car maps, nothing open`() = split(
        "74-wide-car-maps",
        list = {
            CarCommunityMapsScreen(
                state = mapsState.copy(vehicle = MapsVehicle.Selected(42, "Kia Sportage V", null)),
                carTitle = "Kia Sportage V",
                actions = mapsActions,
                snackbar = CmpSnackbarHostState(),
                onBack = {},
            )
        },
        detail = {
            DetailPlaceholder(
                icon = CmpIcons.Map,
                text = stringResource(Strings.string.communitymaps_section_msg_pick_map),
            )
        },
    )

    @Test
    fun `75 photo dragged over another`() {
        val photos = (0..4).map {
            FormPhoto(key = "file-$it", id = 700 + it, url = "https://x/$it.jpg", caption = "Фото ${it + 1}")
        }.toImmutableList()
        StateGallery.render(out, "75-photos-drag") {
            CmpBox(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                EditablePhotos(
                    photos = photos,
                    room = 3,
                    columns = 2,
                    attempted = false,
                    actions = NoPhotoActions,
                    drag = PhotoDragState(key = "file-0", offset = Offset(150f, 190f)),
                )
            }
        }
    }
}
