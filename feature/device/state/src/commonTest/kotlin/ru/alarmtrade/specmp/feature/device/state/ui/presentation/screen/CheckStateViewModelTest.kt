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
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_format_alarm
import ru.alarmtrade.specmp.core.localization.resources.devicestate_zones_format_chip
import ru.alarmtrade.specmp.core.speech.SpeechMode
import ru.alarmtrade.specmp.core.testing.FakeHandsFreeSettings
import ru.alarmtrade.specmp.core.testing.FakeSpeaker
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ProgramModeEntry
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ServicePinCooldown
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeProgramModeRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession
import ru.alarmtrade.specmp.feature.device.state.domain.model.Autostart
import ru.alarmtrade.specmp.feature.device.state.domain.model.CommandReply
import ru.alarmtrade.specmp.feature.device.state.domain.model.DeviceEventKind
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.SecurityState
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
            dispatchers,
            speaker,
            handsFree,
            fastMount,
            time,
        )
            .also { viewModels += it }
        collector = backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        runCurrent()
        return vm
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
}
