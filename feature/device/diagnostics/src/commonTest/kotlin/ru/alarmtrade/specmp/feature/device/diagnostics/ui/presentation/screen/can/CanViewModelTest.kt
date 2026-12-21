package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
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
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession

@OptIn(ExperimentalCoroutinesApi::class)
class CanViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val sessionRepository = FakeDeviceSessionRepository()
    private val repository = FakeCanDiagnosticsRepository()
    private val viewModels = mutableListOf<CanViewModel>()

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

    private fun TestScope.viewModel(): CanViewModel {
        val session =
            testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.BLE)
        val vm = CanViewModel(session, repository, testDispatchers(dispatcher)).also { viewModels += it }
        subscription = backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()
        return vm
    }

    private var subscription: Job? = null

    private fun CanViewModel.status(command: CanCommand) = state.value.status(command)

    @Test
    fun `safe command is sent at once and shows sent until it fades`() = test {
        val vm = viewModel()
        repository.gate = CompletableDeferred()

        vm.onCommand(CanCommand.LOCK_DOORS)
        runCurrent()
        assertEquals(DiagnosticsCommandStatus.SENDING, vm.status(CanCommand.LOCK_DOORS))

        repository.gate?.complete(Unit)
        runCurrent()
        assertEquals(listOf(CanCommand.LOCK_DOORS), repository.sent)
        assertEquals(DiagnosticsCommandStatus.SENT, vm.status(CanCommand.LOCK_DOORS))

        advanceTimeBy(3_000)
        runCurrent()
        assertEquals(DiagnosticsCommandStatus.SENT, vm.status(CanCommand.LOCK_DOORS))

        advanceTimeBy(501)
        runCurrent()
        assertEquals(DiagnosticsCommandStatus.IDLE, vm.status(CanCommand.LOCK_DOORS))
    }

    @Test
    fun `repeated tap while sending is ignored`() = test {
        val vm = viewModel()
        repository.gate = CompletableDeferred()

        vm.onCommand(CanCommand.LOCK_DOORS)
        runCurrent()
        vm.onCommand(CanCommand.LOCK_DOORS)
        runCurrent()

        assertEquals(1, repository.sent.size)
    }

    @Test
    fun `unsupported reply stays until the next tap`() = test {
        val vm = viewModel()
        repository.reply = Response.Success(CanCommandReply.UNSUPPORTED)

        vm.onCommand(CanCommand.UNLOCK_DOORS)
        runCurrent()
        advanceTimeBy(10_000)
        runCurrent()

        assertEquals(DiagnosticsCommandStatus.UNSUPPORTED, vm.status(CanCommand.UNLOCK_DOORS))
    }

    @Test
    fun `error reply is shown as failed`() = test {
        val vm = viewModel()
        repository.reply = Response.Error(IllegalStateException("no answer"))

        vm.onCommand(CanCommand.CAN_BLOCK)
        runCurrent()

        assertEquals(DiagnosticsCommandStatus.FAILED, vm.status(CanCommand.CAN_BLOCK))
    }

    @Test
    fun `no reply in time is shown as failed`() = test {
        val vm = viewModel()
        repository.gate = CompletableDeferred()

        vm.onCommand(CanCommand.CAN_BLOCK)
        runCurrent()
        advanceTimeBy(15_001)
        runCurrent()

        assertEquals(DiagnosticsCommandStatus.FAILED, vm.status(CanCommand.CAN_BLOCK))
    }

    @Test
    fun `dangerous command asks for confirmation before sending`() = test {
        val vm = viewModel()

        vm.onCommand(CanCommand.OPEN_WINDOWS)
        runCurrent()
        assertEquals(CanCommand.OPEN_WINDOWS, vm.state.value.confirm)
        assertEquals(emptyList(), repository.sent)

        vm.onConfirm()
        runCurrent()
        assertNull(vm.state.value.confirm)
        assertEquals(listOf(CanCommand.OPEN_WINDOWS), repository.sent)
    }

    @Test
    fun `dismissed confirmation sends nothing`() = test {
        val vm = viewModel()

        vm.onCommand(CanCommand.HORN_500_MS)
        runCurrent()
        vm.onConfirmDismiss()
        runCurrent()

        assertNull(vm.state.value.confirm)
        assertEquals(emptyList(), repository.sent)
    }

    @Test
    fun `windows, sunroof, mirrors, horn and sound indication need confirmation`() {
        val dangerous = CanCommand.entries.filter { it.caution() != null }.toSet()
        assertEquals(
            setOf(
                CanCommand.OPEN_WINDOWS,
                CanCommand.CLOSE_WINDOWS,
                CanCommand.CLOSE_SUNROOF,
                CanCommand.FOLD_MIRRORS,
                CanCommand.UNFOLD_MIRRORS,
                CanCommand.HORN_100_MS,
                CanCommand.HORN_500_MS,
                CanCommand.SOUND_INDICATION_1,
                CanCommand.SOUND_INDICATION_2,
            ),
            dangerous,
        )
    }

    @Test
    fun `every command is in exactly one row`() {
        CanCommand.entries.forEach { command ->
            assertEquals(1, CanRow.entries.count { command in it.commands }, command.name)
        }
    }

    @Test
    fun `link loss returns a sending button to idle`() = test {
        val vm = viewModel()
        repository.gate = CompletableDeferred()

        vm.onCommand(CanCommand.LOCK_DOORS)
        runCurrent()
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()

        assertEquals(DiagnosticsCommandStatus.IDLE, vm.status(CanCommand.LOCK_DOORS))
    }

    @Test
    fun `command started before the tab is hidden reaches its result`() = test {
        val vm = viewModel()
        repository.gate = CompletableDeferred()
        vm.onCommand(CanCommand.LOCK_DOORS)
        runCurrent()

        subscription?.cancel()
        advanceTimeBy(6_000)
        repository.gate?.complete(Unit)
        runCurrent()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()

        assertEquals(listOf(CanCommand.LOCK_DOORS), repository.sent)
        assertEquals(DiagnosticsCommandStatus.SENT, vm.status(CanCommand.LOCK_DOORS))
    }
}
