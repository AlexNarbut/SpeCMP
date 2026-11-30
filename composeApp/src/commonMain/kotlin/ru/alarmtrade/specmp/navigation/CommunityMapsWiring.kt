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
import ru.alarmtrade.specmp.feature.vehicle.domain.model.VehicleCatalog
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.navigation.VehicleSelectEntry
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.navigation.VehicleSelectMode
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.navigation.VehicleSelectRequest

/** Раздел «Народные карты» (с главного и из расширенного монтажа); карта открывается в корневом стеке. */
@Composable
internal fun CommunityMapsHome(route: CommunityMapsRoute, backStack: NavBackStack<NavKey>, onBack: () -> Unit) {
    CommunityMapsEntry(
        route = route,
        vehiclePicker = CommunityMapsCatalogPicker,
        onBack = onBack,
        onOpenMap = backStack.communityMapOpener(),
        onCreateRequest = { backStack.navigateSafe(MapRequestRoute()) },
        onOpenRequest = { id -> backStack.navigateSafe(MapRequestRoute(id)) },
    )
}

/** Форма или просмотр своей заявки; авто для формы — из всего каталога, как во вкладке «Карты». */
@Composable
internal fun MapRequestHome(route: MapRequestRoute, onBack: () -> Unit) {
    MapRequestEntry(
        route = route,
        vehiclePicker = CommunityMapsCatalogPicker,
        imagePicker = rememberImagePicker(koinInject()),
        onBack = onBack,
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
