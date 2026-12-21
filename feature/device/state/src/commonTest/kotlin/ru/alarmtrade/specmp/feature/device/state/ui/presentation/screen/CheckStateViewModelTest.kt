package ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen

import androidx.lifecycle.ViewModelStore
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.jetbrains.compose.resources.getString
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlockedException
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlocker
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_format_alarm
import ru.alarmtrade.specmp.core.localization.resources.devicestate_zones_format_chip
import ru.alarmtrade.specmp.core.speech.SpeechMode
import ru.alarmtrade.specmp.core.testing.FakeHandsFreeSettings
import ru.alarmtrade.specmp.core.testing.FakeSpeaker
import ru.alarmtrade.specmp.core.testing.FakeSpecialistSettingsStore
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ProgramModeResult
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ProgramModeEntry
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ServicePinCooldown
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDisarmRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeProgramModeRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession
import ru.alarmtrade.specmp.feature.device.state.domain.model.Autostart
import ru.alarmtrade.specmp.feature.device.state.domain.model.CommandReply
import ru.alarmtrade.specmp.feature.device.state.domain.model.DeviceEventKind
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.HeaterInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.SecurityState
import ru.alarmtrade.specmp.feature.device.state.domain.model.SimBalance
import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState
import ru.alarmtrade.specmp.feature.device.state.domain.model.Zone
import ru.alarmtrade.specmp.feature.device.state.domain.model.ZoneValue
import ru.alarmtrade.specmp.feature.device.state.ui.FakeDeviceStateRepository
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.components.label
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.components.text
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.components.zoneValueRes
import ru.alarmtrade.specmp.feature.device.state.ui.vehicle

@OptIn(ExperimentalCoroutinesApi::class)
class CheckStateViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val sessionRepository = FakeDeviceSessionRepository()
    private val repository = FakeDeviceStateRepository()
    private val programMode = FakeProgramModeRepository()
    private val disarm = FakeDisarmRepository()
    private val time = TestTimeSource()
    private val cooldown = ServicePinCooldown(time)
    private val viewModels = mutableListOf<CheckStateViewModel>()
    private val speaker = FakeSpeaker()
    private val handsFree = FakeHandsFreeSettings(enabled = true)
    private val effects = mutableListOf<CheckStateEffect>()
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

    private val specialistSettings = FakeSpecialistSettingsStore(holdDuration = HoldDuration.LONG)

    private fun TestScope.viewModel(fastMount: Boolean = false): CheckStateViewModel {
        val dispatchers = testDispatchers(dispatcher)
        val session =
            testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.BLE)
        val entry = ProgramModeEntry(session, programMode, cooldown)
        val vm = CheckStateViewModel(
            session,
            repository,
            entry,
            programMode,
            cooldown,
            disarm,
            dispatchers,
            speaker,
            handsFree,
            specialistSettings,
            fastMount,
            time,
        )
            .also { viewModels += it }
        collector = backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        runCurrent()
        return vm
    }

    @Test
    fun `hold time follows the app settings`() = runTest(dispatcher) {
        assertEquals(HoldDuration.LONG, viewModel().state.value.holdDuration)
    }

    private val heater = HeaterInfo(on = false, temperature = 18, voltage = 12f, powerPercent = 0, hasErrors = false)

    @Test
    fun `heater is offered and sent even when the unit reports nothing about it`() = test {
        val vm = viewModel()
        emit(vehicle())
        assertNull(vehicle().heater)
        assertEquals(StateCommand.HEATER_ON, vm.state.value.pultCommands.last().command)
        assertNull(vm.state.value.blocker(StateCommand.HEATER_ON))

        vm.onCommand(StateCommand.HEATER_ON)
        runCurrent()
        assertEquals(listOf(StateCommand.HEATER_ON), repository.sent.toList())
    }

    @Test
    fun `paired commands keep one place and follow the vehicle`() = test {
        val vm = viewModel()
        emit(vehicle().copy(serviceMode = true, heater = heater.copy(on = true)))

        assertEquals(
            listOf(
                StateCommand.ARM,
                StateCommand.DISARM,
                StateCommand.START_ENGINE,
                StateCommand.SERVICE_MODE_OFF,
                StateCommand.HEATER_OFF,
            ),
            vm.state.value.pultCommands.map { it.command },
        )
    }

    @Test
    fun `replaced and swapped buttons are saved in order, reset brings the defaults back`() = test {
        val vm = viewModel()
        emit(vehicle())
        vm.onSetupOpen()
        vm.onSetupPick(PultButton.SERVICE_MODE)
        vm.onSetupPick(PultButton.PANIC)
        runCurrent()
        assertEquals(ButtonSetup(placed = PultButton.PANIC), vm.state.value.setup)

        vm.onSetupPick(PultButton.ARM)
        vm.onSetupPick(PultButton.HEATER)
        runCurrent()
        val expected =
            listOf(PultButton.HEATER, PultButton.DISARM, PultButton.ENGINE, PultButton.PANIC, PultButton.ARM)
        assertEquals(expected, vm.state.value.buttons)
        assertEquals(expected.map { it.name }, specialistSettings.commandButtons)
        assertEquals(expected, viewModel().state.value.buttons)
        assertTrue(repository.sent.isEmpty())

        vm.onSetupReset()
        vm.onSetupClose()
        runCurrent()
        assertNull(specialistSettings.commandButtons)
        assertEquals(DefaultButtons, vm.state.value.buttons)
        assertNull(vm.state.value.setup)
    }

    @Test
    fun `command picked first waits for a place and a second tap clears the choice`() = test {
        val vm = viewModel()
        vm.onSetupOpen()
        vm.onSetupPick(PultButton.PANIC)
        vm.onSetupPick(PultButton.LIGHT_WAY)
        runCurrent()
        assertEquals(PultButton.LIGHT_WAY, vm.state.value.setup?.selected)
        assertNull(vm.state.value.customButtons)

        vm.onSetupPick(PultButton.LIGHT_WAY)
        runCurrent()
        assertEquals(ButtonSetup(), vm.state.value.setup)
    }

    @Test
    fun `failed save keeps the buttons and the choice`() = test {
        specialistSettings.commandButtonsSaveResponse = Response.Error(IllegalStateException())
        val vm = viewModel()
        vm.onSetupOpen()
        vm.onSetupPick(PultButton.ARM)
        vm.onSetupPick(PultButton.PANIC)
        runCurrent()

        assertNull(vm.state.value.customButtons)
        assertEquals(PultButton.ARM, vm.state.value.setup?.selected)
    }

    @Test
    fun `broken saved buttons fall back to the defaults`() {
        assertNull(parseButtons(listOf("ARM", "DISARM")))
        assertNull(parseButtons(listOf("ARM", "ARM", "DISARM", "PANIC", "TRUNK")))
        assertNull(parseButtons(listOf("ARM", "DISARM", "PANIC", "TRUNK", "UNKNOWN")))
    }

    @Test
    fun `missing commands tell the reason instead of being sent`() = test {
        val vm = viewModel()
        val oneSim = vehicle().let { it.copy(link = it.link.copy(gsmLevel = 3, simCount = 1)) }
        emit(oneSim)
        vm.onCommand(StateCommand.SELECT_SIM)
        emit(oneSim.copy(link = oneSim.link.copy(gsmLevel = null)))
        vm.onCommand(StateCommand.REQUEST_SIM_BALANCE)
        runCurrent()

        assertEquals(
            listOf(CommandBlocker.ONE_SIM, CommandBlocker.NO_GSM)
                .map { CheckStateEffect.CommandBlocked(it) },
            effects.toList(),
        )
        assertTrue(repository.sent.isEmpty())
        assertEquals(CommandBlocker.FAST_MOUNT, missingReason(StateCommand.PROGRAM_MODE_ON, oneSim, fastMount = true))
    }

    private fun TestScope.emit(state: VehicleState) {
        repository.emit(state)
        runCurrent()
    }

    @Test
    fun `waits for the first snapshot without zeros`() = test {
        val vm = viewModel()
        assertTrue(vm.state.value.loading)
        assertEquals(1, repository.active)

        emit(vehicle())
        assertEquals(SecurityState.DISARMED, vm.state.value.vehicle?.security)
        assertEquals(1, vm.state.value.tick)
    }

    @Test
    fun `marks zones changed since the previous snapshot until the next one`() = test {
        val vm = viewModel()
        emit(vehicle())
        assertTrue(vm.state.value.changedZones.isEmpty())

        emit(vehicle(zones = mapOf(Zone.DOOR_FRONT_LEFT to ZoneValue.ON)))
        assertEquals(setOf(Zone.DOOR_FRONT_LEFT), vm.state.value.changedZones)

        emit(vehicle(zones = mapOf(Zone.DOOR_FRONT_LEFT to ZoneValue.ON)))
        assertTrue(vm.state.value.changedZones.isEmpty())
    }

    @Test
    fun `flashes the guard status when security changes`() = test {
        val vm = viewModel()
        emit(vehicle())
        emit(vehicle(security = SecurityState.ARMED))
        assertTrue(vm.state.value.guardChanged)
    }

    @Test
    fun `reports stale data after ten seconds without snapshots`() = test {
        val vm = viewModel()
        emit(vehicle())
        assertNull(vm.state.value.staleSeconds)

        time += 11.seconds
        advanceTimeBy(1_100)
        runCurrent()
        assertEquals(11, vm.state.value.staleSeconds)

        emit(vehicle())
        advanceTimeBy(1_100)
        runCurrent()
        assertNull(vm.state.value.staleSeconds)
    }

    @Test
    fun `stops polling when the screen stops observing`() = test {
        viewModel()
        assertEquals(1, repository.active)

        collector?.cancel()
        advanceTimeBy(6_000)
        runCurrent()
        assertEquals(0, repository.active)
    }

    @Test
    fun `restarts polling after the unit reconnects`() = test {
        viewModel()
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        assertEquals(0, repository.active)

        sessionRepository.link.value = DeviceLinkState.READY
        advanceTimeBy(5_000)
        runCurrent()
        assertEquals(2, repository.subscriptions)
        assertEquals(1, repository.active)
    }

    @Test
    fun `sends a command and reports the result`() = test {
        val vm = viewModel()
        emit(vehicle())

        vm.onCommand(StateCommand.ARM)
        runCurrent()
        assertEquals(listOf(StateCommand.ARM), repository.sent)
        assertNull(vm.state.value.pending)
        assertIs<CommandStatus.Finished>(vm.state.value.status(StateCommand.ARM))
        assertEquals(CheckStateEffect.CommandFinished(StateCommand.ARM, CommandOutcome.DONE), effects.last())

        advanceTimeBy(4_000)
        runCurrent()
        assertEquals(CommandStatus.Idle, vm.state.value.status(StateCommand.ARM))
    }

    @Test
    fun `rejected command is reported as rejected`() = test {
        repository.reply = Response.Success(CommandReply.REJECTED)
        val vm = viewModel()
        emit(vehicle())

        vm.onCommand(StateCommand.OPEN_TRUNK)
        runCurrent()
        assertEquals(CheckStateEffect.CommandFinished(StateCommand.OPEN_TRUNK, CommandOutcome.REJECTED), effects.last())
    }

    @Test
    fun `dangerous commands ask for confirmation first`() = test {
        val vm = viewModel()
        emit(vehicle())

        vm.onCommand(StateCommand.START_ENGINE)
        runCurrent()
        assertEquals(CheckStateDialog.Confirm(StateCommand.START_ENGINE), vm.state.value.dialog)
        assertTrue(repository.sent.isEmpty())

        vm.onConfirm()
        runCurrent()
        assertEquals(listOf(StateCommand.START_ENGINE), repository.sent)
    }

    @Test
    fun `commands follow the engine state`() = test {
        val vm = viewModel()
        emit(vehicle())
        val stopped = vm.state.value.commands.map { it.command }
        assertTrue(StateCommand.START_ENGINE in stopped && StateCommand.STOP_ENGINE !in stopped)

        emit(vehicle(engine = EngineInfo(EngineStatus.RUNNING, 80, 900, Autostart.Running(300))))
        val running = vm.state.value.commands.map { it.command }
        assertTrue(StateCommand.STOP_ENGINE in running && StateCommand.EXTEND_AUTOSTART in running)
        assertTrue(StateCommand.START_ENGINE !in running)
    }

    @Test
    fun `fast mount has no programming mode command`() = test {
        val vm = viewModel(fastMount = true)
        emit(vehicle())
        assertTrue(vm.state.value.commands.none { it.command == StateCommand.PROGRAM_MODE_ON })
    }

    @Test
    fun `fast mount takes the unit out of programming mode once`() = test {
        val vm = viewModel(fastMount = true)
        emit(vehicle(programMode = true))
        emit(vehicle(programMode = true))
        assertEquals(1, programMode.exits)
        assertTrue(vm.state.value.programExiting)
    }

    private fun TestScope.programViewModel(): CheckStateViewModel {
        val vm = viewModel()
        emit(vehicle(programMode = true))
        return vm
    }

    @Test
    fun `pult commands in program mode open the sheet and reach no unit`() = test {
        val vm = programViewModel()
        for (command in listOf(StateCommand.ARM, StateCommand.OPEN_TRUNK, StateCommand.SAVE_IDLE_SPEED)) {
            vm.onDialogDismiss()
            vm.onCommand(command)
            runCurrent()
            assertEquals(CheckStateDialog.ProgramMode(), vm.state.value.dialog)
        }
        assertEquals(0, programMode.exits)
        assertTrue(repository.sent.isEmpty())
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `sim commands in program mode open the sheet too`() = test {
        val vm = viewModel()
        emit(simVehicle(sims = 2).copy(programMode = true))
        vm.onCommand(StateCommand.REQUEST_SIM_BALANCE)
        runCurrent()
        assertEquals(CheckStateDialog.ProgramMode(), vm.state.value.dialog)

        vm.onDialogDismiss()
        vm.onCommand(StateCommand.SELECT_SIM)
        runCurrent()
        assertEquals(CheckStateDialog.ProgramMode(), vm.state.value.dialog)
        assertTrue(repository.sent.isEmpty())
        assertTrue(repository.activeSimRequests.isEmpty())
    }

    @Test
    fun `dangerous command in program mode opens the sheet, not the confirmation`() = test {
        val vm = programViewModel()
        vm.onCommand(StateCommand.START_ENGINE)
        runCurrent()
        assertEquals(CheckStateDialog.ProgramMode(), vm.state.value.dialog)
        assertTrue(repository.sent.isEmpty())
    }

    @Test
    fun `muted command in program mode opens the sheet instead of the reason`() = test {
        specialistSettings.commandButtons = listOf(
            PultButton.ARM,
            PultButton.DISARM,
            PultButton.ENGINE,
            PultButton.SERVICE_MODE,
            PultButton.SELECT_SIM,
        ).map { it.name }
        val vm = programViewModel()
        assertEquals(CommandUi(StateCommand.SELECT_SIM, sheet = true), vm.state.value.pultCommands.last())

        vm.onCommand(StateCommand.SELECT_SIM)
        runCurrent()
        assertEquals(CheckStateDialog.ProgramMode(), vm.state.value.dialog)
        assertTrue(effects.none { it is CheckStateEffect.CommandBlocked })
    }

    @Test
    fun `program mode off in program mode is sent without the sheet`() = test {
        val vm = programViewModel()
        vm.onCommand(StateCommand.PROGRAM_MODE_OFF)
        runCurrent()
        assertNull(vm.state.value.dialog)
        assertEquals(1, programMode.exits)
    }

    @Test
    fun `in program mode every command but the exit opens a sheet`() {
        val commands = commandsFor(vehicle(programMode = true), fastMount = false)
        assertEquals(
            listOf(StateCommand.PROGRAM_MODE_OFF),
            commands.filterNot { it.sheet }.map { it.command },
        )
        assertEquals(
            commandsFor(vehicle(), fastMount = true).map { it.sheet },
            commandsFor(vehicle(programMode = true), fastMount = true).map { it.sheet },
        )
    }

    @Test
    fun `fast mount in program mode has no sheet and exits by itself`() = test {
        val vm = viewModel(fastMount = true)
        emit(vehicle(programMode = true))
        vm.onCommand(StateCommand.ARM)
        runCurrent()
        assertNull(vm.state.value.dialog)
        assertEquals(listOf(StateCommand.ARM), repository.sent)
        assertEquals(1, programMode.exits)
    }

    @Test
    fun `exit from the sheet closes it at once and exits once`() = test {
        val vm = programViewModel()
        vm.onCommand(StateCommand.ARM)
        runCurrent()

        vm.onProgramExit()
        runCurrent()
        assertNull(vm.state.value.dialog)
        assertEquals(1, programMode.exits)
        assertTrue(repository.sent.isEmpty())
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `failed exit brings the sheet back with an error`() = test {
        programMode.exitResult = Response.Error(IllegalStateException("no answer"))
        val vm = programViewModel()
        vm.onCommand(StateCommand.ARM)
        vm.onProgramExit()
        runCurrent()
        assertEquals(CheckStateDialog.ProgramMode(error = true), vm.state.value.dialog)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `lost connection closes the sheet and hides the exit error`() = test {
        val vm = programViewModel()
        vm.onCommand(StateCommand.ARM)
        runCurrent()
        programMode.exitGate = CompletableDeferred()
        vm.onProgramExit()
        runCurrent()
        vm.onCommand(StateCommand.ARM)
        runCurrent()

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        assertNull(vm.state.value.dialog)
        assertTrue(effects.isEmpty())

        sessionRepository.link.value = DeviceLinkState.READY
        advanceTimeBy(5_000)
        emit(vehicle(programMode = true))
        vm.onHeroTap()
        runCurrent()
        assertEquals(CheckStateDialog.ProgramMode(), vm.state.value.dialog)
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `snapshot without program mode closes the sheet and reports it`() = test {
        val vm = programViewModel()
        vm.onHeroTap()
        runCurrent()
        assertEquals(CheckStateDialog.ProgramMode(), vm.state.value.dialog)

        emit(vehicle())
        assertNull(vm.state.value.dialog)
        assertEquals(listOf<CheckStateEffect>(CheckStateEffect.ProgramModeOff), effects.toList())

        emit(vehicle())
        assertEquals(1, effects.size)
    }

    @Test
    fun `hero tap opens stale first, then program, then service`() = test {
        val vm = viewModel()
        emit(vehicle())
        vm.onHeroTap()
        runCurrent()
        assertNull(vm.state.value.dialog)

        emit(vehicle(serviceMode = true))
        vm.onHeroTap()
        runCurrent()
        assertEquals(CheckStateDialog.ServiceMode(), vm.state.value.dialog)

        emit(vehicle(serviceMode = true, programMode = true))
        vm.onHeroTap()
        runCurrent()
        assertEquals(CheckStateDialog.ProgramMode(), vm.state.value.dialog)

        vm.onDialogDismiss()
        emit(vehicle(serviceMode = true, programMode = true).copy(alarm = true))
        vm.onHeroTap()
        runCurrent()
        assertEquals(CheckStateDialog.ServiceMode(), vm.state.value.dialog)

        time += 11.seconds
        advanceTimeBy(1_100)
        runCurrent()
        vm.onHeroTap()
        runCurrent()
        assertEquals(CheckStateDialog.Stale, vm.state.value.dialog)
    }

    @Test
    fun `fast mount hero tap opens neither program nor service sheet`() = test {
        val vm = viewModel(fastMount = true)
        emit(vehicle(serviceMode = true, programMode = true))
        vm.onHeroTap()
        runCurrent()
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `stale sheet closes once data is fresh again`() = test {
        val vm = viewModel()
        emit(vehicle())
        time += 11.seconds
        advanceTimeBy(1_100)
        runCurrent()
        vm.onHeroTap()
        runCurrent()
        assertEquals(CheckStateDialog.Stale, vm.state.value.dialog)

        emit(vehicle())
        advanceTimeBy(1_100)
        runCurrent()
        assertNull(vm.state.value.staleSeconds)
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `service sheet waits for a snapshot without service mode`() = test {
        val vm = viewModel()
        emit(vehicle(serviceMode = true))
        vm.onHeroTap()
        vm.onServiceOff()
        runCurrent()
        assertEquals(listOf(StateCommand.SERVICE_MODE_OFF), repository.sent)
        assertEquals(CheckStateDialog.ServiceMode(busy = true), vm.state.value.dialog)

        emit(vehicle(serviceMode = true))
        assertEquals(CheckStateDialog.ServiceMode(busy = true), vm.state.value.dialog)

        emit(vehicle())
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `busy service sheet can be closed, the command still reports like the pult`() = test {
        repository.reply = Response.Success(CommandReply.REJECTED)
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val vm = viewModel()
        emit(vehicle(serviceMode = true))
        vm.onHeroTap()
        vm.onServiceOff()
        runCurrent()
        assertEquals(CheckStateDialog.ServiceMode(busy = true), vm.state.value.dialog)

        vm.onDialogDismiss()
        runCurrent()
        assertNull(vm.state.value.dialog)
        assertEquals(StateCommand.SERVICE_MODE_OFF, vm.state.value.pending)

        gate.complete(Unit)
        runCurrent()
        assertNull(vm.state.value.dialog)
        assertEquals(
            CheckStateEffect.CommandFinished(StateCommand.SERVICE_MODE_OFF, CommandOutcome.REJECTED),
            effects.last(),
        )
    }

    @Test
    fun `fast mount reports program mode off after the automatic exit`() = test {
        viewModel(fastMount = true)
        emit(vehicle(programMode = true))
        assertEquals(1, programMode.exits)
        emit(vehicle())
        assertEquals(listOf<CheckStateEffect>(CheckStateEffect.ProgramModeOff), effects.toList())
    }

    @Test
    fun `without a link the hero opens no program or service sheet`() = test {
        val vm = viewModel()
        emit(vehicle(serviceMode = true, programMode = true))
        assertTrue(vm.state.value.linked)

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        assertEquals(false, vm.state.value.linked)
        vm.onHeroTap()
        runCurrent()
        assertNull(vm.state.value.dialog)

        sessionRepository.link.value = DeviceLinkState.READY
        runCurrent()
        vm.onHeroTap()
        runCurrent()
        assertEquals(CheckStateDialog.ProgramMode(), vm.state.value.dialog)
    }

    @Test
    fun `failed service off frees the sheet button and reports like the pult`() = test {
        repository.reply = Response.Success(CommandReply.REJECTED)
        val vm = viewModel()
        emit(vehicle(serviceMode = true))
        vm.onHeroTap()
        vm.onServiceOff()
        runCurrent()
        assertEquals(CheckStateDialog.ServiceMode(), vm.state.value.dialog)
        assertEquals(
            CheckStateEffect.CommandFinished(StateCommand.SERVICE_MODE_OFF, CommandOutcome.REJECTED),
            effects.last(),
        )
    }

    @Test
    fun `back with service mode on warns before leaving`() = test {
        val vm = viewModel()
        emit(vehicle(serviceMode = true))

        vm.onBack()
        runCurrent()
        assertEquals(CheckStateDialog.Exit(service = true, program = false), vm.state.value.dialog)

        vm.onExitTurnOff()
        runCurrent()
        assertEquals(listOf(StateCommand.SERVICE_MODE_OFF), repository.sent)
        assertEquals(CheckStateEffect.Close, effects.last())
    }

    @Test
    fun `back without modes leaves at once`() = test {
        val vm = viewModel()
        emit(vehicle())
        vm.onBack()
        runCurrent()
        assertNull(vm.state.value.dialog)
        assertEquals(CheckStateEffect.Close, effects.last())
    }

    @Test
    fun `back right after a command result closes without waiting`() = test {
        val vm = viewModel()
        emit(vehicle())

        vm.onCommand(StateCommand.ARM)
        runCurrent()
        vm.onBack()
        runCurrent()

        assertEquals(
            listOf(CheckStateEffect.CommandFinished(StateCommand.ARM, CommandOutcome.DONE), CheckStateEffect.Close),
            effects.takeLast(2),
        )
    }

    @Test
    fun `fast mount next with open tasks asks to confirm`() = test {
        val vm = viewModel(fastMount = true)
        vm.onNext(notDone = 2, total = 5)
        runCurrent()
        assertEquals(CheckStateDialog.FastFinish(2, 5), vm.state.value.dialog)

        vm.onFinishConfirm()
        runCurrent()
        assertEquals(CheckStateEffect.Next, effects.last())
    }

    @Test
    fun `lost connection during a command marks it as no link`() = test {
        val vm = viewModel()
        emit(vehicle())
        vm.onCommand(StateCommand.ARM)
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        assertNull(vm.state.value.pending)
    }

    @Test
    fun `only fresh events are announced even if the command succeeded or telemetry changes`() = test {
        val arming = eventText(DeviceEventKind.ARMING)
        val disarming = eventText(DeviceEventKind.DISARMING)
        val vm = viewModel()
        val initial = vehicle().copy(event = DeviceEventKind.DISARMING)
        emit(initial)
        vm.onCommand(StateCommand.ARM)
        runCurrent()
        assertTrue(speaker.spoken.isEmpty())

        val armed = vehicle(security = SecurityState.ARMED).copy(event = DeviceEventKind.ARMING)
        emit(armed)
        emit(armed.copy(power = armed.power.copy(voltage = 12f)))
        emit(initial)
        assertEquals(listOf(arming, disarming), speaker.spoken)
    }

    @Test
    fun `alarm interrupts immediately and its zone is not repeated after the pause`() = test {
        val text = runBlocking {
            getString(Strings.string.devicestate_hero_format_alarm, getString(Zone.HOOD.label))
        }
        viewModel()
        emit(vehicle())
        val alarm = vehicle(zones = mapOf(Zone.HOOD to ZoneValue.ALARM)).copy(event = DeviceEventKind.ALARM)
        emit(alarm)
        assertEquals(listOf(text to SpeechMode.FLUSH), speaker.phrases)
        emit(alarm.copy(alarm = true))
        advanceTimeBy(3_000)
        runCurrent()
        assertEquals(listOf(text), speaker.spoken)
    }

    @Test
    fun `alarm flag and main event from separate frames sound once`() = test {
        val text = eventText(DeviceEventKind.ALARM)
        viewModel()
        emit(vehicle())
        emit(vehicle().copy(alarm = true))
        emit(vehicle().copy(alarm = true, event = DeviceEventKind.ALARM))
        assertEquals(listOf(text), speaker.spoken)
    }

    @Test
    fun `trunk event replaces the duplicate zone but retains other changes`() = test {
        val text = eventText(DeviceEventKind.TRUNK_OPEN)
        val brake = zoneText(Zone.BRAKE, ZoneValue.ON)
        viewModel()
        emit(vehicle())
        emit(
            vehicle(zones = mapOf(Zone.TRUNK to ZoneValue.ON, Zone.BRAKE to ZoneValue.ON))
                .copy(event = DeviceEventKind.TRUNK_OPEN),
        )
        advanceTimeBy(3_000)
        runCurrent()
        assertEquals(listOf(text, brake), speaker.spoken)
    }

    @Test
    fun `car state event is silent while its zone change is spoken`() = test {
        val hood = zoneText(Zone.HOOD, ZoneValue.ON)
        val arming = eventText(DeviceEventKind.ARMING)
        viewModel()
        emit(vehicle())
        emit(vehicle(zones = mapOf(Zone.HOOD to ZoneValue.ON)).copy(event = DeviceEventKind.CAR_STATE))
        advanceTimeBy(3_000)
        runCurrent()
        emit(vehicle(zones = mapOf(Zone.HOOD to ZoneValue.ON)).copy(event = DeviceEventKind.ARMING))
        assertEquals(listOf(hood, arming), speaker.spoken)
    }

    @Test
    fun `first event after reconnect is a silent baseline`() = test {
        val text = eventText(DeviceEventKind.ENGINE_STOP)
        viewModel()
        emit(vehicle())
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        sessionRepository.link.value = DeviceLinkState.READY
        advanceTimeBy(5_000)
        runCurrent()
        emit(vehicle().copy(event = DeviceEventKind.ENGINE_START))
        emit(vehicle().copy(event = DeviceEventKind.ENGINE_STOP))
        assertEquals(listOf(text), speaker.spoken)
    }

    @Test
    fun `muted events are not replayed and fast mount owns its voice`() = test {
        handsFree.setEnabled(false)
        viewModel()
        emit(vehicle())
        emit(vehicle().copy(event = DeviceEventKind.ARMING))
        handsFree.setEnabled(true)
        runCurrent()
        emit(vehicle().copy(event = DeviceEventKind.ARMING))
        viewModel(fastMount = true)
        emit(vehicle())
        emit(vehicle().copy(event = DeviceEventKind.ALARM))
        assertTrue(speaker.spoken.isEmpty())
    }

    private fun eventText(event: DeviceEventKind) = runBlocking { getString(event.text) }

    @Test
    fun `zone changes are spoken after a short pause and merged`() = test {
        val hood = zoneText(Zone.HOOD, ZoneValue.ON)
        val brake = zoneText(Zone.BRAKE, ZoneValue.ON)
        viewModel()
        emit(vehicle())
        assertEquals(emptyList(), speaker.spoken)

        emit(vehicle(zones = mapOf(Zone.HOOD to ZoneValue.ON)))
        advanceTimeBy(1_000)
        emit(vehicle(zones = mapOf(Zone.HOOD to ZoneValue.ON, Zone.BRAKE to ZoneValue.ON)))
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(emptyList(), speaker.spoken)

        advanceTimeBy(1_100)
        runCurrent()
        assertEquals(listOf(hood to SpeechMode.FLUSH, brake to SpeechMode.QUEUE), speaker.phrases)
    }

    @Test
    fun `zone opened and closed within the pause is not spoken`() = test {
        viewModel()
        emit(vehicle())
        emit(vehicle(zones = mapOf(Zone.TRUNK to ZoneValue.ON)))
        advanceTimeBy(500)
        emit(vehicle())
        advanceTimeBy(3_000)
        runCurrent()
        assertEquals(emptyList(), speaker.spoken)
    }

    @Test
    fun `zones are silent with voice guidance off and in quick install`() = test {
        handsFree.setEnabled(false)
        viewModel()
        emit(vehicle())
        emit(vehicle(zones = mapOf(Zone.HOOD to ZoneValue.ON)))
        advanceTimeBy(3_000)
        runCurrent()
        handsFree.setEnabled(true)
        viewModel(fastMount = true)
        emit(vehicle())
        emit(vehicle(zones = mapOf(Zone.BRAKE to ZoneValue.ON)))
        advanceTimeBy(3_000)
        runCurrent()
        assertEquals(emptyList(), speaker.spoken)
    }

    @Test
    fun `leaving the check screen stops speech, quick install leaves it to the wizard`() = test {
        val store = ViewModelStore()
        store.put("advanced", viewModel())
        store.put("fast", viewModel(fastMount = true))
        store.clear()
        assertEquals(1, speaker.stops)
    }

    // Заодно греет кэш строк: озвучка в VM берёт их из него без переключения потока.
    private fun zoneText(zone: Zone, value: ZoneValue) = runBlocking {
        getString(
            Strings.string.devicestate_zones_format_chip,
            getString(zone.label),
            getString(zoneValueRes(zone.kind, value)),
        )
    }

    private fun blocked(vararg blockers: ProgramModeBlocker): Response<ProgramModeResult> =
        Response.Error(ProgramModeBlockedException(blockers.toSet()))

    private fun TestScope.blockedViewModel(vararg blockers: ProgramModeBlocker): CheckStateViewModel {
        programMode.results = listOf(blocked(*blockers), Response.Success(ProgramModeResult.ENTERED))
        val vm = viewModel()
        emit(vehicle())
        vm.onCommand(StateCommand.PROGRAM_MODE_ON)
        runCurrent()
        return vm
    }

    @Test
    fun `an armed unit blocks program mode with a disarm dialog and no pin`() = test {
        val vm = blockedViewModel(ProgramModeBlocker.ARMED, ProgramModeBlocker.IGNITION_ON)

        val block = assertIs<CheckStateDialog.Blocked>(vm.state.value.dialog).block
        assertEquals(setOf(ProgramModeBlocker.ARMED, ProgramModeBlocker.IGNITION_ON), block.blockers)
        assertTrue(block.canDisarm)
        assertNull(vm.state.value.pending)
        assertEquals(CommandStatus.Idle, vm.state.value.status(StateCommand.PROGRAM_MODE_ON))
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `disarming from the dialog enters program mode again`() = test {
        val vm = blockedViewModel(ProgramModeBlocker.ARMED)

        vm.onBlockDisarm()
        runCurrent()

        assertEquals(1, disarm.calls)
        assertEquals(2, programMode.calls)
        assertNull(vm.state.value.dialog)
        assertEquals(
            CheckStateEffect.CommandFinished(StateCommand.PROGRAM_MODE_ON, CommandOutcome.DONE),
            effects.last(),
        )
    }

    @Test
    fun `other reasons left after disarming come back in the dialog`() = test {
        val vm = blockedViewModel(ProgramModeBlocker.ARMED, ProgramModeBlocker.ENGINE_RUNNING)
        programMode.results = listOf(blocked(ProgramModeBlocker.ENGINE_RUNNING))

        vm.onBlockDisarm()
        runCurrent()

        val block = assertIs<CheckStateDialog.Blocked>(vm.state.value.dialog).block
        assertEquals(setOf(ProgramModeBlocker.ENGINE_RUNNING), block.blockers)
    }

    @Test
    fun `a failed disarm stays in the dialog with an error`() = test {
        val vm = blockedViewModel(ProgramModeBlocker.ARMED)
        disarm.results = listOf(Response.Error(IllegalStateException("no answer")))

        vm.onBlockDisarm()
        runCurrent()

        val block = assertIs<CheckStateDialog.Blocked>(vm.state.value.dialog).block
        assertTrue(block.disarmFailed)
        assertEquals(1, programMode.calls)
    }

    @Test
    fun `a block without the armed reason only closes`() = test {
        val vm = blockedViewModel(ProgramModeBlocker.SERVICE_MODE)

        val block = assertIs<CheckStateDialog.Blocked>(vm.state.value.dialog).block
        assertTrue(!block.canDisarm)
        vm.onBlockDisarm()
        runCurrent()
        assertEquals(0, disarm.calls)

        vm.onDialogDismiss()
        runCurrent()
        assertNull(vm.state.value.dialog)
        assertEquals(1, programMode.calls)
    }

    private fun simVehicle(sims: Int, active: Int = 0, gsmLevel: Int? = 2) =
        vehicle().let { it.copy(link = it.link.copy(gsmLevel = gsmLevel, simCount = sims, activeSim = active)) }

    private fun CheckStateViewModel.has(command: StateCommand) = state.value.commands.any { it.command == command }

    @Test
    fun `sim commands follow the number of sims and the gsm modem`() = test {
        val vm = viewModel()
        emit(simVehicle(sims = 2))
        assertTrue(vm.has(StateCommand.SELECT_SIM))
        assertTrue(vm.has(StateCommand.REQUEST_SIM_BALANCE))
        val tail = vm.state.value.commands.takeLast(2).map { it.command }
        assertEquals(listOf(StateCommand.SELECT_SIM, StateCommand.REQUEST_SIM_BALANCE), tail)

        emit(simVehicle(sims = 1))
        assertTrue(!vm.has(StateCommand.SELECT_SIM))
        assertTrue(vm.has(StateCommand.REQUEST_SIM_BALANCE))

        emit(simVehicle(sims = 2, gsmLevel = null))
        assertTrue(!vm.has(StateCommand.SELECT_SIM))
        assertTrue(!vm.has(StateCommand.REQUEST_SIM_BALANCE))

        emit(simVehicle(sims = 0))
        assertTrue(!vm.has(StateCommand.REQUEST_SIM_BALANCE))
    }

    @Test
    fun `fast mount has no sim commands`() = test {
        val vm = viewModel(fastMount = true)
        emit(simVehicle(sims = 2))
        assertTrue(!vm.has(StateCommand.SELECT_SIM))
        assertTrue(!vm.has(StateCommand.REQUEST_SIM_BALANCE))
    }

    @Test
    fun `select sim opens the list and sends the picked sim`() = test {
        val vm = viewModel()
        emit(simVehicle(sims = 2, active = 1))

        vm.onCommand(StateCommand.SELECT_SIM)
        runCurrent()
        assertEquals(CheckStateDialog.SelectSim(count = 2, active = 1), vm.state.value.dialog)
        assertTrue(repository.activeSimRequests.isEmpty())

        vm.onSimSelected(0)
        runCurrent()
        assertNull(vm.state.value.dialog)
        assertEquals(listOf(0), repository.activeSimRequests)
        assertEquals(CheckStateEffect.CommandFinished(StateCommand.SELECT_SIM, CommandOutcome.DONE), effects.last())
    }

    @Test
    fun `balance request is sent as a command`() = test {
        val vm = viewModel()
        emit(simVehicle(sims = 1))

        vm.onCommand(StateCommand.REQUEST_SIM_BALANCE)
        runCurrent()

        assertEquals(listOf(StateCommand.REQUEST_SIM_BALANCE), repository.sent)
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `the latest balance answer replaces the shown one until dismissed`() = test {
        val vm = viewModel()
        emit(simVehicle(sims = 2))

        repository.balances.trySend(Response.Success(SimBalance(simNumber = 1, text = "100 р")))
        runCurrent()
        assertEquals(SimBalance(1, "100 р"), vm.state.value.simBalance)

        repository.balances.trySend(Response.Success(SimBalance(simNumber = 2, text = "5 р")))
        runCurrent()
        assertEquals(SimBalance(2, "5 р"), vm.state.value.simBalance)

        vm.onSimBalanceDismiss()
        runCurrent()
        assertNull(vm.state.value.simBalance)
    }

    @Test
    fun `a failed balance stream shows nothing`() = test {
        val vm = viewModel()
        repository.balances.trySend(Response.Error(IllegalStateException("no link")))
        runCurrent()
        assertNull(vm.state.value.simBalance)
    }
}
