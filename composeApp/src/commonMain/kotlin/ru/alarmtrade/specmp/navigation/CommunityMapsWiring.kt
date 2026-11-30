package ru.alarmtrade.specmp.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.koin.compose.koinInject
import ru.alarmtrade.specmp.core.files.rememberImagePicker
import ru.alarmtrade.specmp.core.ui.navigation.navigateSafe
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.CommunityMapsEntry
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.CommunityMapsRoute
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.CommunityMapsVehiclePicker
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.MapRequestEntry
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.MapRequestRoute
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary
import ru.alarmtrade.specmp.feature.vehicle.domain.model.VehicleCatalog
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.navigation.VehicleSelectEntry
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.navigation.VehicleSelectMode
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.navigation.VehicleSelectRequest

/**
 * Раздел «Народные карты» (с главного и из расширенного монтажа). На телефоне карта и заявка открываются в корневом
 * стеке, на широком окне — справа от списка.
 */
@Composable
internal fun CommunityMapsHome(route: CommunityMapsRoute, backStack: NavBackStack<NavKey>, onBack: () -> Unit) {
    CommunityMapsEntry(
        route = route,
        vehiclePicker = CommunityMapsCatalogPicker,
        onBack = onBack,
        onOpenMap = backStack.communityMapOpener(),
        onCreateRequest = { backStack.navigateSafe(MapRequestRoute()) },
        onOpenRequest = { id -> backStack.navigateSafe(MapRequestRoute(id)) },
        requestPane = { requestRoute, onClose -> MapRequestHome(requestRoute, inPane = true, onBack = onClose) },
    )
}

/** Форма или просмотр своей заявки; авто для формы — из всего каталога, как во вкладке «Карты». */
@Composable
internal fun MapRequestHome(route: MapRequestRoute, inPane: Boolean = false, onBack: () -> Unit) {
    MapRequestEntry(
        route = route,
        vehiclePicker = CommunityMapsCatalogPicker,
        imagePicker = rememberImagePicker(koinInject()),
        onBack = onBack,
        inPane = inPane,
    )
}

/** Авто вкладки «Карты» и формы заявки — весь каталог, без фильтра по подключённому блоку. */
private val CommunityMapsCatalogPicker: CommunityMapsVehiclePicker = { onPick, onBack ->
    VehicleSelectEntry(
        request = VehicleSelectRequest(VehicleSelectMode.PICK, VehicleCatalog.ALL, device = null),
        onPick = onPick,
        onBack = onBack,
    )
}

/** «Предложить свою карту» из карточки авто: новая заявка с этим авто поверх текущего экрана. */
internal fun NavBackStack<NavKey>.communityMapProposer(): (CarSummary) -> Unit =
    { car -> navigateSafe(MapRequestRoute.proposeFor(car)) }
