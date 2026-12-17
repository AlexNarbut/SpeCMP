package ru.alarmtrade.specmp.feature.device.eventhistory.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.ReadEventsHistoryPageRequest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEventKind
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageEnd
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageItem
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.FakeEventHistoryDataSource
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.realJournal
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.toDeviceState

class SpecialistEventHistoryRepositoryTest {

    private val dataSource = FakeEventHistoryDataSource(realJournal.map { it.toDeviceState() })
    private val repository = SpecialistEventHistoryRepository(dataSource)

    private suspend fun read(fromStart: Boolean, count: Int = 10) = repository.page(fromStart, count).toList()

    private fun List<Response<HistoryPageItem>>.items() = map { assertIs<Response.Success<HistoryPageItem>>(it).value }

    private fun List<HistoryPageItem>.titles() = filterIsInstance<HistoryPageItem.Event>().map { it.event.title }

    @Test
    fun `reads a page with the request as given, events one by one in block order, end last`() = runTest {
        val items = read(fromStart = true).items()

        assertEquals(listOf(ReadEventsHistoryPageRequest(fromStart = true, count = 10)), dataSource.requests)
        assertEquals(realJournal.take(10).map { it.title }, items.titles())
        assertEquals(HistoryEventKind.ALARM, (items.first() as HistoryPageItem.Event).event.kind)
        assertEquals(HistoryPageItem.End(HistoryPageEnd.MORE), items.last())
        assertEquals(11, items.size)
    }

    @Test
    fun `journal end and interruption are passed through`() = runTest {
        dataSource.journal = realJournal.take(3).map { it.toDeviceState() }
        assertEquals(HistoryPageItem.End(HistoryPageEnd.JOURNAL_END), read(fromStart = true).items().last())

        dataSource.faults[2] = FakeEventHistoryDataSource.Fault.Interrupt(delivered = 1)
        val cut = read(fromStart = true).items()
        assertEquals(HistoryPageItem.End(HistoryPageEnd.INTERRUPTED), cut.last())
        assertEquals(1, cut.titles().size)
    }

    @Test
    fun `sdk error after some events keeps them and ends with the error`() = runTest {
        val failure = IllegalStateException("timeout")
        dataSource.faults[1] = FakeEventHistoryDataSource.Fault.Error(failure, delivered = 2)

        val responses = read(fromStart = false)

        assertEquals(realJournal.take(2).map { it.title }, responses.dropLast(1).items().titles())
        assertSame(failure, assertIs<Response.Error>(responses.last()).exception)
        assertEquals(listOf(ReadEventsHistoryPageRequest(fromStart = false, count = 10)), dataSource.requests)
    }

    @Test
    fun `unavailable interactor is an error`() = runTest {
        dataSource.unavailable = true

        assertIs<Response.Error>(read(fromStart = true).single())
    }
}
