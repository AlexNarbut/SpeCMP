package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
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
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterPhase
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterStatus
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession

@OptIn(ExperimentalCoroutinesApi::class)
class HeaterViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val sessionRepository = FakeDeviceSessionRepository()
    private val repository = FakeHeaterRepository()
    private val viewModels = mutableListOf<HeaterViewModel>()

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

    private fun TestScope.viewModel(): HeaterViewModel {
        val session = testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.BLE)
        val vm = HeaterViewModel(session, repository, testDispatchers(dispatcher)).also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()
        return vm
    }

    private fun TestScope.emit(status: HeaterStatus) {
        repository.emit(status)
        runCurrent()
    }

    private fun TestScope.act(action: () -> Unit) {
        action()
        runCurrent()
    }

    @Test
    fun `waits for the first status, then shows it`() = test {
        val vm = viewModel()
        assertNull(vm.state.value.heater)
        assertEquals(1, repository.active)

        emit(heater(HeaterPhase.FLAME, errors = listOf(12)))
        val shown = vm.state.value.heater
        assertEquals(HeaterPhase.FLAME, shown?.phase)
        assertEquals(listOf(12), shown?.errors?.toList())
    }

    @Test
    fun `a failed poll keeps the last status`() = test {
        val vm = viewModel()
        emit(heater(HeaterPhase.IGNITION))
        repository.fail()
        runCurrent()
        assertEquals(HeaterPhase.IGNITION, vm.state.value.heater?.phase)
    }

    @Test
    fun `start waits for the new status and clears the notice when the heater is on`() = test {
        val vm = viewModel()
        emit(heater())
        act(vm::onToggle)
        assertEquals(listOf(HeaterCommand.START), repository.sent)
        assertEquals(HeaterNotice.Waiting(on = true), vm.state.value.notice)
        assertTrue(vm.state.value.toggleBlocked)

        act(vm::onToggle)
        assertEquals(1, repository.sent.size)

        emit(heater(HeaterPhase.IGNITION))
        assertNull(vm.state.value.notice)
        assertNull(vm.state.value.pending)
    }

    @Test
    fun `stop is sent for a running heater`() = test {
        val vm = viewModel()
        emit(heater(HeaterPhase.FLAME))
        act(vm::onToggle)
        assertEquals(listOf(HeaterCommand.STOP), repository.sent)
        assertEquals(HeaterNotice.Waiting(on = false), vm.state.value.notice)
    }

    @Test
    fun `no new status in 30 seconds is an error`() = test {
        val vm = viewModel()
        emit(heater())
        act(vm::onToggle)
        advanceTimeBy(29_000)
        assertEquals(HeaterNotice.Waiting(on = true), vm.state.value.notice)
        advanceTimeBy(1_001)
        assertEquals(HeaterNotice.Failed, vm.state.value.notice)
    }

    @Test
    fun `rejected or failed command is an error`() = test {
        val vm = viewModel()
        emit(heater())
        repository.reply = Response.Success(HeaterCommandReply.REJECTED)
        act(vm::onToggle)
        assertEquals(HeaterNotice.Failed, vm.state.value.notice)

        repository.reply = Response.Error(IllegalStateException("no link"))
        act(vm::onToggle)
        assertEquals(HeaterNotice.Failed, vm.state.value.notice)
        assertNull(vm.state.value.pending)
    }

    @Test
    fun `clear errors shows the result for 3,5 seconds`() = test {
        val vm = viewModel()
        emit(heater(errors = listOf(12, 34)))
        act(vm::onClearErrors)
        assertEquals(listOf(HeaterCommand.CLEAR_ERRORS), repository.sent)
        assertEquals(HeaterNotice.Cleared, vm.state.value.notice)

        advanceTimeBy(3_501)
        assertNull(vm.state.value.notice)
    }

    @Test
    fun `clear errors is ignored without errors or status`() = test {
        val vm = viewModel()
        act(vm::onClearErrors)
        act(vm::onToggle)
        emit(heater())
        act(vm::onClearErrors)
        assertTrue(repository.sent.isEmpty())
    }

    @Test
    fun `lost link drops the status and the notice, reconnect polls again`() = test {
        val vm = viewModel()
        emit(heater())
        act(vm::onToggle)

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        assertNull(vm.state.value.heater)
        assertNull(vm.state.value.notice)
        assertEquals(0, repository.active)

        sessionRepository.link.value = DeviceLinkState.READY
        runCurrent()
        assertEquals(1, repository.active)
        emit(heater(HeaterPhase.FLAME))
        assertEquals(HeaterPhase.FLAME, vm.state.value.heater?.phase)
    }
}
