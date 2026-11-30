@file:Suppress("MatchingDeclarationName")

package ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import ru.alarmtrade.specmp.core.files.ImagePicker
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_error_delete
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_error_limit
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_error_too_large
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_error_unreadable
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_msg_deleted
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_submit
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_invalid
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_not_editable
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_submitted
import ru.alarmtrade.specmp.core.ui.effect.collectSideEffect
import ru.alarmtrade.specmp.core.ui.error.messageText
import ru.alarmtrade.specmp.core.ui.view.dialog.rememberCmpSnackbarHostState
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestLimits
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestEffect
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestStart
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.RequestPhotoActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.FieldCallbacks
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

/**
 * Заявка на народную карту: [id] `null` — новая (создаётся на сервере первым сохранением с названием); [car] — авто,
 * которым новая заявка заполняется сразу, как выбором из каталога («Предложить свою карту» в карточке авто).
 */
@Serializable
@SerialName("community-maps.MapRequestRoute")
data class MapRequestRoute(val id: Int? = null, val car: MapRequestCar? = null) : NavKey {
    companion object {
        fun proposeFor(car: CarSummary): MapRequestRoute = MapRequestRoute(car = MapRequestCar.of(car))
    }
}

/** Авто для подстановки в новую заявку — поля [CarSummary], нужные форме (`CarSummary` не сериализуется). */
@Serializable
@SerialName("community-maps.MapRequestCar")
data class MapRequestCar(
    val id: Int,
    val brand: String,
    val model: String,
    val name: String,
    val yearFrom: Int,
    val yearTo: Int,
    val canCode: String,
) {
    internal fun toSummary(): CarSummary =
        CarSummary(id, brand, model, name, yearFrom..yearTo, canCode, imageUrl = null)

    companion object {
        fun of(car: CarSummary): MapRequestCar =
            MapRequestCar(car.id, car.brand, car.model, car.name, car.years.first, car.years.last, car.canCode)
    }
}

/**
 * Форма заявки (черновик, доработка) или просмотр (остальные статусы). На время выбора авто из каталога вместо формы —
 * [vehiclePicker] (весь каталог, как во вкладке «Карты»); фото — камера и галерея через [imagePicker] (создаёт
 * корень приложения, `rememberImagePicker`), на desktop — ещё файлы, перетащенные в окно. [inPane] — справа от
 * списка раздела: «Закрыть» вместо «Назад».
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MapRequestEntry(
    route: MapRequestRoute,
    vehiclePicker: CommunityMapsVehiclePicker,
    imagePicker: ImagePicker,
    onBack: () -> Unit,
    inPane: Boolean = false,
) {
    val viewModel = koinViewModel<MapRequestViewModel>(
        key = "MapRequest:${route.id ?: NEW_KEY}",
        parameters = { parametersOf(MapRequestStart(route.id, route.car?.toSummary()), imagePicker) },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = rememberCmpSnackbarHostState()
    val scope = rememberCoroutineScope()
    val requesters = remember { MapRequestField.entries.associateWith { BringIntoViewRequester() } }
    viewModel.sideEffect.collectSideEffect { effect ->
        when (effect) {
            is MapRequestEffect.Invalid -> scope.launch {
                launch { requesters[effect.first]?.bringIntoView() }
                snackbar.showSnackbar(
                    getPluralString(Strings.plurals.communitymaps_request_msg_invalid, effect.count, effect.count),
                )
            }

            is MapRequestEffect.Submitted -> scope.launch {
                snackbar.showSnackbar(
                    getString(Strings.string.communitymaps_request_msg_submitted, effect.id.toString()),
                )
            }

            is MapRequestEffect.SubmitFailed -> scope.launch { snackbar.showSnackbar(effect.error.submitText()) }

            MapRequestEffect.NotEditable -> scope.launch {
                snackbar.showSnackbar(getString(Strings.string.communitymaps_request_msg_not_editable))
            }

            MapRequestEffect.PhotoDeleted -> scope.launch {
                snackbar.showSnackbar(getString(Strings.string.communitymaps_photo_msg_deleted))
            }

            is MapRequestEffect.PhotoDeleteFailed -> scope.launch {
                snackbar.showSnackbar(getString(Strings.string.communitymaps_photo_error_delete))
            }

            is MapRequestEffect.PhotosSkipped -> scope.launch { snackbar.showSnackbar(effect.text()) }
        }
    }
    if (state.picking) {
        vehiclePicker(viewModel::onVehiclePicked, viewModel::onPickerDismiss)
        return
    }
    val currentOnBack by rememberUpdatedState(onBack)
    val actions = remember(viewModel) {
        MapRequestActions(
            onBack = { currentOnBack() },
            onRetry = viewModel::onRetry,
            onFieldChange = viewModel::onFieldChange,
            onFieldBlur = viewModel::onFieldBlur,
            onPickVehicle = viewModel::onPickVehicle,
            onRetrySave = viewModel::onRetrySave,
            onSaveNow = viewModel::onSaveNow,
            onSubmit = viewModel::onSubmit,
            onSubmitConfirm = viewModel::onSubmitConfirm,
            onSubmitDismiss = viewModel::onSubmitDismiss,
            onPhotoOpen = viewModel::onPhotoOpen,
            onViewerChange = viewModel::onViewerChange,
            onViewerClose = viewModel::onViewerClose,
            photos = RequestPhotoActions(
                onAdd = viewModel::onAddPhoto,
                onSource = viewModel::onPhotoSource,
                onOpenSettings = viewModel::onOpenAppSettings,
                onSheetDismiss = viewModel::onPhotoSheetDismiss,
                onMenu = viewModel::onPhotoMenu,
                onEdit = viewModel::onPhotoEdit,
                onSign = viewModel::onSignPhotos,
                onEditorStep = viewModel::onEditorStep,
                onCaptionChange = viewModel::onCaptionChange,
                onMove = viewModel::onPhotoMove,
                onMoveTo = viewModel::onPhotoMoveTo,
                onReplace = viewModel::onPhotoReplace,
                onRetry = viewModel::onPhotoRetry,
                onDelete = viewModel::onPhotoDelete,
                onDeleteConfirm = viewModel::onPhotoDeleteConfirm,
                onView = viewModel::onPhotoView,
                onDropHover = viewModel::onDropHover,
                onDrop = viewModel::onFilesDropped,
            ),
        )
    }
    val fields = remember(viewModel) {
        FieldCallbacks(
            onChange = viewModel::onFieldChange,
            onBlur = viewModel::onFieldBlur,
            requester = { field -> requesters.getValue(field) },
        )
    }
    MapRequestScreen(state = state, actions = actions, fields = fields, snackbar = snackbar, inPane = inPane)
}

/** Что не добавилось — одной строкой: сверх лимита, не открылось, слишком большое. */
private suspend fun MapRequestEffect.PhotosSkipped.text(): String = listOfNotNull(
    overLimit.takeIf { it > 0 }?.let {
        getString(Strings.string.communitymaps_photo_error_limit, MapRequestLimits.PHOTOS_MAX_COUNT)
    },
    unreadable.takeIf { it > 0 }?.let { getPluralString(Strings.plurals.communitymaps_photo_error_unreadable, it, it) },
    tooLarge.takeIf { it > 0 }?.let {
        getPluralString(
            Strings.plurals.communitymaps_photo_error_too_large,
            it,
            it,
            MapRequestLimits.PHOTO_MAX_BYTES / MEGABYTE,
        )
    },
).joinToString(separator = "\n")

private suspend fun CommunityMapsError.submitText(): String = when (this) {
    is CommunityMapsError.Common -> error.messageText()
    CommunityMapsError.Unknown -> getString(Strings.string.communitymaps_request_error_submit)
}

private const val NEW_KEY = "new"
private const val MEGABYTE = 1024 * 1024
