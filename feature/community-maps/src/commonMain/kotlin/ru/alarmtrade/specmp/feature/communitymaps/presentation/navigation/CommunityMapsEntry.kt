@file:Suppress("MatchingDeclarationName")

package ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_error_load
import ru.alarmtrade.specmp.core.ui.effect.collectSideEffect
import ru.alarmtrade.specmp.core.ui.error.messageText
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.dialog.rememberCmpSnackbarHostState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.mapsTitle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CarCommunityMapsScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsBody
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsEffect
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.MapsTarget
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

/** Выбор авто из каталога `vehicle-ui` (PICK): [deviceName] — модель подключённого блока для фильтра, иначе `null`. */
typealias CommunityMapsVehiclePicker =
    @Composable (deviceName: String?, onPick: (CarSummary) -> Unit, onBack: () -> Unit) -> Unit

@Composable
fun CarCommunityMapsEntry(route: CarCommunityMapsRoute, onBack: () -> Unit, onOpenMap: (id: Int) -> Unit) {
    val snackbar = rememberCmpSnackbarHostState()
    MapsHost(
        key = "CarCommunityMaps:${route.equipmentId}",
        target = MapsTarget.Car(route.equipmentId, route.carTitle),
        snackbar = snackbar,
        onOpenMap = onOpenMap,
    ) { state, actions ->
        CarCommunityMapsScreen(
            state = state,
            carTitle = route.carTitle,
            actions = actions,
            snackbar = snackbar,
            onBack = onBack,
        )
    }
}

/**
 * Содержимое вкладки «Карты»: авто «Последнее выбранное», «Сменить авто» и карты этого авто. Хост с вкладками
 * даёт [contentPadding] и [snackbar]; на время выбора авто вместо содержимого — [vehiclePicker].
 */
@Composable
fun CommunityMapsTabContent(
    vehiclePicker: CommunityMapsVehiclePicker,
    onOpenMap: (id: Int) -> Unit,
    snackbar: CmpSnackbarHostState,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
) {
    MapsHost(
        key = "CommunityMapsTab",
        target = MapsTarget.LastSelected,
        snackbar = snackbar,
        onOpenMap = onOpenMap,
    ) { state, actions ->
        if (state.picking) {
            vehiclePicker(state.deviceName, actions.onVehiclePicked, actions.onPickerDismiss)
        } else {
            CommunityMapsBody(
                state = state,
                actions = actions,
                showVehicle = true,
                contentPadding = contentPadding,
                modifier = modifier,
            )
        }
    }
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

@Composable
fun CommunityMapEntry(route: CommunityMapRoute, onBack: () -> Unit) {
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
    CommunityMapScreen(state = state, actions = actions)
}

private suspend fun CommunityMapsError.messageText(): String = when (this) {
    is CommunityMapsError.Common -> error.messageText()
    CommunityMapsError.Unknown -> getString(Strings.string.communitymaps_maps_error_load)
}
