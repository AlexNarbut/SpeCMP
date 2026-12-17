package ru.alarmtrade.specmp.feature.device.eventhistory.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.ReadEventsHistoryPageRequest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEventKind
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPage
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageEnd
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.FakeEventHistoryDataSource
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.realJournal
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.toDeviceState

class SpecialistEventHistoryRepositoryTest {

    private val dataSource = FakeEventHistoryDataSource(realJournal.map { it.toDeviceState() })
    private val repository = SpecialistEventHistoryRepository(dataSource)

    @Test
    fun `reads a page with the request as given and maps events in block order`() = runTest {
        val page = repository.page(fromStart = true, count = 10).value()

        assertEquals(listOf(ReadEventsHistoryPageRequest(fromStart = true, count = 10)), dataSource.requests)
        assertEquals(realJournal.take(10).map { it.title }, page.events.map { it.title })
        assertEquals(HistoryEventKind.ALARM, page.events.first().kind)
        assertEquals(HistoryPageEnd.MORE, page.end)
    }

    @Test
    fun `journal end and interruption are passed through`() = runTest {
        dataSource.journal = realJournal.take(3).map { it.toDeviceState() }
        assertEquals(HistoryPageEnd.JOURNAL_END, repository.page(fromStart = true, count = 10).value().end)

        dataSource.faults[2] = FakeEventHistoryDataSource.Fault.Interrupt(delivered = 1)
        val cut = repository.page(fromStart = true, count = 10).value()
        assertEquals(HistoryPageEnd.INTERRUPTED, cut.end)
        assertEquals(1, cut.events.size)
    }

    @Test
    fun `sdk error is an error`() = runTest {
        val failure = IllegalStateException("timeout")
        dataSource.faults[1] = FakeEventHistoryDataSource.Fault.Error(failure)

        assertSame(failure, assertIs<Response.Error>(repository.page(fromStart = false, count = 10)).exception)
        assertEquals(listOf(ReadEventsHistoryPageRequest(fromStart = false, count = 10)), dataSource.requests)
    }

    @Test
    fun `unavailable interactor is an error`() = runTest {
        dataSource.unavailable = true

        assertIs<Response.Error>(repository.page(fromStart = true, count = 10))
    }

    private fun Response<HistoryPage>.value(): HistoryPage = assertIs<Response.Success<HistoryPage>>(this).value
}
