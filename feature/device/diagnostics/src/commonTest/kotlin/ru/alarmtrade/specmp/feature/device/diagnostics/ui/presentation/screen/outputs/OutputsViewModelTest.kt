package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.FakeOutputsDiagnosticsRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputPulse
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.testOutputs
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession

@OptIn(ExperimentalCoroutinesApi::class)
class OutputsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val sessionRepository = FakeDeviceSessionRepository()
    private val repository = FakeOutputsDiagnosticsRepository()
    private val viewModels = mutableListOf<OutputsViewModel>()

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

    private fun TestScope.viewModel(subscribed: Boolean = true): OutputsViewModel {
        val session = testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.BLE)
        val vm = OutputsViewModel(session, repository, testDispatchers(dispatcher)).also { viewModels += it }
        if (subscribed) subscribe(vm)
        runCurrent()
        return vm
    }

    private fun TestScope.subscribe(vm: OutputsViewModel): Job =
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }

    private fun TestScope.unsubscribe(subscription: Job) {
        subscription.cancel()
        advanceTimeBy(UNSUBSCRIBED)
        runCurrent()
    }

    private fun TestScope.reconnect() {
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        sessionRepository.link.value = DeviceLinkState.READY
        runCurrent()
    }

    private val OutputsViewModel.loaded get() = assertIs<OutputsContent.Loaded>(state.value.content).outputs

    @Test
    fun `loads outputs of the connected block, default pulse 0,8 s`() = test {
        val vm = viewModel()

        assertEquals(listOf("CH1", "Замок капота", "R1"), vm.loaded.map { it.name })
        assertEquals(listOf(true, false, true), vm.loaded.map { it.technical })
        assertEquals(OutputPulse.DEFAULT, vm.state.value.pulseTenths)
        assertEquals(false, vm.state.value.unlimited)
    }

    @Test
    fun `assigned functions of outputs - as read, channel without settings has none`() = test {
        repository.outputs = Response.Success(
            testOutputs.mapIndexed { i, output ->
                output.copy(functions = listOf(listOf("Сирена", "Выход Бипер"), emptyList(), null)[i])
            },
        )
        val vm = viewModel()

        assertEquals(
            listOf(listOf("Сирена", "Выход Бипер"), emptyList(), null),
            vm.loaded.map {
                it.functions?.toList()
            },
        )
    }

    @Test
    fun `timer channels of outputs - as read, not read - none`() = test {
        repository.outputs = Response.Success(
            testOutputs.mapIndexed { i, output ->
                output.copy(timerChannels = listOf(listOf(1, 2, 3, 5), emptyList(), null)[i])
            },
        )
        val vm = viewModel()

        assertEquals(listOf(listOf(1, 2, 3, 5), emptyList(), null), vm.loaded.map { it.timerChannels?.toList() })
        assertEquals(listOf("1–3, 5", null, null), vm.loaded.map { it.timerChannelsText })
    }

    @Test
    fun `model without outputs description - empty state with the block name`() = test {
        repository.outputs = Response.Success(emptyList())
        val vm = viewModel()

        assertEquals(OutputsContent.Empty("DX4G"), vm.state.value.content)
    }

    @Test
    fun `load error - failed state, retry loads again`() = test {
        repository.outputs = Response.Error(IllegalStateException("no info"))
        val vm = viewModel()
        assertEquals(OutputsContent.Failed, vm.state.value.content)

        repository.outputs = Response.Success(emptyList())
        vm.onRetry()
        runCurrent()
        assertIs<OutputsContent.Empty>(vm.state.value.content)
    }

    @Test
    fun `pulse - sends position and time, counts down and returns to idle`() = test {
        val vm = viewModel()
        vm.onPulsePreset(20)
        runCurrent()

        vm.onOutput(5)
        runCurrent()
        assertEquals(listOf(5 to 20), repository.pulses)
        assertEquals(OutputRun.Timed(20, 20), vm.state.value.row(5).run)

        advanceTimeBy(1_050)
        assertEquals(OutputRun.Timed(10, 20), vm.state.value.row(5).run)

        advanceUntilIdle()
        assertEquals(OutputRowState(), vm.state.value.row(5))
    }

    @Test
    fun `while the output runs a repeated press is ignored`() = test {
        val vm = viewModel()
        vm.onOutput(0)
        runCurrent()
        vm.onOutput(0)
        runCurrent()

        assertEquals(1, repository.pulses.size)
    }

    @Test
    fun `while the command is sending a repeated press is ignored`() = test {
        repository.gate = CompletableDeferred()
        val vm = viewModel()
        vm.onOutput(0)
        runCurrent()
        assertEquals(DiagnosticsCommandStatus.SENDING, vm.state.value.row(0).status)

        vm.onOutput(0)
        runCurrent()
        assertEquals(1, repository.pulses.size)
    }

    @Test
    fun `unlimited - sends zero, keeps the output on, the next press turns it off with the same command`() = test {
        val vm = viewModel()
        vm.onUnlimitedChange(true)
        runCurrent()

        vm.onOutput(11)
        runCurrent()
        assertEquals(OutputRun.Unlimited, vm.state.value.row(11).run)

        advanceTimeBy(60_000)
        assertEquals(OutputRun.Unlimited, vm.state.value.row(11).run)

        vm.onOutput(11)
        runCurrent()
        assertEquals(listOf(11 to 0, 11 to 0), repository.pulses)
        assertEquals(OutputRowState(), vm.state.value.row(11))
    }

    @Test
    fun `an output left on keeps turning off even if unlimited was switched off`() = test {
        val vm = viewModel()
        vm.onUnlimitedChange(true)
        vm.onOutput(0)
        runCurrent()
        vm.onUnlimitedChange(false)
        vm.onOutput(0)
        runCurrent()

        assertEquals(listOf(0 to 0, 0 to 0), repository.pulses)
    }

    @Test
    fun `turning off that failed keeps the output on with the error`() = test {
        val vm = viewModel()
        vm.onUnlimitedChange(true)
        vm.onOutput(0)
        runCurrent()

        repository.reply = Response.Error(IllegalStateException("timeout"))
        vm.onOutput(0)
        runCurrent()

        assertEquals(OutputRowState(DiagnosticsCommandStatus.FAILED, OutputRun.Unlimited), vm.state.value.row(0))
    }

    @Test
    fun `unsupported - error status, nothing runs`() = test {
        repository.reply = Response.Success(OutputCommandReply.UNSUPPORTED)
        val vm = viewModel()
        vm.onOutput(0)
        runCurrent()

        assertEquals(OutputRowState(DiagnosticsCommandStatus.UNSUPPORTED), vm.state.value.row(0))
    }

    @Test
    fun `no answer - failed status after the timeout`() = test {
        repository.gate = CompletableDeferred()
        val vm = viewModel()
        vm.onOutput(0)
        advanceTimeBy(16_000)

        assertEquals(DiagnosticsCommandStatus.FAILED, vm.state.value.row(0).status)
    }

    @Test
    fun `lost connection while sending - the button returns to idle`() = test {
        repository.gate = CompletableDeferred()
        val vm = viewModel()
        vm.onOutput(0)
        runCurrent()

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()

        assertEquals(DiagnosticsCommandStatus.IDLE, vm.state.value.row(0).status)
    }

    @Test
    fun `pulse time - steps by 0,1 s within 0,1 to 20 s`() = test {
        val vm = viewModel()
        vm.onPulsePreset(2)
        vm.onPulseStep(-1)
        vm.onPulseStep(-1)
        runCurrent()
        assertEquals(OutputPulse.MIN, vm.state.value.pulseTenths)

        vm.onPulsePreset(199)
        vm.onPulseStep(1)
        vm.onPulseStep(1)
        runCurrent()
        assertEquals(OutputPulse.MAX, vm.state.value.pulseTenths)
    }

    @Test
    fun `exact time input - valid value applies, invalid shows the error`() = test {
        val vm = viewModel()
        vm.onTimeEdit("0,8")
        vm.onTimeTextChange("25")
        vm.onTimeConfirm()
        runCurrent()
        assertEquals(TimeInput("25", error = true), vm.state.value.timeInput)

        vm.onTimeTextChange("12,5")
        vm.onTimeConfirm()
        runCurrent()
        assertNull(vm.state.value.timeInput)
        assertEquals(125, vm.state.value.pulseTenths)
    }

    @Test
    fun `exact time input is closed while unlimited is on`() = test {
        val vm = viewModel()
        vm.onUnlimitedChange(true)
        vm.onTimeEdit("0,8")
        runCurrent()

        assertNull(vm.state.value.timeInput)
    }

    @Test
    fun `reconnect to the same block keeps the list and the running outputs`() = test {
        val vm = viewModel()
        vm.onUnlimitedChange(true)
        vm.onOutput(0)
        runCurrent()

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        sessionRepository.link.value = DeviceLinkState.READY
        runCurrent()

        assertEquals(2, repository.loads)
        assertEquals(OutputRun.Unlimited, vm.state.value.row(0).run)
        assertTrue(vm.loaded.isNotEmpty())
    }

    @Test
    fun `tab hidden - reconnect does not load`() = test {
        val vm = viewModel(subscribed = false)
        val tab = subscribe(vm)
        runCurrent()
        assertEquals(1, repository.loads)

        unsubscribe(tab)
        reconnect()

        assertEquals(1, repository.loads)
    }

    @Test
    fun `tab shown again without reconnect - loads once`() = test {
        val vm = viewModel(subscribed = false)
        assertEquals(0, repository.loads)

        val tab = subscribe(vm)
        runCurrent()
        unsubscribe(tab)
        subscribe(vm)
        runCurrent()

        assertEquals(1, repository.loads)
        assertTrue(vm.loaded.isNotEmpty())
    }

    @Test
    fun `tab shown again without reconnect after an empty list - does not load`() = test {
        repository.outputs = Response.Success(emptyList())
        val vm = viewModel(subscribed = false)
        val tab = subscribe(vm)
        runCurrent()
        unsubscribe(tab)

        subscribe(vm)
        runCurrent()

        assertEquals(1, repository.loads)
        assertIs<OutputsContent.Empty>(vm.state.value.content)
    }

    @Test
    fun `tab shown again after reconnect - loads again`() = test {
        val vm = viewModel(subscribed = false)
        val tab = subscribe(vm)
        runCurrent()
        unsubscribe(tab)
        reconnect()

        subscribe(vm)
        runCurrent()

        assertEquals(2, repository.loads)
    }

    @Test
    fun `tab shown again after a load error - loads again`() = test {
        repository.outputs = Response.Error(IllegalStateException("no info"))
        val vm = viewModel(subscribed = false)
        val tab = subscribe(vm)
        runCurrent()
        assertEquals(OutputsContent.Failed, vm.state.value.content)
        unsubscribe(tab)

        repository.outputs = Response.Success(testOutputs)
        subscribe(vm)
        runCurrent()

        assertEquals(2, repository.loads)
        assertTrue(vm.loaded.isNotEmpty())
    }

    private companion object {
        val UNSUBSCRIBED = 6.seconds
    }
}
