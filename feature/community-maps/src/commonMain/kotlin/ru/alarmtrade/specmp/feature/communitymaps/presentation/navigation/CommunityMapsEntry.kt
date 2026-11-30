@file:Suppress("MatchingDeclarationName")

package ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_error_load
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_error_load
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_section_msg_pick_map
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_section_msg_pick_request
import ru.alarmtrade.specmp.core.ui.effect.collectSideEffect
import ru.alarmtrade.specmp.core.ui.error.messageText
import ru.alarmtrade.specmp.core.ui.navigation.ViewModelScope
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.dialog.rememberCmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWindowSize
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.DetailPlaceholder
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.ListDetailPanes
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.isSplit
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.mapsTitle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CarCommunityMapsScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsEffect
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.MapsTarget
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsEffect
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.section.CommunityMapsSectionScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.section.SectionDetail
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.section.SectionDetailSaver
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.section.mapId
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

/** Все карты авто (комплектации [equipmentId]) из карточки авто; [carTitle] — «Марка Модель» в подзаголовке. */
@Serializable
@SerialName("community-maps.CarCommunityMapsRoute")
data class CarCommunityMapsRoute(val equipmentId: Int, val carTitle: String) : NavKey {
    companion object {
        fun of(car: CarSummary): CarCommunityMapsRoute = CarCommunityMapsRoute(car.id, car.mapsTitle())
    }
}

/** Опубликованная народная карта. */
@Serializable
@SerialName("community-maps.CommunityMapRoute")
data class CommunityMapRoute(val id: Int) : NavKey

/** Выбор авто из каталога `vehicle-ui` (PICK) — весь каталог, без фильтра по подключённому блоку. */
typealias CommunityMapsVehiclePicker = @Composable (onPick: (CarSummary) -> Unit, onBack: () -> Unit) -> Unit

/**
 * Форма заявки в правой панели раздела на широком окне — `MapRequestEntry(route, inPane = true)` с пикерами корня
 * приложения; [onClose] — закрыть панель.
 */
typealias MapRequestPane = @Composable (route: MapRequestRoute, onClose: () -> Unit) -> Unit

/** Все карты авто; на широком окне карта открывается справа от списка, на телефоне — [onOpenMap]. */
@Composable
fun CarCommunityMapsEntry(route: CarCommunityMapsRoute, onBack: () -> Unit, onOpenMap: (id: Int) -> Unit) {
    val snackbar = rememberCmpSnackbarHostState()
    var detail by rememberSaveable(stateSaver = SectionDetailSaver) { mutableStateOf<SectionDetail?>(null) }
    CmpAdaptiveBox(modifier = Modifier.fillMaxSize()) { window ->
        val split = window.isSplit
        MapsHost(
            key = "CarCommunityMaps:${route.equipmentId}",
            target = MapsTarget.Car(route.equipmentId, route.carTitle),
            snackbar = snackbar,
            onOpenMap = if (split) ({ id -> detail = SectionDetail.Map(id) }) else onOpenMap,
        ) { state, actions ->
            val list: @Composable () -> Unit = {
                CarCommunityMapsScreen(
                    state = state,
                    carTitle = route.carTitle,
                    actions = actions,
                    snackbar = snackbar,
                    onBack = onBack,
                    selectedMapId = detail.mapId.takeIf { split },
                )
            }
            DetailHost(window = window, detail = detail, onClose = { detail = null }, list = list) { shown ->
                if (shown == null) {
                    DetailPlaceholder(
                        icon = CmpIcons.Map,
                        text = stringResource(Strings.string.communitymaps_section_msg_pick_map),
                    )
                } else {
                    DetailContent(shown, requestPane = null) { detail = null }
                }
            }
        }
    }
}

/** Раздел «Народные карты»: с главного — вкладка «Карты», из расширенного монтажа — «Мои заявки». */
@Serializable
@SerialName("community-maps.CommunityMapsRoute")
data class CommunityMapsRoute(val tab: CommunityMapsTab = CommunityMapsTab.MAPS) : NavKey

@Serializable
@SerialName("community-maps.CommunityMapsTab")
enum class CommunityMapsTab { MAPS, REQUESTS }

/**
 * Раздел с вкладками «Карты» и «Мои заявки». На время выбора авто вместо раздела — [vehiclePicker].
 * [onCreateRequest] / [onOpenRequest] — форма заявки; `null` — «Новая заявка» скрыта, карточки не нажимаются. На
 * широком окне карта и заявка ([requestPane]; `null` — по колбэкам) открываются справа от списка.
 */
@Suppress("LongParameterList") // колбэки раздела — разные переходы composeApp
@Composable
fun CommunityMapsEntry(
    route: CommunityMapsRoute,
    vehiclePicker: CommunityMapsVehiclePicker,
    onBack: () -> Unit,
    onOpenMap: (id: Int) -> Unit,
    onCreateRequest: (() -> Unit)? = null,
    onOpenRequest: ((id: Int) -> Unit)? = null,
    requestPane: MapRequestPane? = null,
) {
    val snackbar = rememberCmpSnackbarHostState()
    var tab by rememberSaveable(route) { mutableStateOf(route.tab) }
    var detail by rememberSaveable(stateSaver = SectionDetailSaver) { mutableStateOf<SectionDetail?>(null) }
    var serial by rememberSaveable { mutableIntStateOf(0) }
    CmpAdaptiveBox(modifier = Modifier.fillMaxSize()) { window ->
        val split = window.isSplit
        val inPane = split && requestPane != null
        MapsHost(
            key = "CommunityMapsTab",
            target = MapsTarget.LastSelected,
            snackbar = snackbar,
            onOpenMap = if (split) ({ id -> detail = SectionDetail.Map(id) }) else onOpenMap,
        ) { maps, mapsActions ->
            RequestsHost(
                snackbar = snackbar,
                onCreate = if (inPane && onCreateRequest != null) {
                    { detail = SectionDetail.NewRequest(++serial) }
                } else {
                    onCreateRequest
                },
                onOpen = if (inPane && onOpenRequest != null) {
                    { id -> detail = SectionDetail.Request(id) }
                } else {
                    onOpenRequest
                },
            ) { requests, requestsActions ->
                if (maps.picking) {
                    vehiclePicker(mapsActions.onVehiclePicked, mapsActions.onPickerDismiss)
                    return@RequestsHost
                }
                val list: @Composable () -> Unit = {
                    CommunityMapsSectionScreen(
                        tab = tab,
                        onTabSelect = { tab = it },
                        maps = maps,
                        mapsActions = mapsActions,
                        requests = requests,
                        requestsActions = requestsActions,
                        snackbar = snackbar,
                        onBack = onBack,
                        listPane = split,
                        selected = detail.takeIf { split },
                    )
                }
                DetailHost(window = window, detail = detail, onClose = { detail = null }, list = list) { shown ->
                    if (shown == null) {
                        SectionPlaceholder(tab)
                    } else {
                        DetailContent(shown, requestPane) { detail = null }
                    }
                }
            }
        }
    }
}

/**
 * Список и открытое справа (от Medium) или одно из них на весь экран. VM открытого живут, пока оно открыто: смена
 * или закрытие очищает их (форма сохраняет черновик в `onCleared`).
 */
@Composable
private fun DetailHost(
    window: CmpWindowSize,
    detail: SectionDetail?,
    onClose: () -> Unit,
    list: @Composable () -> Unit,
    content: @Composable (SectionDetail?) -> Unit,
) {
    if (detail != null) {
        NavigationBackHandler(state = rememberNavigationEventState(NavigationEventInfo.None), onBackCompleted = onClose)
    }
    val showsDetail = window.isSplit || detail != null
    ListDetailPanes(
        window = window,
        list = list,
        detail = { ViewModelScope(name = DETAIL_SCOPE, scopeKey = detail ?: NO_DETAIL) { content(detail) } },
        detailOnPhone = detail != null,
    )
    if (!showsDetail) ViewModelScope(name = DETAIL_SCOPE, scopeKey = NO_DETAIL) {}
}

@Composable
private fun DetailContent(detail: SectionDetail, requestPane: MapRequestPane?, onClose: () -> Unit) {
    val request = when (detail) {
        is SectionDetail.Map -> null
        is SectionDetail.Request -> MapRequestRoute(detail.id)
        is SectionDetail.NewRequest -> MapRequestRoute()
    }
    if (detail is SectionDetail.Map) {
        CommunityMapEntry(CommunityMapRoute(detail.id), onBack = onClose, inPane = true)
    } else if (request != null) {
        requestPane?.invoke(request, onClose)
    }
}

@Composable
private fun SectionPlaceholder(tab: CommunityMapsTab) {
    when (tab) {
        CommunityMapsTab.MAPS -> DetailPlaceholder(
            icon = CmpIcons.Map,
            text = stringResource(Strings.string.communitymaps_section_msg_pick_map),
        )

        CommunityMapsTab.REQUESTS -> DetailPlaceholder(
            icon = CmpIcons.Description,
            text = stringResource(Strings.string.communitymaps_section_msg_pick_request),
        )
    }
}

/** Свои заявки: VM, снекбар ошибки обновления и колбэки формы (`null` — формы нет). */
@Composable
private fun RequestsHost(
    snackbar: CmpSnackbarHostState,
    onCreate: (() -> Unit)?,
    onOpen: ((Int) -> Unit)?,
    content: @Composable (MapRequestsState, MapRequestsActions) -> Unit,
) {
    val viewModel = koinViewModel<MapRequestsViewModel>(key = "CommunityMapRequests")
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    viewModel.sideEffect.collectSideEffect { effect ->
        when (effect) {
            is MapRequestsEffect.RefreshFailed -> scope.launch {
                snackbar.showSnackbar(effect.error.messageText(Strings.string.communitymaps_requests_error_load))
            }
        }
    }
    val currentOnCreate by rememberUpdatedState(onCreate)
    val currentOnOpen by rememberUpdatedState(onOpen)
    val hasCreate = onCreate != null
    val hasOpen = onOpen != null
    val actions = remember(viewModel, hasCreate, hasOpen) {
        MapRequestsActions(
            onRetry = viewModel::onRetry,
            onRefresh = viewModel::onRefresh,
            onCreate = if (hasCreate) ({ currentOnCreate?.invoke() }) else null,
            onOpen = if (hasOpen) ({ id -> currentOnOpen?.invoke(id) }) else null,
        )
    }
    content(state, actions)
}

/** Общая точка входа списков карт: VM, снекбар ошибки обновления и колбэки экрана. */
@Composable
private fun MapsHost(
    key: String,
    target: MapsTarget,
    snackbar: CmpSnackbarHostState,
    onOpenMap: (Int) -> Unit,
    content: @Composable (CommunityMapsState, CommunityMapsActions) -> Unit,
) {
    val viewModel = koinViewModel<CommunityMapsViewModel>(key = key, parameters = { parametersOf(target) })
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    viewModel.sideEffect.collectSideEffect { effect ->
        when (effect) {
            is CommunityMapsEffect.RefreshFailed -> scope.launch { snackbar.showSnackbar(effect.error.messageText()) }
        }
    }
    val currentOnOpenMap by rememberUpdatedState(onOpenMap)
    val actions = remember(viewModel) {
        CommunityMapsActions(
            onRetry = viewModel::onRetry,
            onRefresh = viewModel::onRefresh,
            onLoadMore = viewModel::onLoadMore,
            onRetryMore = viewModel::onRetryMore,
            onOpenMap = { currentOnOpenMap(it) },
            onChangeVehicle = viewModel::onChangeVehicle,
            onVehiclePicked = viewModel::onVehiclePicked,
            onPickerDismiss = viewModel::onPickerDismiss,
        )
    }
    content(state, actions)
}

/** [inPane] — справа от списка на широком окне: «Закрыть» вместо «Назад». */
@Composable
fun CommunityMapEntry(route: CommunityMapRoute, onBack: () -> Unit, inPane: Boolean = false) {
    val viewModel = koinViewModel<CommunityMapViewModel>(
        key = "CommunityMap:${route.id}",
        parameters = { parametersOf(route.id) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val currentOnBack by rememberUpdatedState(onBack)
    val actions = remember(viewModel, uriHandler) {
        CommunityMapActions(
            onBack = { currentOnBack() },
            onRetry = viewModel::onRetry,
            // Нет приложения для файла — открыть нечем; карта остаётся на экране.
            onOpenFile = { url -> safeRun { uriHandler.openUri(url) } },
            onPhotoOpen = viewModel::onPhotoOpen,
            onViewerChange = viewModel::onViewerChange,
            onViewerClose = viewModel::onViewerClose,
        )
    }
    CommunityMapScreen(state = state, actions = actions, inPane = inPane)
}

private const val DETAIL_SCOPE = "CommunityMapsDetail"
private const val NO_DETAIL = "none"

private suspend fun CommunityMapsError.messageText(
    unknown: StringResource = Strings.string.communitymaps_maps_error_load,
): String = when (this) {
    is CommunityMapsError.Common -> error.messageText()
    CommunityMapsError.Unknown -> getString(unknown)
}
