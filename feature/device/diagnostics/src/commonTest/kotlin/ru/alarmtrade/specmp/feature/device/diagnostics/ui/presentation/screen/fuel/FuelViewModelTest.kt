package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel

import androidx.lifecycle.ViewModelStore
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
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FakeFuelCalibrationRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FakeFuelCalibrationSessionController
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationReadiness
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.testFuelLevels
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession

@OptIn(ExperimentalCoroutinesApi::class)
class FuelViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val sessionRepository = FakeDeviceSessionRepository()
    private val repository = FakeFuelCalibrationRepository()
    private val controller = FakeFuelCalibrationSessionController()
    private val viewModels = mutableListOf<FuelViewModel>()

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

    private fun TestScope.viewModel(): FuelViewModel {
        val session =
            testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.BLE)
        val vm = FuelViewModel(session, repository, controller, testDispatchers(dispatcher), testFuelLevels)
            .also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()
        return vm
    }

    private fun TestScope.started(): FuelViewModel = viewModel().apply {
        onStartCalibration()
        runCurrent()
    }

    @Test
    fun `starts idle with thirteen levels and no notice`() = test {
        val state = viewModel().state.value
        assertEquals(13, state.levels.size)
        assertFalse(state.active)
        assertFalse(state.checking)
        assertNull(state.notice)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `ready block opens level picking`() = test {
        val vm = started()
        assertTrue(vm.state.value.active)
        assertFalse(vm.state.value.checking)
        assertNull(vm.state.value.notice)
        assertEquals(listOf("prepare"), repository.calls)
    }

    @Test
    fun `shows checking while the block is asked`() = test {
        repository.gate = CompletableDeferred()
        val vm = started()
        assertTrue(vm.state.value.checking)

        vm.onStartCalibration()
        runCurrent()
        assertEquals(listOf("prepare"), repository.calls)

        repository.gate?.complete(Unit)
        runCurrent()
        assertFalse(vm.state.value.checking)
        assertTrue(vm.state.value.active)
    }

    @Test
    fun `engine off - error, stays on the intro`() = test {
        repository.readiness = Response.Success(FuelCalibrationReadiness.ENGINE_NOT_STARTED)
        val vm = started()
        assertFalse(vm.state.value.active)
        assertEquals(FuelNotice.EngineNotStarted, vm.state.value.notice)
    }

    @Test
    fun `program mode - block taken out, second tap starts calibration`() = test {
        repository.readiness = Response.Success(FuelCalibrationReadiness.PROGRAM_MODE_EXITED)
        val vm = started()
        assertFalse(vm.state.value.active)
        assertEquals(FuelNotice.ProgramModeExited, vm.state.value.notice)

        repository.readiness = Response.Success(FuelCalibrationReadiness.READY)
        vm.onStartCalibration()
        runCurrent()
        assertTrue(vm.state.value.active)
        assertNull(vm.state.value.notice)
        assertEquals(listOf("prepare", "prepare"), repository.calls)
    }

    @Test
    fun `check error - generic failure`() = test {
        repository.readiness = Response.Error(IllegalStateException("no telemetry"))
        val vm = started()
        assertFalse(vm.state.value.active)
        assertEquals(FuelNotice.Failed, vm.state.value.notice)
    }

    @Test
    fun `add without a level does nothing`() = test {
        val vm = started()
        vm.onAdd()
        runCurrent()
        assertEquals(listOf("prepare"), repository.calls)
    }

    @Test
    fun `add sends level index and confirms with percent`() = test {
        val vm = started()
        vm.onLevelSelect(6)
        runCurrent()
        vm.onAdd()
        runCurrent()
        assertEquals("calibrate:ADD:6", repository.calls.last())
        assertEquals(FuelNotice.Saved(FuelCalibrationAction.ADD, 50), vm.state.value.notice)
        assertNull(vm.state.value.sending)
    }

    @Test
    fun `delete sends level index and confirms`() = test {
        val vm = started()
        vm.onLevelSelect(9)
        runCurrent()
        vm.onDelete()
        runCurrent()
        assertEquals("calibrate:DELETE:9", repository.calls.last())
        assertEquals(FuelNotice.Saved(FuelCalibrationAction.DELETE, 75), vm.state.value.notice)
    }

    @Test
    fun `while sending repeat taps and level change are ignored`() = test {
        val vm = started()
        vm.onLevelSelect(0)
        runCurrent()
        repository.gate = CompletableDeferred()
        vm.onAdd()
        runCurrent()
        assertEquals(FuelCalibrationAction.ADD, vm.state.value.sending)

        vm.onAdd()
        vm.onDelete()
        vm.onLevelSelect(12)
        runCurrent()
        assertEquals(listOf("prepare", "calibrate:ADD:0"), repository.calls)
        assertEquals(0, vm.state.value.selected?.index)

        repository.gate?.complete(Unit)
        runCurrent()
        assertNull(vm.state.value.sending)
    }

    @Test
    fun `unsupported answer - unsupported notice`() = test {
        repository.reply = Response.Success(FuelCalibrationReply.UNSUPPORTED)
        val vm = started()
        vm.onLevelSelect(1)
        runCurrent()
        vm.onAdd()
        runCurrent()
        assertEquals(FuelNotice.Unsupported, vm.state.value.notice)
    }

    @Test
    fun `no answer - generic failure`() = test {
        repository.reply = Response.Error(IllegalStateException("timeout"))
        val vm = started()
        vm.onLevelSelect(1)
        runCurrent()
        vm.onDelete()
        runCurrent()
        assertEquals(FuelNotice.Failed, vm.state.value.notice)
    }

    @Test
    fun `unknown level index is ignored`() = test {
        val vm = started()
        vm.onLevelSelect(13)
        runCurrent()
        assertNull(vm.state.value.selected)
    }

    @Test
    fun `link loss stops sending but keeps the picked level`() = test {
        val vm = started()
        vm.onLevelSelect(3)
        runCurrent()
        repository.gate = CompletableDeferred()
        vm.onAdd()
        runCurrent()

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        assertNull(vm.state.value.sending)
        assertEquals(3, vm.state.value.selected?.index)
        assertTrue(vm.state.value.active)
    }

    @Test
    fun `leaving the screen resets programming levels`() = test {
        val vm = viewModel()
        val store = ViewModelStore()
        store.put("fuel", vm)
        store.clear()
        assertEquals(1, controller.finished)
    }
}
