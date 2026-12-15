package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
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
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.idlespeed.IdleSpeedSaveResult
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.toDiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testAlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession

@OptIn(ExperimentalCoroutinesApi::class)
class IdleSpeedViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val sessionRepository = FakeDeviceSessionRepository()
    private val repository = FakeIdleSpeedRepository()
    private val viewModels = mutableListOf<IdleSpeedViewModel>()
    private var collector: Job? = null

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

    private fun TestScope.viewModel(): IdleSpeedViewModel {
        val session = testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.BLE)
        val vm = IdleSpeedViewModel(session, repository, testDispatchers(dispatcher)).also { viewModels += it }
        collector = backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()
        return vm
    }

    private fun TestScope.emit(rpm: Int) {
        repository.emit(rpm)
        runCurrent()
    }

    @Test
    fun `waits for the first rpm without a save button`() = test {
        val vm = viewModel()
        assertNull(vm.state.value.rpm)
        assertFalse(vm.state.value.canSave)
        assertFalse(vm.state.value.invalidRpm)
        assertEquals(1, repository.active)
        assertEquals(testAlarmDevice.toDiagnosticsDevice(), vm.state.value.device)

        emit(780)
        assertEquals(780, vm.state.value.rpm)
        assertTrue(vm.state.value.canSave)
    }

    @Test
    fun `zero rpm is invalid and cannot be saved`() = test {
        val vm = viewModel()
        emit(0)
        assertTrue(vm.state.value.invalidRpm)

        vm.onSave()
        runCurrent()
        assertNull(vm.state.value.confirmRpm)
    }

    @Test
    fun `a failed poll keeps the last rpm`() = test {
        val vm = viewModel()
        emit(790)
        repository.fail()
        runCurrent()
        assertEquals(790, vm.state.value.rpm)
    }

    @Test
    fun `save asks for confirmation with the current rpm`() = test {
        val vm = viewModel()
        emit(780)
        vm.onSave()
        runCurrent()
        assertEquals(780, vm.state.value.confirmRpm)

        emit(800)
        assertEquals(780, vm.state.value.confirmRpm)

        vm.onDismissConfirm()
        runCurrent()
        assertNull(vm.state.value.confirmRpm)
        assertEquals(0, repository.saves)
    }

    @Test
    fun `confirmed save writes and marks the saved rpm`() = test {
        val vm = viewModel()
        emit(780)
        vm.onSave()
        runCurrent()
        val pending = CompletableDeferred<Response<IdleSpeedSaveResult>>()
        repository.pendingReply = pending

        vm.onConfirm()
        runCurrent()
        assertTrue(vm.state.value.saving)
        assertNull(vm.state.value.confirmRpm)

        pending.complete(Response.Success(IdleSpeedSaveResult.SAVED))
        runCurrent()
        assertFalse(vm.state.value.saving)
        assertEquals(780, vm.state.value.savedRpm)
        assertEquals(IdleSpeedResult.Saved(780), vm.state.value.result)
        assertEquals(1, repository.saves)
    }

    @Test
    fun `rejected or failed save reports an error and keeps the previous mark`() = test {
        val vm = viewModel()
        emit(780)
        vm.onSave()
        vm.onConfirm()
        runCurrent()
        assertEquals(780, vm.state.value.savedRpm)

        repository.reply = Response.Success(IdleSpeedSaveResult.REJECTED)
        emit(820)
        vm.onSave()
        vm.onConfirm()
        runCurrent()
        assertEquals(IdleSpeedResult.Failed, vm.state.value.result)
        assertEquals(780, vm.state.value.savedRpm)

        repository.reply = Response.Error(IllegalStateException("no reply"))
        vm.onSave()
        vm.onConfirm()
        runCurrent()
        assertEquals(IdleSpeedResult.Failed, vm.state.value.result)
    }

    @Test
    fun `unanswered save times out`() = test {
        val vm = viewModel()
        emit(780)
        repository.pendingReply = CompletableDeferred()
        vm.onSave()
        vm.onConfirm()
        runCurrent()
        assertTrue(vm.state.value.saving)

        advanceTimeBy(16_000)
        runCurrent()
        assertFalse(vm.state.value.saving)
        assertEquals(IdleSpeedResult.Failed, vm.state.value.result)
    }

    @Test
    fun `lost link resets rpm and stops saving, reconnect polls again`() = test {
        val vm = viewModel()
        emit(780)
        repository.pendingReply = CompletableDeferred()
        vm.onSave()
        vm.onConfirm()
        runCurrent()

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        assertNull(vm.state.value.rpm)
        assertFalse(vm.state.value.saving)
        assertEquals(0, repository.active)

        sessionRepository.link.value = DeviceLinkState.READY
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(2, repository.subscriptions)
        assertEquals(1, repository.active)
    }

    @Test
    fun `stops polling when the screen stops observing`() = test {
        viewModel()
        collector?.cancel()
        advanceTimeBy(6_000)
        runCurrent()
        assertEquals(0, repository.active)
    }
}
