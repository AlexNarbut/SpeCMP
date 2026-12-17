package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDate
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.device.eventhistory.data.mapper.toHistoryEvent
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPage
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageEnd
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.JournalRecord
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.toDeviceState

class EventHistoryTransitionsTest {

    private fun event(time: String) = JournalRecord(time, 0x01, title = time).toDeviceState().toHistoryEvent()

    @Test
    fun `day header goes before the first event of a new date, also at a portion seam`() {
        val first = appendEvents(emptyList(), listOf(event("2026-12-17T10:00:00"), event("2026-12-17T09:00:00")))
        val sameDay = appendEvents(first, listOf(event("2026-12-17T08:00:00")))
        val newDay = appendEvents(sameDay, listOf(event("2026-12-16T23:00:00")))

        assertEquals(
            listOf(
                HistoryListItem.DayHeader(LocalDate(2026, 12, 17), firstEventId = 0),
                HistoryListItem.Event(0, event("2026-12-17T10:00:00")),
                HistoryListItem.Event(1, event("2026-12-17T09:00:00")),
                HistoryListItem.Event(2, event("2026-12-17T08:00:00")),
                HistoryListItem.DayHeader(LocalDate(2026, 12, 16), firstEventId = 3),
                HistoryListItem.Event(3, event("2026-12-16T23:00:00")),
            ),
            newDay,
        )
    }

    @Test
    fun `order is kept as the unit sent it, a date seen again gets its own header key`() {
        val items = appendEvents(
            emptyList(),
            listOf(event("2026-12-17T10:00:00"), event("2000-01-01T00:00:05"), event("2026-12-17T09:00:00")),
        )

        val headers = items.filterIsInstance<HistoryListItem.DayHeader>()
        assertEquals(listOf(0, 1, 2), headers.map { it.firstEventId })
        assertEquals(listOf(0, 1, 2), items.filterIsInstance<HistoryListItem.Event>().map { it.id })
    }

    @Test
    fun `tail follows the portion end, empty MORE portion ends the list`() {
        val one = listOf(event("2026-12-17T10:00:00"))
        val state = EventHistoryState()

        assertEquals(HistoryTail.Idle, state.withFirstPage(HistoryPage(one, HistoryPageEnd.MORE)).tail)
        assertEquals(HistoryTail.End, state.withFirstPage(HistoryPage(one, HistoryPageEnd.JOURNAL_END)).tail)
        assertEquals(HistoryTail.Error, state.withFirstPage(HistoryPage(one, HistoryPageEnd.INTERRUPTED)).tail)
        assertEquals(HistoryTail.End, state.withFirstPage(HistoryPage(emptyList(), HistoryPageEnd.MORE)).tail)
    }

    @Test
    fun `load more only on an idle, fresh, connected list`() {
        val ready = EventHistoryState(initial = LCEState.Content(Unit))

        assertTrue(ready.canLoadMore())
        assertFalse(EventHistoryState().canLoadMore())
        assertFalse(ready.copy(tail = HistoryTail.Loading(0, 10)).canLoadMore())
        assertFalse(ready.copy(tail = HistoryTail.End).canLoadMore())
        assertFalse(ready.copy(tail = HistoryTail.Error).canLoadMore())
        assertFalse(ready.copy(connection = HistoryConnection.DISCONNECTED).canLoadMore())
        assertFalse(ready.copy(initial = LCEState.Content(Unit, isUpdating = true)).canLoadMore())
    }
}
