package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

/** Чьи карты: авто из карточки (не меняется) или последнее выбранное на вкладке «Карты». */
@Immutable
internal sealed interface MapsTarget {
    data class Car(val equipmentId: Int, val title: String) : MapsTarget

    data object LastSelected : MapsTarget
}

@Immutable
internal sealed interface MapsVehicle {
    /** Читаем последнее выбранное из настроек. */
    data object Loading : MapsVehicle

    data object None : MapsVehicle

    /** [car] — только на вкладке «Карты»: фото, годы и комплектация в блоке авто. */
    data class Selected(val equipmentId: Int, val title: String, val car: CarSummary?) : MapsVehicle
}

@Immutable
internal data class MapsList(
    val maps: LCEState<ImmutableList<CommunityMap>, CommunityMapsError> = LCEState.Loading,
    val hasMore: Boolean = false,
    val loadingMore: Boolean = false,
    val moreError: CommunityMapsError? = null,
) {
    val canLoadMore: Boolean
        get() = maps is LCEState.Content && !maps.isUpdating && hasMore && !loadingMore && moreError == null
}

@Immutable
internal data class CommunityMapsState(
    val vehicle: MapsVehicle,
    val list: MapsList = MapsList(),
    val picking: Boolean = false,
    val deviceName: String? = null,
) {
    val equipmentId: Int?
        get() = (vehicle as? MapsVehicle.Selected)?.equipmentId
}

internal fun MapsTarget.initialState(): CommunityMapsState = when (this) {
    is MapsTarget.Car -> CommunityMapsState(vehicle = MapsVehicle.Selected(equipmentId, title, car = null))
    MapsTarget.LastSelected -> CommunityMapsState(vehicle = MapsVehicle.Loading)
}
