package ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.pairing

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
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlockedException
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlocker
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ProgramModeResult
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ProgramModeEntry
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ServicePinCooldown
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDisarmRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeProgramModeRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralException
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralFailure
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralType
import ru.alarmtrade.specmp.feature.device.peripherals.ui.FakeDynamicPeripheralsRepository
import ru.alarmtrade.specmp.feature.device.peripherals.ui.slot

@OptIn(ExperimentalCoroutinesApi::class)
class PairingViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val sessionRepository = FakeDeviceSessionRepository()
    private val repository = FakeDynamicPeripheralsRepository()
    private val programMode = FakeProgramModeRepository()
    private val disarm = FakeDisarmRepository()
    private val time = TestTimeSource()
    private val cooldown = ServicePinCooldown(time)
    private val viewModels = mutableListOf<PairingViewModel>()
    private val effects = mutableListOf<PairingEffect>()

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

    private fun TestScope.viewModel(): PairingViewModel {
        val session = testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.BLE)
        val entry = ProgramModeEntry(session, programMode, cooldown)
        val vm = PairingViewModel(session, repository, entry, cooldown, disarm, testDispatchers(dispatcher))
            .also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        runCurrent()
        return vm
    }

    private fun TestScope.table(
        vararg slots: ru.alarmtrade.specmp.feature.device.peripherals.domain.model.DynamicPeripheral,
    ) {
        repository.emit(Response.Success(slots.toList()))
        runCurrent()
    }

    @Test
    fun `enters program mode, then reads the table`() = test {
        val vm = viewModel()
        assertEquals(1, programMode.calls)
        assertEquals(PairingPhase.READING, vm.state.value.phase)

        table(slot(0, paired = true), slot(1))
        assertEquals(PairingPhase.READY, vm.state.value.phase)
        assertEquals(1, vm.state.value.occupied)
    }

    @Test
    fun `refused program mode shows the refused screen`() = test {
        programMode.results = listOf(Response.Error(IllegalStateException("armed")))
        val vm = viewModel()

        assertEquals(PairingPhase.REFUSED, vm.state.value.phase)
        assertEquals(0, repository.subscriptions)
    }

    @Test
    fun `wrong saved pin asks for pin and reads after the right one`() = test {
        programMode.results =
            listOf(Response.Success(ProgramModeResult.WRONG_PIN), Response.Success(ProgramModeResult.ENTERED))
        val vm = viewModel()
        assertNotNull(vm.state.value.pin)

        time += 20.seconds
        vm.onPinSubmit("1234")
        runCurrent()

        assertNull(vm.state.value.pin)
        assertEquals(1, repository.subscriptions)
    }

    @Test
    fun `pairing succeeds when the slot becomes paired`() = test {
        val vm = viewModel()
        table(slot(0), slot(1))

        vm.onPair(1)
        runCurrent()
        assertEquals(listOf("pair 1 null"), repository.calls)
        assertEquals(PairingOutcome.WAITING, vm.state.value.pairing?.outcome)

        advanceTimeBy(5.seconds)
        table(slot(0), slot(1, paired = true))
        assertEquals(PairingOutcome.SUCCESS, vm.state.value.pairing?.outcome)
        assertEquals(1, vm.state.value.flash?.slot)
    }

    @Test
    fun `pairing fails when time is up`() = test {
        val vm = viewModel()
        table(slot(0))

        vm.onPair(0)
        runCurrent()
        advanceTimeBy((PAIRING_SECONDS + 1).seconds)
        runCurrent()

        assertEquals(PairingOutcome.FAILED, vm.state.value.pairing?.outcome)
        assertEquals(0, vm.state.value.pairing?.secondsLeft)
    }

    @Test
    fun `tire sensor needs a valid address`() = test {
        val vm = viewModel()
        table(slot(4, type = PeripheralType.TPMS))

        vm.onPair(4)
        runCurrent()
        assertEquals(SlotSheet.ADDRESS, vm.state.value.sheet)

        vm.onAddressChange("3b0z19")
        runCurrent()
        vm.onAddressSubmit()
        runCurrent()
        assertTrue(vm.state.value.addressError)
        assertTrue(repository.calls.isEmpty())

        vm.onAddressChange("3b0019f5")
        runCurrent()
        vm.onAddressSubmit()
        runCurrent()
        assertEquals(listOf("pair 4 3B0019F5"), repository.calls)
    }

    @Test
    fun `accepted delete drops the spinner at once and says the slot frees later`() = test {
        val vm = viewModel()
        table(slot(0, paired = true))

        vm.onDelete(0)
        runCurrent()
        vm.onDeleteConfirm()
        runCurrent()

        assertTrue(vm.state.value.deleting.isEmpty())
        assertEquals(listOf<PairingEffect>(PairingEffect.Snackbar(PairingMessage.DELETE_ACCEPTED)), effects)
    }

    @Test
    fun `failed delete drops the spinner and reports the error`() = test {
        repository.reply = Response.Error(PeripheralException(PeripheralFailure.NOT_CONFIRMED))
        val vm = viewModel()
        table(slot(0, paired = true))

        vm.onDelete(0)
        runCurrent()
        vm.onDeleteConfirm()
        runCurrent()

        assertTrue(vm.state.value.deleting.isEmpty())
        assertEquals(listOf<PairingEffect>(PairingEffect.Snackbar(PairingMessage.COMMAND_FAILED)), effects)
    }

    @Test
    fun `a freed slot in the poll after delete says nothing more`() = test {
        val vm = viewModel()
        table(slot(0, paired = true))
        vm.onDelete(0)
        runCurrent()
        vm.onDeleteConfirm()
        runCurrent()
        effects.clear()

        table(slot(0))

        assertTrue(effects.isEmpty())
        assertEquals(0, vm.state.value.occupied)
    }

    @Test
    fun `unsupported command shows a dialog`() = test {
        repository.reply = Response.Error(PeripheralException(PeripheralFailure.UNSUPPORTED))
        val vm = viewModel()
        table(slot(0, paired = true))

        vm.onUpdate(0)
        runCurrent()

        assertEquals(PairingDialog.Unsupported, vm.state.value.dialog)
    }

    @Test
    fun `cancel only hides the pairing card`() = test {
        val vm = viewModel()
        table(slot(0))
        vm.onPair(0)
        runCurrent()

        vm.onPairingCancel()
        runCurrent()

        assertNull(vm.state.value.pairing)
        assertEquals(0, programMode.exits)
        assertEquals(1, repository.subscriptions)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `read error with data resubscribes quietly`() = test {
        val vm = viewModel()
        table(slot(0))

        repository.emit(Response.Error(IllegalStateException("timeout")))
        runCurrent()
        advanceTimeBy(3.seconds)
        runCurrent()

        assertEquals(PairingPhase.READY, vm.state.value.phase)
        assertEquals(2, repository.subscriptions)
    }

    private fun blocked(vararg blockers: ProgramModeBlocker): Response.Error =
        Response.Error(ProgramModeBlockedException(blockers.toSet()))

    @Test
    fun `an armed unit blocks reading with a disarm dialog and no pin`() = test {
        programMode.results = listOf(blocked(ProgramModeBlocker.ARMED))
        val vm = viewModel()

        val block = assertNotNull(vm.state.value.block)
        assertTrue(block.dialog.canDisarm)
        assertEquals(BlockedPairingAction.Read, block.action)
        assertNull(vm.state.value.pin)
        assertEquals(PairingPhase.REFUSED, vm.state.value.phase)
        assertEquals(0, repository.subscriptions)
    }

    @Test
    fun `disarming from the dialog enters program mode and reads the table`() = test {
        programMode.results = listOf(blocked(ProgramModeBlocker.ARMED), Response.Success(ProgramModeResult.ENTERED))
        val vm = viewModel()

        vm.onBlockDisarm()
        runCurrent()

        assertEquals(1, disarm.calls)
        assertNull(vm.state.value.block)
        assertEquals(2, programMode.calls)
        assertEquals(1, repository.subscriptions)
        assertEquals(PairingPhase.READING, vm.state.value.phase)
    }

    @Test
    fun `a failed disarm stays in the dialog with an error`() = test {
        programMode.results = listOf(blocked(ProgramModeBlocker.ARMED))
        disarm.results = listOf(Response.Error(IllegalStateException("no answer")))
        val vm = viewModel()

        vm.onBlockDisarm()
        runCurrent()

        assertTrue(assertNotNull(vm.state.value.block).dialog.disarmFailed)
        assertEquals(1, programMode.calls)
    }

    @Test
    fun `a block without the armed reason only closes`() = test {
        programMode.results = listOf(blocked(ProgramModeBlocker.IGNITION_ON))
        val vm = viewModel()

        assertFalse(assertNotNull(vm.state.value.block).dialog.canDisarm)
        vm.onBlockDisarm()
        vm.onBlockDismiss()
        runCurrent()

        assertEquals(0, disarm.calls)
        assertNull(vm.state.value.block)
        assertEquals(PairingPhase.REFUSED, vm.state.value.phase)
    }

    @Test
    fun `a blocked command is repeated after disarming`() = test {
        val vm = viewModel()
        table(slot(0), slot(1))
        repository.reply = blocked(ProgramModeBlocker.ARMED)

        vm.onPair(1)
        runCurrent()
        assertEquals(BlockedPairingAction.Pair(1, null), assertNotNull(vm.state.value.block).action)
        assertEquals(PairingPhase.READY, vm.state.value.phase)

        repository.reply = Response.Success(Unit)
        vm.onBlockDisarm()
        runCurrent()

        assertEquals(listOf("pair 1 null", "pair 1 null"), repository.calls)
        assertEquals(PairingOutcome.WAITING, vm.state.value.pairing?.outcome)
    }

    @Test
    fun `a block reported by the table stream stops polling and shows the dialog`() = test {
        val vm = viewModel()
        table(slot(0))

        repository.emit(blocked(ProgramModeBlocker.SERVICE_MODE))
        runCurrent()

        assertEquals(setOf(ProgramModeBlocker.SERVICE_MODE), assertNotNull(vm.state.value.block).dialog.blockers)
        assertEquals(PairingPhase.REFUSED, vm.state.value.phase)
    }
}
