package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen

import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.flowOn
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEvent
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPage
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageEnd
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageItem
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
                    selectedId == id -> copy(selectedId = null, selectedEvent = null)
                    else -> eventById(id)?.let { copy(selectedId = id, selectedEvent = it) } ?: this
                }
            }
        }
    }

    fun onSelectionClear() {
        intent { reduce { copy(selectedId = null, selectedEvent = null) } }
    }

    // Без списка события показываются по мере прихода; поверх старого списка — замена по окончании порции.
    private fun loadFirst() {
        launchOnDevice(LOAD) {
            val overList = currentState.initial is LCEState.Content
            reduce {
                if (overList) {
                    copy(
                        initial = LCEState.Content(Unit, isUpdating = true),
                        tail = if (tail is HistoryTail.Loading) HistoryTail.Idle else tail,
                    )
                } else {
                    copy(
                        initial = LCEState.Loading,
                        items = persistentListOf(),
                        tail = HistoryTail.Loading(0, PAGE_SIZE),
                    )
                }
            }
            if (overList) rereadFirst() else streamFirst()
        }
    }

    private suspend fun rereadFirst() = subIntent {
        val events = mutableListOf<HistoryEvent>()
        readPortion(
            fromStart = true,
            onEvent = { event, _ -> events += event },
            onEnd = { end, _ ->
                val page = HistoryPage(events.toList(), end)
                reduce { if (page.isEmptyInterrupted()) withFirstPageFailed() else withFirstPage(page) }
            },
            onError = { reduce { withFirstPageFailed() } },
        )
    }

    private suspend fun streamFirst() = subIntent {
        readPortion(
            fromStart = true,
            onEvent = { event, loaded -> reduce { withPortionEvent(event, loaded, PAGE_SIZE) } },
            onEnd = { end, loaded ->
                reduce {
                    when {
                        loaded > 0 -> withPortionEnd(end, loaded)
                        end == HistoryPageEnd.INTERRUPTED -> withFirstPageFailed()
                        else -> withFirstPage(HistoryPage(emptyList(), end))
                    }
                }
            },
            onError = { loaded ->
                reduce {
                    if (loaded >
                        0
                    ) {
                        copy(tail = HistoryTail.Error)
                    } else {
                        withFirstPageFailed()
                    }
                }
            },
        )
    }

    private suspend fun loadNext() = subIntent {
        reduce { copy(tail = HistoryTail.Loading(loaded = 0, total = PAGE_SIZE)) }
        val job = launchOnDevice(LOAD) {
            readPortion(
                fromStart = false,
                onEvent = { event, loaded -> reduce { withPortionEvent(event, loaded, PAGE_SIZE) } },
                onEnd = { end, loaded -> reduce { withPortionEnd(end, loaded) } },
                onError = { reduce { copy(tail = HistoryTail.Error) } },
            )
        }
        if (job == null) reduce { copy(tail = HistoryTail.Idle) }
    }

    // Поток без финального End (не должно быть) — как ошибка порции.
    private suspend fun readPortion(
        fromStart: Boolean,
        onEvent: suspend (event: HistoryEvent, loaded: Int) -> Unit,
        onEnd: suspend (end: HistoryPageEnd, loaded: Int) -> Unit,
        onError: suspend (loaded: Int) -> Unit,
    ) {
        var loaded = 0
        var finished = false
        repository.page(fromStart = fromStart, count = PAGE_SIZE)
            .flowOn(dispatchers.io)
            .collect { response ->
                if (finished) return@collect
                when (response) {
                    is Response.Success -> when (val item = response.value) {
                        is HistoryPageItem.Event -> onEvent(item.event, ++loaded)

                        is HistoryPageItem.End -> {
                            finished = true
                            onEnd(item.end, loaded)
                        }
                    }

                    is Response.Error -> {
                        finished = true
                        onError(loaded)
                    }
                }
            }
        if (!finished) onError(loaded)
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
