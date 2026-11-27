package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps

import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.onError
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.CommunityMapsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.CommunityMapsVehicleRepository
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.mapsTitle
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

/**
 * Карты одного авто: из карточки авто ([MapsTarget.Car]) или вкладка «Карты» с последним выбранным авто
 * ([MapsTarget.LastSelected]). Подключённый блок нужен только для фильтра каталога при выборе авто.
 */
internal class CommunityMapsViewModel(
    deviceSession: DeviceSession,
    private val repository: CommunityMapsRepository,
    private val vehicles: CommunityMapsVehicleRepository,
    private val dispatchers: AppDispatchers,
    target: MapsTarget,
) : BaseDeviceViewModel<CommunityMapsState, CommunityMapsEffect>(deviceSession, target.initialState()) {

    override suspend fun IntentScope.onStart() {
        connectedDeviceName.collectIntoState { name -> copy(deviceName = name) }
        when (val vehicle = currentState.vehicle) {
            is MapsVehicle.Selected -> loadFirstPage(vehicle.equipmentId, refresh = false)
            MapsVehicle.Loading -> restoreLastVehicle()
            MapsVehicle.None -> Unit
        }
    }

    fun onRetry() {
        intent { currentState.equipmentId?.let { loadFirstPage(it, refresh = false) } }
    }

    fun onRefresh() {
        intent {
            val equipmentId = currentState.equipmentId ?: return@intent
            loadFirstPage(equipmentId, refresh = currentState.list.maps is LCEState.Content)
        }
    }

    fun onLoadMore() {
        intent {
            if (!currentState.list.canLoadMore) return@intent
            loadNextPage()
        }
    }

    fun onRetryMore() {
        intent {
            if (currentState.list.moreError == null || currentState.list.loadingMore) return@intent
            loadNextPage()
        }
    }

    fun onChangeVehicle() {
        intent { reduce { copy(picking = true) } }
    }

    fun onPickerDismiss() {
        intent { reduce { copy(picking = false) } }
    }

    fun onVehiclePicked(car: CarSummary) {
        intent {
            reduce { copy(picking = false, vehicle = MapsVehicle.Selected(car.id, car.mapsTitle(), car)) }
            loadFirstPage(car.id, refresh = false)
            withContext(dispatchers.io) { vehicles.saveLastVehicle(car) }
                .onError { logger.w(it) { "Last community maps vehicle is not saved" } }
        }
    }

    private suspend fun restoreLastVehicle() = subIntent {
        val car = when (val response = withContext(dispatchers.io) { vehicles.lastVehicle() }) {
            is Response.Success -> response.value

            is Response.Error -> {
                logger.w(response.exception) { "Last community maps vehicle is unavailable" }
                null
            }
        }
        // Авто могли выбрать, пока читали настройки.
        if (currentState.vehicle != MapsVehicle.Loading) return@subIntent
        if (car == null) {
            reduce { copy(vehicle = MapsVehicle.None) }
        } else {
            reduce { copy(vehicle = MapsVehicle.Selected(car.id, car.mapsTitle(), car)) }
            loadFirstPage(car.id, refresh = false)
        }
    }

    /** Новая загрузка отменяет прежнюю и догрузку: ответ для другого авто не попадёт в список. */
    private fun loadFirstPage(equipmentId: Int, refresh: Boolean) {
        launchReplacing(PAGE) {
            reduce { copy(list = if (refresh) list.refreshing() else MapsList()) }
            val response = withContext(dispatchers.io) { repository.loadFirstPage(equipmentId) }
            when (response) {
                is Response.Success -> reduce { copy(list = withFirstPage(response.value)) }

                is Response.Error -> {
                    val error = CommunityMapsError.from(response.exception)
                    if (currentState.list.maps is LCEState.Content) {
                        postSideEffect(CommunityMapsEffect.RefreshFailed(error))
                    }
                    reduce { copy(list = list.withFirstPageError(error)) }
                }
            }
        }
    }

    private suspend fun loadNextPage() = subIntent {
        reduce { copy(list = list.withMoreLoading()) }
        launchReplacing(PAGE) {
            val response = withContext(dispatchers.io) { repository.loadNextPage() }
            reduce {
                when (response) {
                    is Response.Success -> copy(list = list.withNextPage(response.value))

                    is Response.Error -> copy(
                        list = list.withNextPageError(CommunityMapsError.from(response.exception)),
                    )
                }
            }
        }
    }

    private companion object {
        const val PAGE = "page"
    }
}
