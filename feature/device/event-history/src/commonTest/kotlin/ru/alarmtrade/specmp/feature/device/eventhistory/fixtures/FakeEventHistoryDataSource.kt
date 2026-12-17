package ru.alarmtrade.specmp.feature.device.eventhistory.fixtures

import kotlinx.coroutines.CompletableDeferred
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.event.EventsHistoryPage
import ru.alarmtrade.devices.domain.alarmDevice.event.EventsHistoryPageEnd
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.ReadEventsHistoryPageRequest
import ru.alarmtrade.specmp.feature.device.eventhistory.data.datasource.EventHistoryDataSource

/**
 * Блок с журналом [journal] за SDK: курсор живёт «в блоке» (`fromStart` — сначала), порция — до `count` событий,
 * меньше — конец журнала (как пустая запись у SDK). Сбои — по номеру вызова с 1 ([faults]); [gate] держит ответ.
 */
internal class FakeEventHistoryDataSource(var journal: List<DeviceState> = emptyList()) : EventHistoryDataSource {
    val requests = mutableListOf<ReadEventsHistoryPageRequest>()
    val faults = mutableMapOf<Int, Fault>()
    var gate: CompletableDeferred<Unit>? = null
    var unavailable = false
    private var cursor = 0

    sealed interface Fault {
        data class Error(val failure: Throwable) : Fault

        /** Блок отдал [delivered] событий и замолчал: курсор сдвинут только на отданные. */
        data class Interrupt(val delivered: Int) : Fault
    }

    override suspend fun page(request: ReadEventsHistoryPageRequest): SpecialistResponse<EventsHistoryPage>? {
        requests += request
        val call = requests.size
        gate?.await()
        if (unavailable) return null
        if (request.fromStart) cursor = 0
        return when (val fault = faults[call]) {
            is Fault.Error -> SpecialistResponse.Error.General(fault.failure)

            is Fault.Interrupt -> SpecialistResponse.Success(take(fault.delivered, EventsHistoryPageEnd.INTERRUPTED))

            null -> {
                val end = if (cursor + request.count <= journal.size) {
                    EventsHistoryPageEnd.MORE
                } else {
                    EventsHistoryPageEnd.JOURNAL_END
                }
                SpecialistResponse.Success(take(request.count, end))
            }
        }
    }

    private fun take(count: Int, end: EventsHistoryPageEnd): EventsHistoryPage {
        val states = journal.drop(cursor).take(count)
        cursor += states.size
        return EventsHistoryPage(states, end)
    }
}
