package ru.alarmtrade.specmp.feature.device.eventhistory.fixtures

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.flow
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.event.EventsHistoryPageEnd
import ru.alarmtrade.devices.domain.alarmDevice.event.EventsHistoryPageItem
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.ReadEventsHistoryPageRequest
import ru.alarmtrade.specmp.feature.device.eventhistory.data.datasource.EventHistoryDataSource

private typealias PageItems = FlowCollector<SpecialistResponse<EventsHistoryPageItem>>

/**
 * Блок с журналом [journal] за SDK: курсор живёт «в блоке» (`fromStart` — сначала), порция — до `count` событий по
 * одному, последним — конец (меньше `count` — конец журнала, как пустая запись у SDK). Сбои — по номеру вызова с 1
 * ([faults]); [gate] держит порцию до первого события, [hold] — после [holdAfter] событий порции.
 */
internal class FakeEventHistoryDataSource(var journal: List<DeviceState> = emptyList()) : EventHistoryDataSource {
    val requests = mutableListOf<ReadEventsHistoryPageRequest>()
    val faults = mutableMapOf<Int, Fault>()
    var gate: CompletableDeferred<Unit>? = null
    var hold: CompletableDeferred<Unit>? = null
    var holdAfter = 0
    var unavailable = false
    private var cursor = 0

    sealed interface Fault {
        /** Ошибка SDK после [delivered] событий порции. */
        data class Error(val failure: Throwable, val delivered: Int = 0) : Fault

        /** Блок отдал [delivered] событий и замолчал: курсор сдвинут только на отданные. */
        data class Interrupt(val delivered: Int) : Fault
    }

    override fun page(request: ReadEventsHistoryPageRequest): Flow<SpecialistResponse<EventsHistoryPageItem>>? {
        if (unavailable) return null
        return flow {
            requests += request
            val call = requests.size
            gate?.await()
            if (request.fromStart) cursor = 0
            when (val fault = faults[call]) {
                is Fault.Error -> {
                    emitEvents(fault.delivered)
                    emit(SpecialistResponse.Error.General(fault.failure))
                }

                is Fault.Interrupt -> {
                    emitEvents(fault.delivered)
                    emit(SpecialistResponse.Success(EventsHistoryPageItem.End(EventsHistoryPageEnd.INTERRUPTED)))
                }

                null -> {
                    val end = if (cursor + request.count <= journal.size) {
                        EventsHistoryPageEnd.MORE
                    } else {
                        EventsHistoryPageEnd.JOURNAL_END
                    }
                    emitEvents(request.count)
                    emit(SpecialistResponse.Success(EventsHistoryPageItem.End(end)))
                }
            }
        }
    }

    private suspend fun PageItems.emitEvents(count: Int) {
        for (emitted in 0 until count) {
            if (emitted == holdAfter) hold?.await()
            val state = journal.getOrNull(cursor) ?: return
            cursor++
            emit(SpecialistResponse.Success(EventsHistoryPageItem.Event(state)))
        }
    }
}
