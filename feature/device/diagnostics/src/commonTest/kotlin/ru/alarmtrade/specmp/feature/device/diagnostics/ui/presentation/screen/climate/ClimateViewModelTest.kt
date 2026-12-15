package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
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
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateControl
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateSnapshot
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.TEMPERATURE_CONTROL
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession

@OptIn(ExperimentalCoroutinesApi::class)
class ClimateViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val sessionRepository = FakeDeviceSessionRepository()
    private val repository = FakeClimateRepository()
    private val time = TestTimeSource()
    private val viewModels = mutableListOf<ClimateViewModel>()
    private var collector: Job? = null

    private val steeringOn = ClimateControl(ClimateFunction.STEERING_HEATING, ClimateAction.ON)
    private val steeringOff = ClimateControl(ClimateFunction.STEERING_HEATING, ClimateAction.OFF)
    private val comfortUp = ClimateControl(ClimateFunction.COMFORT, ClimateAction.WINDOWS_UP)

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

    private fun TestScope.viewModel(): ClimateViewModel {
        val session =
            testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.BLE)
        val vm = ClimateViewModel(session, repository, testDispatchers(dispatcher), -128..127, time).also {
            viewModels +=
                it
        }
        collector = backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()
        return vm
    }

    private fun TestScope.emit(state: ClimateSnapshot) {
        repository.emit(state)
        runCurrent()
    }

    @Test
    fun `waits for the first snapshot, commands are available while loading`() = test {
        val vm = viewModel()
        assertTrue(vm.state.value.loading)
        assertEquals(1, repository.active)

        vm.onCommand(comfortUp)
        runCurrent()
        assertEquals(listOf<ClimateCommand>(ClimateCommand.Switch(comfortUp)), repository.sent)

        emit(snapshot(seatHeating = 2))
        assertFalse(vm.state.value.loading)
        assertEquals(snapshot(seatHeating = 2), vm.state.value.snapshot)
    }

    @Test
    fun `reports the snapshot age and stale status after ten seconds`() = test {
        val vm = viewModel()
        emit(snapshot())
        assertFalse(vm.state.value.stale)

        time += 4.seconds
        advanceTimeBy(1_100)
        runCurrent()
        assertEquals(4, vm.state.value.receivedSecondsAgo)
        assertFalse(vm.state.value.stale)

        time += 10.seconds
        advanceTimeBy(1_100)
        runCurrent()
        assertTrue(vm.state.value.stale)

        emit(snapshot())
        assertEquals(0, vm.state.value.receivedSecondsAgo)
        assertFalse(vm.state.value.stale)
    }

    @Test
    fun `stops polling when the screen stops observing`() = test {
        viewModel()
        collector?.cancel()
        advanceTimeBy(6_000)
        runCurrent()
        assertEquals(0, repository.active)
    }

    @Test
    fun `sending blocks a repeat tap, then shows sent and waits for the status change`() = test {
        val vm = viewModel()
        emit(snapshot())
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate

        vm.onCommand(steeringOn)
        runCurrent()
        assertEquals(DiagnosticsCommandStatus.SENDING, vm.state.value.command(steeringOn))
        vm.onCommand(steeringOn)
        runCurrent()
        assertEquals(1, repository.sent.size)

        gate.complete(Unit)
        runCurrent()
        assertEquals(DiagnosticsCommandStatus.SENT, vm.state.value.command(steeringOn))
        assertTrue(ClimateFunction.STEERING_HEATING in vm.state.value.awaiting)

        emit(snapshot())
        assertTrue(ClimateFunction.STEERING_HEATING in vm.state.value.awaiting)

        emit(snapshot(steering = true))
        assertFalse(ClimateFunction.STEERING_HEATING in vm.state.value.awaiting)
        assertTrue(ClimateFunction.STEERING_HEATING in vm.state.value.highlighted)

        advanceTimeBy(4_000)
        runCurrent()
        assertTrue(vm.state.value.highlighted.isEmpty())
        assertEquals(DiagnosticsCommandStatus.IDLE, vm.state.value.command(steeringOn))
    }

    @Test
    fun `stops waiting for a status that does not change`() = test {
        val vm = viewModel()
        emit(snapshot(steering = true))
        vm.onCommand(steeringOn)
        runCurrent()
        assertTrue(ClimateFunction.STEERING_HEATING in vm.state.value.awaiting)

        advanceTimeBy(11_000)
        runCurrent()
        assertTrue(vm.state.value.awaiting.isEmpty())
        assertTrue(vm.state.value.highlighted.isEmpty())
    }

    @Test
    fun `commands without status do not wait`() = test {
        val vm = viewModel()
        emit(snapshot())
        vm.onCommand(comfortUp)
        runCurrent()
        assertEquals(DiagnosticsCommandStatus.SENT, vm.state.value.command(comfortUp))
        assertTrue(vm.state.value.awaiting.isEmpty())
    }

    @Test
    fun `unsupported stays until the next command of the row`() = test {
        val vm = viewModel()
        emit(snapshot())
        repository.reply = Response.Success(ClimateCommandReply.UNSUPPORTED)

        vm.onCommand(steeringOn)
        runCurrent()
        advanceTimeBy(30_000)
        runCurrent()
        assertEquals(DiagnosticsCommandStatus.UNSUPPORTED, vm.state.value.command(steeringOn))
        assertTrue(vm.state.value.awaiting.isEmpty())

        repository.reply = Response.Success(ClimateCommandReply.SUPPORTED)
        vm.onCommand(steeringOff)
        runCurrent()
        assertEquals(DiagnosticsCommandStatus.IDLE, vm.state.value.command(steeringOn))
        assertEquals(DiagnosticsCommandStatus.SENT, vm.state.value.command(steeringOff))
    }

    @Test
    fun `no answer from the unit is failed`() = test {
        val vm = viewModel()
        emit(snapshot())
        repository.reply = Response.Error(IllegalStateException("timeout"))

        vm.onCommand(steeringOn)
        runCurrent()
        assertEquals(DiagnosticsCommandStatus.FAILED, vm.state.value.command(steeringOn))
    }

    @Test
    fun `temperature input validates the full signed byte range and sends`() = test {
        val vm = viewModel()
        emit(snapshot(temperature = 21))

        vm.onTemperatureOpen()
        runCurrent()
        assertEquals(TemperatureInput("21"), vm.state.value.temperatureInput)

        vm.onTemperatureChange("128")
        vm.onTemperatureSubmit()
        runCurrent()
        assertEquals(true, vm.state.value.temperatureInput?.error)
        assertTrue(repository.sent.isEmpty())

        vm.onTemperatureChange("-128")
        runCurrent()
        assertEquals(TemperatureInput("-128"), vm.state.value.temperatureInput)
        vm.onTemperatureSubmit()
        runCurrent()
        assertNull(vm.state.value.temperatureInput)
        assertEquals(listOf<ClimateCommand>(ClimateCommand.SetTemperature(-128)), repository.sent)
        assertEquals(DiagnosticsCommandStatus.SENT, vm.state.value.command(TEMPERATURE_CONTROL))
        assertNotNull(vm.state.value.awaiting[ClimateFunction.CLIMATE])

        emit(snapshot(temperature = -128))
        assertTrue(ClimateFunction.CLIMATE in vm.state.value.highlighted)
    }

    @Test
    fun `empty or malformed temperature is an input error`() = test {
        val vm = viewModel()
        vm.onTemperatureOpen()
        runCurrent()
        assertEquals(TemperatureInput(""), vm.state.value.temperatureInput)
        vm.onTemperatureSubmit()
        runCurrent()
        assertEquals(true, vm.state.value.temperatureInput?.error)

        vm.onTemperatureChange("2-2a")
        runCurrent()
        assertEquals(TemperatureInput("22"), vm.state.value.temperatureInput)

        vm.onTemperatureDismiss()
        runCurrent()
        assertNull(vm.state.value.temperatureInput)
        assertTrue(repository.sent.isEmpty())
    }

    @Test
    fun `connection loss resets to loading and restarts polling after reconnect`() = test {
        val vm = viewModel()
        emit(snapshot())
        repository.gate = CompletableDeferred()
        vm.onCommand(steeringOn)
        runCurrent()

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        assertTrue(vm.state.value.loading)
        assertEquals(DiagnosticsCommandStatus.IDLE, vm.state.value.command(steeringOn))
        assertEquals(0, repository.active)

        sessionRepository.link.value = DeviceLinkState.READY
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(1, repository.active)
    }
}
