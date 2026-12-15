package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

@Immutable
internal class CommunityMapsActions(
    val onRetry: () -> Unit,
    val onRefresh: () -> Unit,
    val onLoadMore: () -> Unit,
    val onRetryMore: () -> Unit,
    val onOpenMap: (Int) -> Unit,
    val onChangeVehicle: () -> Unit,
    val onVehiclePicked: (CarSummary) -> Unit,
    val onPickerDismiss: () -> Unit,
)
