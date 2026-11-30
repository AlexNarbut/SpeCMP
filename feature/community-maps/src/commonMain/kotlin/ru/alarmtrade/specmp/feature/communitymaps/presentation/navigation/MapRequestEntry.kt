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
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_error_submit
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_invalid
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_not_editable
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_submitted
import ru.alarmtrade.specmp.core.ui.effect.collectSideEffect
import ru.alarmtrade.specmp.core.ui.error.messageText
import ru.alarmtrade.specmp.core.ui.view.dialog.rememberCmpSnackbarHostState
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestEffect
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.MapRequestViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.FieldCallbacks

/** Заявка на народную карту: [id] `null` — новая (создаётся на сервере первым сохранением с названием). */
@Serializable
@SerialName("community-maps.MapRequestRoute")
data class MapRequestRoute(val id: Int? = null) : NavKey

/**
 * Форма заявки (черновик, доработка) или просмотр (остальные статусы). На время выбора авто из каталога вместо формы —
 * [vehiclePicker] (весь каталог, как во вкладке «Карты»).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MapRequestEntry(route: MapRequestRoute, vehiclePicker: CommunityMapsVehiclePicker, onBack: () -> Unit) {
    val viewModel = koinViewModel<MapRequestViewModel>(
        key = "MapRequest:${route.id ?: NEW_KEY}",
        parameters = { parametersOf(route.id) },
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
            onSubmit = viewModel::onSubmit,
            onSubmitConfirm = viewModel::onSubmitConfirm,
            onSubmitDismiss = viewModel::onSubmitDismiss,
            onPhotoOpen = viewModel::onPhotoOpen,
            onViewerChange = viewModel::onViewerChange,
            onViewerClose = viewModel::onViewerClose,
        )
    }
    val fields = remember(viewModel) {
        FieldCallbacks(
            onChange = viewModel::onFieldChange,
            onBlur = viewModel::onFieldBlur,
            requester = { field -> requesters.getValue(field) },
        )
    }
    MapRequestScreen(state = state, actions = actions, fields = fields, snackbar = snackbar)
}

private suspend fun CommunityMapsError.submitText(): String = when (this) {
    is CommunityMapsError.Common -> error.messageText()
    CommunityMapsError.Unknown -> getString(Strings.string.communitymaps_request_error_submit)
}

private const val NEW_KEY = "new"
