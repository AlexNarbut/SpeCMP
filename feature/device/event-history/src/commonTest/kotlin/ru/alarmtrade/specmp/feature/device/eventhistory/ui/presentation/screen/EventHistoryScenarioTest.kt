package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.ReadEventsHistoryPageRequest
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.device.eventhistory.data.repository.SpecialistEventHistoryRepository
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.FakeEventHistoryDataSource
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.FakeEventHistoryDataSource.Fault
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.JournalRecord
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.realJournal
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.toDeviceState
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.EventHistoryError
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession

/**
 * Сценарии целиком: настоящие VM, репозиторий и маппер, настоящая сессия блока; подменён только источник над SDK
 * (`FakeEventHistoryDataSource` с настоящими SDK-моделями из [realJournal]). UI здесь — вызовы `onLoadMore`, как
 * их делает список у конца или когда он не заполняет экран.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EventHistoryScenarioTest {

    private val dispatcher = StandardTestDispatcher()
    private val sessionRepository = FakeDeviceSessionRepository()
    private val dataSource = FakeEventHistoryDataSource(realJournal.map { it.toDeviceState() })
    private val viewModels = mutableListOf<EventHistoryViewModel>()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun test(block: suspend TestScope.() -> Unit): TestResult = runTest(dispatcher) {
        try {
            block()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun TestScope.viewModel(): EventHistoryViewModel {
        val session = testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.BLE)
        val vm = EventHistoryViewModel(
            session,
            SpecialistEventHistoryRepository(dataSource),
            testDispatchers(dispatcher),
        )
            .also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()
        return vm
    }

    private val EventHistoryViewModel.screen: ScreenText get() = state.value.screen()

    private fun TestScope.loadMore(vm: EventHistoryViewModel) {
        vm.onLoadMore()
        runCurrent()
    }

    /** Список «докручивают» до конца, пока VM готова дать следующую порцию. */
    private fun TestScope.scrollToEnd(vm: EventHistoryViewModel) {
        while (vm.state.value.tail == HistoryTail.Idle) loadMore(vm)
    }

    private fun TestScope.loseLink() {
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
    }

    private fun TestScope.restoreLink() {
        sessionRepository.link.value = DeviceLinkState.READY
        advanceTimeBy(RECONNECT_WAIT)
        runCurrent()
    }

    @Test
    fun `whole journal is read by portions of 10 up to its end, days grouped across portions`() = test {
        val vm = viewModel()

        assertEquals(ScreenText("content", expectedRows(realJournal.take(10)), HistoryTail.Idle, CONNECTED), vm.screen)
        assertEquals(listOf(first), dataSource.requests)

        scrollToEnd(vm)

        assertEquals(ScreenText("content", expectedRows(realJournal), HistoryTail.End, CONNECTED), vm.screen)
        assertEquals(listOf(first, next, next, next), dataSource.requests)
        val headers = vm.screen.rows.filter { it.startsWith("##") }
        assertEquals(listOf("## 2026-12-17", "## 2026-12-16", "## 2026-12-15"), headers)
    }

    @Test
    fun `portion in progress shows the counter, repeated requests are ignored`() = test {
        val vm = viewModel()
        dataSource.gate = CompletableDeferred()

        repeat(3) { loadMore(vm) }

        assertEquals(HistoryTail.Loading(loaded = 0, total = 10), vm.screen.tail)
        assertEquals(listOf(first, next), dataSource.requests)

        dataSource.gate?.complete(Unit)
        runCurrent()

        assertEquals(expectedRows(realJournal.take(20)), vm.screen.rows)
        assertEquals(HistoryTail.Idle, vm.screen.tail)
    }

    @Test
    fun `events of a later portion come into the list one by one with the counter`() = test {
        val vm = viewModel()
        dataSource.hold = CompletableDeferred()
        dataSource.holdAfter = 4

        loadMore(vm)

        assertEquals(expectedRows(realJournal.take(14)), vm.screen.rows, "days are grouped as events come")
        assertEquals(HistoryTail.Loading(loaded = 4, total = 10), vm.screen.tail)
        loadMore(vm)
        assertEquals(listOf(first, next), dataSource.requests, "no second read while a portion is coming")

        dataSource.hold?.complete(Unit)
        runCurrent()

        assertEquals(expectedRows(realJournal.take(20)), vm.screen.rows)
        assertEquals(HistoryTail.Idle, vm.screen.tail)
    }

    @Test
    fun `first portion without a list shows events as they come with the counter`() = test {
        dataSource.gate = CompletableDeferred()
        dataSource.hold = CompletableDeferred()
        dataSource.holdAfter = 3
        val vm = viewModel()

        assertEquals(ScreenText("loading", emptyList(), HistoryTail.Loading(0, 10), CONNECTED), vm.screen)

        dataSource.gate?.complete(Unit)
        runCurrent()

        assertEquals(
            ScreenText("content", expectedRows(realJournal.take(3)), HistoryTail.Loading(3, 10), CONNECTED),
            vm.screen,
        )
        loadMore(vm)
        assertEquals(listOf(first), dataSource.requests)

        dataSource.hold?.complete(Unit)
        runCurrent()

        assertEquals(ScreenText("content", expectedRows(realJournal.take(10)), HistoryTail.Idle, CONNECTED), vm.screen)
    }

    @Test
    fun `sdk error in the middle of the first portion keeps what came with retry`() = test {
        dataSource.faults[1] = Fault.Error(IllegalStateException("timeout"), delivered = 3)

        val vm = viewModel()

        assertEquals(ScreenText("content", expectedRows(realJournal.take(3)), HistoryTail.Error, CONNECTED), vm.screen)

        vm.onRetry()
        runCurrent()

        assertEquals(listOf(first, next), dataSource.requests)
        assertEquals(expectedRows(realJournal.take(13)), vm.screen.rows)
    }

    @Test
    fun `lost link in the middle of the first portion keeps what came, return rereads from the start`() = test {
        dataSource.hold = CompletableDeferred()
        dataSource.holdAfter = 3
        val vm = viewModel()

        loseLink()

        assertEquals(
            ScreenText("content", expectedRows(realJournal.take(3)), HistoryTail.Idle, DISCONNECTED),
            vm.screen,
        )

        dataSource.hold = null
        restoreLink()

        assertEquals(ScreenText("content", expectedRows(realJournal.take(10)), HistoryTail.Idle, CONNECTED), vm.screen)
        assertEquals(listOf(first, first), dataSource.requests)
    }

    @Test
    fun `reread over the old list replaces it only when the portion ends`() = test {
        val vm = viewModel()
        dataSource.journal = (listOf(newest) + realJournal).map { it.toDeviceState() }
        dataSource.hold = CompletableDeferred()
        dataSource.holdAfter = 5

        vm.onRefresh()
        runCurrent()

        assertEquals(
            ScreenText("content updating", expectedRows(realJournal.take(10)), HistoryTail.Idle, CONNECTED),
            vm.screen,
            "no counter over the old list",
        )

        dataSource.hold?.complete(Unit)
        runCurrent()

        assertEquals(
            ScreenText("content", expectedRows(listOf(newest) + realJournal.take(9)), HistoryTail.Idle, CONNECTED),
            vm.screen,
        )
    }

    @Test
    fun `portion cut by the unit keeps what came, retry continues from the same place without gaps`() = test {
        dataSource.faults[2] = Fault.Interrupt(delivered = 4)
        val vm = viewModel()

        scrollToEnd(vm)

        assertEquals(ScreenText("content", expectedRows(realJournal.take(14)), HistoryTail.Error, CONNECTED), vm.screen)
        loadMore(vm)
        assertEquals(listOf(first, next), dataSource.requests, "no auto load after a cut")

        vm.onRetry()
        runCurrent()
        scrollToEnd(vm)

        assertEquals(ScreenText("content", expectedRows(realJournal), HistoryTail.End, CONNECTED), vm.screen)
        assertEquals(listOf(first, next, next, next), dataSource.requests)
    }

    @Test
    fun `sdk error on a later portion is the same tail error with retry`() = test {
        dataSource.faults[3] = Fault.Error(IllegalStateException("timeout"))
        val vm = viewModel()

        scrollToEnd(vm)
        assertEquals(ScreenText("content", expectedRows(realJournal.take(20)), HistoryTail.Error, CONNECTED), vm.screen)

        vm.onRetry()
        runCurrent()
        scrollToEnd(vm)

        assertEquals(expectedRows(realJournal), vm.screen.rows)
    }

    @Test
    fun `lost link during a portion keeps the list, return rereads from the start`() = test {
        val vm = viewModel()
        loadMore(vm)
        dataSource.gate = CompletableDeferred()
        loadMore(vm)
        assertEquals(HistoryTail.Loading(0, 10), vm.screen.tail)

        loseLink()

        assertEquals(
            ScreenText("content", expectedRows(realJournal.take(20)), HistoryTail.Idle, DISCONNECTED),
            vm.screen,
        )
        loadMore(vm)
        vm.onRefresh()
        vm.onRetry()
        runCurrent()
        assertEquals(listOf(first, next, next), dataSource.requests, "nothing is read without the unit")

        dataSource.gate = CompletableDeferred()
        restoreLink()

        assertEquals(
            ScreenText("content updating", expectedRows(realJournal.take(20)), HistoryTail.Idle, CONNECTED),
            vm.screen,
            "old list stays until the first portion comes",
        )
        dataSource.gate?.complete(Unit)
        runCurrent()

        assertEquals(ScreenText("content", expectedRows(realJournal.take(10)), HistoryTail.Idle, CONNECTED), vm.screen)
        assertEquals(listOf(first, next, next, first), dataSource.requests)
    }

    @Test
    fun `lost link before the first portion waits for the unit and then reads`() = test {
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        val vm = viewModel()

        assertEquals(ScreenText("loading", emptyList(), HistoryTail.Idle, DISCONNECTED), vm.screen)
        assertEquals(emptyList(), dataSource.requests)

        restoreLink()

        assertEquals(ScreenText("content", expectedRows(realJournal.take(10)), HistoryTail.Idle, CONNECTED), vm.screen)
    }

    @Test
    fun `refresh during a portion cancels it and rereads from the start, old list visible meanwhile`() = test {
        val vm = viewModel()
        dataSource.gate = CompletableDeferred()
        loadMore(vm)

        vm.onRefresh()
        runCurrent()

        assertEquals(
            ScreenText("content updating", expectedRows(realJournal.take(10)), HistoryTail.Idle, CONNECTED),
            vm.screen,
        )
        loadMore(vm)
        assertEquals(listOf(first, next, first), dataSource.requests, "no load more while refreshing")

        dataSource.journal = (listOf(newest) + realJournal).map { it.toDeviceState() }
        dataSource.gate?.complete(Unit)
        runCurrent()

        assertEquals(
            ScreenText("content", expectedRows(listOf(newest) + realJournal.take(9)), HistoryTail.Idle, CONNECTED),
            vm.screen,
        )
    }

    @Test
    fun `failed refresh keeps the old list, stops loading more, retry refreshes again`() = test {
        val vm = viewModel()
        dataSource.faults[2] = Fault.Error(IllegalStateException("timeout"))

        vm.onRefresh()
        runCurrent()

        val failed = ScreenText(
            "content updateError ${EventHistoryError.LOAD_FAILED}",
            expectedRows(realJournal.take(10)),
            HistoryTail.Idle,
            CONNECTED,
        )
        assertEquals(failed, vm.screen)
        loadMore(vm)
        assertEquals(listOf(first, first), dataSource.requests, "cursor is reset, old list is not continued")

        vm.onRetry()
        runCurrent()

        assertEquals(ScreenText("content", expectedRows(realJournal.take(10)), HistoryTail.Idle, CONNECTED), vm.screen)
        assertEquals(listOf(first, first, first), dataSource.requests)
    }

    @Test
    fun `empty journal is the empty state`() = test {
        dataSource.journal = emptyList()

        val vm = viewModel()
        loadMore(vm)

        assertEquals(ScreenText("content", emptyList(), HistoryTail.End, CONNECTED), vm.screen)
        assertEquals(listOf(first), dataSource.requests)
    }

    @Test
    fun `first load error is the error screen, retry reads`() = test {
        dataSource.faults[1] = Fault.Error(IllegalStateException("timeout"))

        val vm = viewModel()

        assertEquals(
            ScreenText("error ${EventHistoryError.LOAD_FAILED}", emptyList(), HistoryTail.Idle, CONNECTED),
            vm.screen,
        )
        loadMore(vm)
        assertEquals(listOf(first), dataSource.requests)

        vm.onRetry()
        runCurrent()

        assertEquals(ScreenText("content", expectedRows(realJournal.take(10)), HistoryTail.Idle, CONNECTED), vm.screen)
    }

    @Test
    fun `refresh on the error screen reads like retry`() = test {
        dataSource.faults[1] = Fault.Error(IllegalStateException("timeout"))
        val vm = viewModel()

        vm.onRefresh()
        runCurrent()

        assertEquals(ScreenText("content", expectedRows(realJournal.take(10)), HistoryTail.Idle, CONNECTED), vm.screen)
        assertEquals(listOf(first, first), dataSource.requests)
    }

    @Test
    fun `first portion cut before any event is the error screen, not an empty journal`() = test {
        dataSource.faults[1] = Fault.Interrupt(delivered = 0)

        val vm = viewModel()

        assertEquals("error ${EventHistoryError.LOAD_FAILED}", vm.screen.initial)
    }

    @Test
    fun `first portion cut after some events shows them with retry`() = test {
        dataSource.faults[1] = Fault.Interrupt(delivered = 3)

        val vm = viewModel()
        vm.onRetry()
        runCurrent()

        assertEquals(expectedRows(realJournal.take(13)), vm.screen.rows)
        assertEquals(listOf(first, next), dataSource.requests)
    }

    @Test
    fun `selected event survives refresh by value, second click clears it`() = test {
        val vm = viewModel()

        vm.onEventClick(3)
        runCurrent()
        assertEquals("3 Постановка под охрану", vm.screen.selected)

        dataSource.journal = (listOf(newest) + realJournal).map { it.toDeviceState() }
        vm.onRefresh()
        runCurrent()
        assertEquals("4 Постановка под охрану", vm.screen.selected)

        vm.onEventClick(4)
        runCurrent()
        assertEquals(null, vm.screen.selected)

        vm.onEventClick(99)
        runCurrent()
        assertEquals(null, vm.screen.selected, "id outside the list is ignored")
    }

    @Test
    fun `opened event stays open when it is not in the reread list, row selection is gone`() = test {
        val vm = viewModel()
        loadMore(vm)
        vm.onEventClick(15)
        runCurrent()
        val opened = vm.state.value.selectedEvent

        loseLink()
        restoreLink()

        assertEquals("null ${realJournal[15].title}", vm.screen.selected)
        assertEquals(opened, vm.state.value.selectedEvent)
        assertEquals(expectedRows(realJournal.take(10)), vm.screen.rows)

        vm.onEventClick(2)
        runCurrent()
        assertEquals("2 ${realJournal[2].title}", vm.screen.selected, "another row opens normally")
    }

    @Test
    fun `opened event that comes again in a later portion gets its row back`() = test {
        val vm = viewModel()
        loadMore(vm)
        vm.onEventClick(12)
        runCurrent()

        vm.onRefresh()
        runCurrent()
        assertEquals("null ${realJournal[12].title}", vm.screen.selected)

        loadMore(vm)

        assertEquals("12 ${realJournal[12].title}", vm.screen.selected)
    }

    @Test
    fun `opened event moved by new events gets its new id after reconnect`() = test {
        val vm = viewModel()
        vm.onEventClick(3)
        runCurrent()
        dataSource.journal = (listOf(newest) + realJournal).map { it.toDeviceState() }

        loseLink()
        restoreLink()

        assertEquals("4 Постановка под охрану", vm.screen.selected)
    }

    @Test
    fun `selection clear closes a kept event too`() = test {
        val vm = viewModel()
        loadMore(vm)
        vm.onEventClick(15)
        vm.onRefresh()
        runCurrent()

        vm.onSelectionClear()
        runCurrent()

        assertEquals(null, vm.state.value.selectedEvent)
        assertEquals(null, vm.state.value.selectedId)
    }

    @Test
    fun `header shows the connected unit`() = test {
        val vm = viewModel()

        assertEquals("DX4G", vm.state.value.deviceName)
        assertEquals(77L, vm.state.value.systemId)
    }

    @Test
    fun `selection clear`() = test {
        val vm = viewModel()
        vm.onEventClick(0)
        vm.onSelectionClear()
        runCurrent()

        assertEquals(null, vm.screen.selected)
    }

    private companion object {
        const val RECONNECT_WAIT = 5_000L
        val CONNECTED = HistoryConnection.CONNECTED
        val DISCONNECTED = HistoryConnection.DISCONNECTED
        val first = ReadEventsHistoryPageRequest(fromStart = true, count = 10)
        val next = ReadEventsHistoryPageRequest(fromStart = false, count = 10)
        val newest = JournalRecord("2026-12-17T09:00:00", 0x02, 1, "Снятие с охраны", "По команде с брелока")
    }
}
