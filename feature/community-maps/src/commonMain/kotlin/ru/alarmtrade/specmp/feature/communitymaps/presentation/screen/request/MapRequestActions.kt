package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField

@Immutable
internal class MapRequestActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onFieldChange: (MapRequestField, String) -> Unit,
    val onFieldBlur: (MapRequestField) -> Unit,
    val onPickVehicle: () -> Unit,
    val onRetrySave: () -> Unit,
    val onSaveNow: () -> Unit,
    val onSubmit: () -> Unit,
    val onSubmitConfirm: () -> Unit,
    val onSubmitDismiss: () -> Unit,
    val onPhotoOpen: (Int) -> Unit,
    val onViewerChange: (Int) -> Unit,
    val onViewerClose: () -> Unit,
    val photos: RequestPhotoActions,
)
