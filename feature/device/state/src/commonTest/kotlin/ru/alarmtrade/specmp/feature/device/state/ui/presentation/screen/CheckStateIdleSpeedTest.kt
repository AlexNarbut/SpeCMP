package ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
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
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.FakeHandsFreeSettings
import ru.alarmtrade.specmp.core.testing.FakeSpeaker
import ru.alarmtrade.specmp.core.testing.FakeSpecialistSettingsStore
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ProgramModeEntry
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ServicePinCooldown
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDisarmRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeProgramModeRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession
import ru.alarmtrade.specmp.feature.device.state.domain.model.Autostart
import ru.alarmtrade.specmp.feature.device.state.domain.model.CommandReply
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState
import ru.alarmtrade.specmp.feature.device.state.ui.FakeDeviceStateRepository
import ru.alarmtrade.specmp.feature.device.state.ui.vehicle

@OptIn(ExperimentalCoroutinesApi::class)
class CheckStateIdleSpeedTest {

    private val dispatcher = StandardTestDispatcher()
    private val sessionRepository = FakeDeviceSessionRepository()
    private val repository = FakeDeviceStateRepository()
    private val time = TestTimeSource()
    private val viewModels = mutableListOf<CheckStateViewModel>()
    private val effects = mutableListOf<CheckStateEffect>()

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

    private fun TestScope.viewModel(vehicle: VehicleState, fastMount: Boolean = false): CheckStateViewModel {
        val session = testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.BLE)
        val programMode = FakeProgramModeRepository()
        val cooldown = ServicePinCooldown(time)
        val vm = CheckStateViewModel(
            session,
            repository,
            ProgramModeEntry(session, programMode, cooldown),
            programMode,
            cooldown,
            FakeDisarmRepository(),
            testDispatchers(dispatcher),
            FakeSpeaker(),
            FakeHandsFreeSettings(enabled = false),
            FakeSpecialistSettingsStore(),
            fastMount,
            time,
        ).also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        runCurrent()
        emit(vehicle)
        return vm
    }

    private fun TestScope.emit(vehicle: VehicleState) {
        repository.emit(vehicle)
        runCurrent()
    }

    private fun running(rpm: Int?) =
        vehicle(engine = EngineInfo(EngineStatus.RUNNING, temperature = 80, rpm = rpm, autostart = Autostart.Enabled))

    private fun TestScope.opened(rpm: Int = 820, fastMount: Boolean = false): CheckStateViewModel {
        val vm = viewModel(running(rpm), fastMount)
        vm.onCommand(StateCommand.SAVE_IDLE_SPEED)
        runCurrent()
        assertEquals(CheckStateDialog.IdleSpeed(), vm.state.value.dialog)
        assertTrue(repository.sent.isEmpty())
        return vm
    }

    private fun TestScope.save(vm: CheckStateViewModel) {
        vm.onIdleSpeedSave()
        runCurrent()
    }

    private fun CheckStateViewModel.sheet() = assertIs<CheckStateDialog.IdleSpeed>(state.value.dialog)

    private fun finished(outcome: CommandOutcome) =
        CheckStateEffect.CommandFinished(StateCommand.SAVE_IDLE_SPEED, outcome)

    @Test
    fun `stopped engine or missing revs block the command with a toast`() = test {
        val vm = viewModel(vehicle())
        val reason = CheckStateEffect.IdleSpeedBlocked(IdleSpeedBlocker.ENGINE_OFF)

        vm.onCommand(StateCommand.SAVE_IDLE_SPEED)
        runCurrent()
        assertEquals(listOf<CheckStateEffect>(reason), effects)

        for (rpm in listOf(null, 0)) {
            emit(running(rpm))
            vm.onCommand(StateCommand.SAVE_IDLE_SPEED)
            runCurrent()
        }
        assertEquals(List<CheckStateEffect>(3) { reason }, effects)
        assertNull(vm.state.value.dialog)
        assertTrue(repository.sent.isEmpty())
    }

    @Test
    fun `stale data blocks the command`() = test {
        val vm = viewModel(running(820))
        makeStale()

        vm.onCommand(StateCommand.SAVE_IDLE_SPEED)
        runCurrent()

        assertEquals(CheckStateEffect.IdleSpeedBlocked(IdleSpeedBlocker.STALE), effects.single())
        assertNull(vm.state.value.dialog)
    }

    private fun TestScope.makeStale() {
        time += 11.seconds
        advanceTimeBy(1_100)
        runCurrent()
    }

    @Test
    fun `saving keeps the result in the sheet and marks the gauge`() = test {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val vm = opened()

        save(vm)
        assertEquals(CheckStateDialog.IdleSpeed(saving = true), vm.state.value.dialog)
        assertEquals(StateCommand.SAVE_IDLE_SPEED, vm.state.value.pending)
        save(vm)
        assertEquals(listOf(StateCommand.SAVE_IDLE_SPEED), repository.sent)

        emit(running(790))
        gate.complete(Unit)
        advanceTimeBy(4_000)
        runCurrent()
        assertEquals(CheckStateDialog.IdleSpeed(result = CommandOutcome.DONE), vm.state.value.dialog)
        assertEquals(820, vm.state.value.savedIdleSpeed)
        assertEquals(CommandStatus.Idle, vm.state.value.status(StateCommand.SAVE_IDLE_SPEED))
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `rejection and timeout stay in the sheet and can be repeated`() = test {
        repository.reply = Response.Success(CommandReply.REJECTED)
        val vm = opened()
        save(vm)
        assertEquals(CommandOutcome.REJECTED, vm.sheet().result)

        repository.gate = CompletableDeferred()
        save(vm)
        assertEquals(CheckStateDialog.IdleSpeed(saving = true), vm.state.value.dialog)
        // Снимки идут раз в 3 с: за тайм-аут команды данные не устаревают.
        advanceTimeBy(15_100)
        runCurrent()
        assertEquals(CheckStateDialog.IdleSpeed(result = CommandOutcome.NO_REPLY), vm.state.value.dialog)
        assertNull(vm.state.value.savedIdleSpeed)

        repository.gate = null
        repository.reply = Response.Success(CommandReply.DONE)
        save(vm)
        assertEquals(CommandOutcome.DONE, vm.sheet().result)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `without a link the sheet reports no link`() = test {
        val vm = viewModel(running(820))
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        vm.onCommand(StateCommand.SAVE_IDLE_SPEED)
        runCurrent()

        save(vm)

        assertEquals(CommandOutcome.NO_LINK, vm.sheet().result)
        assertTrue(repository.sent.isEmpty())
    }

    @Test
    fun `result after closing the sheet goes to the snackbar and retry saves again`() = test {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        repository.reply = Response.Success(CommandReply.REJECTED)
        val vm = opened()
        save(vm)
        vm.onDialogDismiss()
        runCurrent()
        assertNull(vm.state.value.dialog)

        gate.complete(Unit)
        runCurrent()
        assertEquals(finished(CommandOutcome.REJECTED), effects.single())
        assertNull(vm.state.value.dialog)

        repository.reply = Response.Success(CommandReply.DONE)
        vm.onRetry(StateCommand.SAVE_IDLE_SPEED)
        runCurrent()
        assertEquals(finished(CommandOutcome.DONE), effects.last())
        assertEquals(820, vm.state.value.savedIdleSpeed)
    }

    @Test
    fun `retry checks the engine again`() = test {
        val vm = viewModel(vehicle())

        vm.onRetry(StateCommand.SAVE_IDLE_SPEED)
        runCurrent()

        assertEquals(CheckStateEffect.IdleSpeedBlocked(IdleSpeedBlocker.ENGINE_OFF), effects.single())
        assertTrue(repository.sent.isEmpty())
    }

    @Test
    fun `engine stopped under the open sheet blocks saving and keeps the sheet`() = test {
        val vm = opened()
        emit(vehicle())

        save(vm)

        assertEquals(CheckStateDialog.IdleSpeed(), vm.state.value.dialog)
        assertEquals(IdleSpeedBlocker.ENGINE_OFF, vm.state.value.blocker(StateCommand.SAVE_IDLE_SPEED))
        assertTrue(repository.sent.isEmpty())
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `lost link closes the sheet`() = test {
        repository.gate = CompletableDeferred()
        val vm = opened()
        save(vm)

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()

        assertNull(vm.state.value.dialog)
        assertNull(vm.state.value.pending)
        assertNull(vm.state.value.savedIdleSpeed)
    }

    @Test
    fun `quick install saves too, before the trunk command and outside the pult`() = test {
        val vm = opened(fastMount = true)
        val commands = vm.state.value.commands
        val index = commands.indexOfFirst { it.command == StateCommand.SAVE_IDLE_SPEED }
        assertEquals(StateCommand.OPEN_TRUNK, commands[index + 1].command)
        assertEquals(CommandUi(StateCommand.SAVE_IDLE_SPEED, sheet = true), commands[index])

        save(vm)
        assertEquals(CommandOutcome.DONE, vm.sheet().result)
    }

    @Test
    fun `unusual revs are still saved`() = test {
        for (rpm in listOf(450, 1340)) {
            val vm = opened(rpm)
            save(vm)
            assertEquals(rpm, vm.state.value.savedIdleSpeed)
            repository.sent.clear()
        }
    }
}
