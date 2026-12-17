package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen

import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.repository.EventHistoryRepository
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceSessionState
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel

/**
 * Журнал читается с блока при каждом входе и после каждого переподключения — с начала (курсор живёт в блоке).
 * Догрузку просит UI ([onLoadMore]) — у конца списка или когда список не заполняет экран.
 */
internal class EventHistoryViewModel(
    deviceSession: DeviceSession,
    private val repository: EventHistoryRepository,
    private val dispatchers: AppDispatchers,
) : BaseDeviceViewModel<EventHistoryState, Nothing>(deviceSession, initialState(deviceSession)) {

    override suspend fun IntentScope.onStart() {
        onEachDeviceReady(::onDeviceReady)
        onDeviceLost(::onConnectionLost)
    }

    private suspend fun onDeviceReady(device: AlarmDevice) = subIntent {
        reduce {
            copy(deviceName = device.systemName, systemId = device.systemId, connection = HistoryConnection.CONNECTED)
        }
        loadFirst()
    }

    // Порция уже отменена (launchOnDevice): список остаётся, «Ошибку» в хвосте не ставим — экран покажет плашку.
    private suspend fun onConnectionLost() = subIntent {
        reduce {
            copy(
                connection = HistoryConnection.DISCONNECTED,
                initial = (initial as? LCEState.Content)?.copy(isUpdating = false) ?: initial,
                tail = if (tail is HistoryTail.Loading) HistoryTail.Idle else tail,
            )
        }
    }

    fun onLoadMore() {
        intent {
            // Повтор во время чтения порции, после конца журнала или обрыва — игнорируется.
            if (!currentState.canLoadMore()) return@intent
            loadNext()
        }
    }

    fun onRetry() {
        intent {
            val state = currentState
            if (state.connection != HistoryConnection.CONNECTED) return@intent
            val initial = state.initial
            when {
                initial is LCEState.Error -> loadFirst()
                initial is LCEState.Content && initial.updateError != null && !initial.isUpdating -> loadFirst()
                initial is LCEState.Content && state.tail == HistoryTail.Error -> loadNext()
            }
        }
    }

    fun onRefresh() {
        intent {
            if (!currentState.canRefresh) return@intent
            loadFirst()
        }
    }

    /** Повторное нажатие на выбранное снимает выбор. */
    fun onEventClick(id: Int) {
        intent {
            reduce {
                when {
                    selectedId == id -> copy(selectedId = null)
                    eventById(id) != null -> copy(selectedId = id)
                    else -> this
                }
            }
        }
    }

    fun onSelectionClear() {
        intent { reduce { copy(selectedId = null) } }
    }

    private fun loadFirst() {
        launchOnDevice(LOAD) {
            reduce {
                when (initial) {
                    is LCEState.Content -> copy(
                        initial = LCEState.Content(Unit, isUpdating = true),
                        tail = if (tail is HistoryTail.Loading) HistoryTail.Idle else tail,
                    )

                    else -> copy(initial = LCEState.Loading, tail = HistoryTail.Idle)
                }
            }
            val page = withContext(dispatchers.io) { repository.page(fromStart = true, count = PAGE_SIZE) }
            reduce {
                if (page is Response.Success && !page.value.isEmptyInterrupted()) {
                    withFirstPage(page.value)
                } else {
                    withFirstPageFailed()
                }
            }
        }
    }

    private suspend fun loadNext() = subIntent {
        reduce { copy(tail = HistoryTail.Loading(loaded = 0, total = PAGE_SIZE)) }
        val job = launchOnDevice(LOAD) {
            val page = withContext(dispatchers.io) { repository.page(fromStart = false, count = PAGE_SIZE) }
            reduce {
                when (page) {
                    is Response.Success -> withNextPage(page.value)
                    is Response.Error -> copy(tail = HistoryTail.Error)
                }
            }
        }
        if (job == null) reduce { copy(tail = HistoryTail.Idle) }
    }

    private companion object {
        const val PAGE_SIZE = 10
        const val LOAD = "load"
    }
}

private fun initialState(deviceSession: DeviceSession): EventHistoryState {
    val device = (deviceSession.state.value as? DeviceSessionState.Ready)?.device
    return EventHistoryState(
        deviceName = device?.systemName,
        systemId = device?.systemId,
        connection = if (device != null) HistoryConnection.CONNECTED else HistoryConnection.DISCONNECTED,
    )
}
