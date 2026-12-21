package ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlockedException
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlocker
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceFeature
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ProgramModeResult
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ProgramModeEntry
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ServicePinCooldown
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDisarmRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeProgramModeRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testAlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralException
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralFailure
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralLink
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralPollStep
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralType
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.SystemPeripheral
import ru.alarmtrade.specmp.feature.device.peripherals.ui.FakePeripheralFirmwareCatalogRepository
import ru.alarmtrade.specmp.feature.device.peripherals.ui.FakeSystemPeripheralsRepository
import ru.alarmtrade.specmp.feature.device.peripherals.ui.info
import ru.alarmtrade.specmp.feature.device.peripherals.ui.peripheral

@OptIn(ExperimentalCoroutinesApi::class)
class SystemDevicesViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val sessionRepository = FakeDeviceSessionRepository()
    private val repository = FakeSystemPeripheralsRepository()
    private val catalog = FakePeripheralFirmwareCatalogRepository()
    private val programMode = FakeProgramModeRepository()
    private val disarm = FakeDisarmRepository()
    private val time = TestTimeSource()
    private val cooldown = ServicePinCooldown(time)
    private val viewModels = mutableListOf<SystemDevicesViewModel>()
    private val effects = mutableListOf<SystemDevicesEffect>()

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

    private fun TestScope.viewModel(): SystemDevicesViewModel {
        val session = testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.BLE)
        val entry = ProgramModeEntry(session, programMode, cooldown)
        val vm = SystemDevicesViewModel(
            session,
            repository,
            catalog,
            entry,
            cooldown,
            disarm,
            testDispatchers(dispatcher),
        )
            .also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        runCurrent()
        return vm
    }

    private fun TestScope.step(
        type: PeripheralType,
        index: Int,
        total: Int,
        vararg devices: ru.alarmtrade.specmp.feature.device.peripherals.domain.model.SystemPeripheral?,
    ) {
        val list = if (devices.size == 1 && devices[0] == null) null else devices.filterNotNull()
        repository.emit(Response.Success(PeripheralPollStep(type, index, total, list)))
        runCurrent()
    }

    @Test
    fun `first pass fills groups in catalog order and reports progress`() = test {
        val vm = viewModel()
        assertEquals(1, repository.polls)
        val total = repository.types.size
        assertEquals(PeripheralType.TAG, vm.state.value.pollingType)

        step(PeripheralType.TAG, 0, total, peripheral(number = 1), peripheral(number = 2))
        assertEquals(1, vm.state.value.polled)
        assertEquals(PeripheralType.KEYFOB, vm.state.value.pollingType)
        assertFalse(vm.state.value.firstPassDone)

        step(PeripheralType.RELAY, total - 1, total, peripheral(type = PeripheralType.RELAY))
        val state = vm.state.value
        assertTrue(state.firstPassDone)
        assertNull(state.pollingType)
        assertEquals(listOf(PeripheralType.TAG, PeripheralType.RELAY), state.groups.map { it.type })
        assertEquals("DX4G", state.deviceName)
        assertEquals("1.14", state.bluetoothVersion)
    }

    @Test
    fun `type without answer keeps devices from the previous pass`() = test {
        val vm = viewModel()
        val total = repository.types.size
        step(PeripheralType.TAG, 0, total, peripheral())
        step(PeripheralType.TAG, 0, total, null)

        assertEquals(1, vm.state.value.devices.size)
    }

    @Test
    fun `poll error before data shows retry and retry polls again`() = test {
        val vm = viewModel()
        repository.emit(Response.Error(IllegalStateException("no link")))
        runCurrent()
        assertTrue(vm.state.value.pollFailed)

        vm.onRetry()
        runCurrent()
        assertFalse(vm.state.value.pollFailed)
        assertEquals(2, repository.polls)
    }

    @Test
    fun `show problem highlights offline device first`() = test {
        val vm = viewModel()
        val total = repository.types.size
        val far = peripheral(number = 1, link = PeripheralLink.FAR)
        val offline = peripheral(type = PeripheralType.RELAY, link = PeripheralLink.OFFLINE, signalDbm = null)
        step(PeripheralType.TAG, 0, total, far)
        step(PeripheralType.RELAY, total - 1, total, offline)

        vm.onShowProblem()

        runCurrent()

        assertEquals(offline.key, vm.state.value.highlight?.key)
        assertNull(vm.state.value.selected)
    }

    @Test
    fun `blink reports and resets after a while`() = test {
        val vm = viewModel()
        val tag = peripheral()
        step(PeripheralType.TAG, 0, repository.types.size, tag)

        vm.onBlink(tag.key)
        runCurrent()
        assertEquals(tag.key, vm.state.value.blinking)
        assertEquals(SystemDevicesEffect.Blinking(PeripheralType.TAG, 1), effects.last())

        advanceTimeBy(4.seconds)
        runCurrent()
        assertNull(vm.state.value.blinking)
        assertEquals(listOf("blink ${tag.address}"), repository.calls)
    }

    @Test
    fun `firmware mode enters program mode, then closes the session`() = test {
        val vm = viewModel()
        val tag = peripheral()
        step(PeripheralType.TAG, 0, repository.types.size, tag)

        vm.onUpdate(tag.key)

        runCurrent()
        assertIs<FirmwareStep.Confirm>(vm.state.value.firmware)
        vm.onFirmwareConfirm()
        runCurrent()

        assertEquals(1, programMode.calls)
        assertIs<FirmwareStep.Closing>(vm.state.value.firmware)
        assertFalse(SystemDevicesEffect.OpenDeviceSearch in effects)
        advanceTimeBy(2.seconds)
        runCurrent()
        assertEquals(listOf<SystemDevicesEffect>(SystemDevicesEffect.OpenDeviceSearch), effects)
    }

    @Test
    fun `wrong pin asks for pin and retries with it`() = test {
        programMode.results = listOf(
            Response.Success(ProgramModeResult.WRONG_PIN),
            Response.Success(ProgramModeResult.ENTERED),
        )
        val vm = viewModel()
        val tag = peripheral()
        step(PeripheralType.TAG, 0, repository.types.size, tag)
        vm.onUpdate(tag.key)
        runCurrent()
        vm.onFirmwareConfirm()
        runCurrent()
        assertFalse(vm.state.value.pin?.wrong ?: true)

        time += 20.seconds
        vm.onPinSubmit("1234")
        runCurrent()

        assertEquals(listOf("firmware ${tag.address}"), repository.calls)
        assertIs<FirmwareStep.Closing>(vm.state.value.firmware)
    }

    @Test
    fun `device not confirming firmware mode shows no answer`() = test {
        repository.firmwareReply = Response.Error(PeripheralException(PeripheralFailure.NOT_CONFIRMED))
        val vm = viewModel()
        val tag = peripheral()
        step(PeripheralType.TAG, 0, repository.types.size, tag)
        vm.onUpdate(tag.key)
        runCurrent()
        vm.onFirmwareConfirm()
        runCurrent()

        val step = assertIs<FirmwareStep.Failed>(vm.state.value.firmware)
        assertEquals(FirmwareFailure.NO_ANSWER, step.reason)
        advanceTimeBy(2.seconds)
        runCurrent()
        assertFalse(SystemDevicesEffect.OpenDeviceSearch in effects)
        assertIs<FirmwareStep.Failed>(vm.state.value.firmware)
    }

    @Test
    fun `pairing link follows dynamic devices feature`() = test {
        sessionRepository.device = testAlarmDevice.copy(features = setOf(DeviceFeature.DYNAMIC_DEVICES))
        val vm = viewModel()

        assertTrue(vm.state.value.canOpenPairing)
    }

    private fun blocked(vararg blockers: ProgramModeBlocker): Response.Error =
        Response.Error(ProgramModeBlockedException(blockers.toSet()))

    private fun TestScope.blockedUpdate(vararg blockers: ProgramModeBlocker): SystemDevicesViewModel {
        programMode.results = listOf(blocked(*blockers), Response.Success(ProgramModeResult.ENTERED))
        val vm = viewModel()
        val tag = peripheral()
        step(PeripheralType.TAG, 0, repository.types.size, tag)
        vm.onUpdate(tag.key)
        runCurrent()
        vm.onFirmwareConfirm()
        runCurrent()
        return vm
    }

    @Test
    fun `an armed unit blocks firmware mode with a disarm dialog and no pin`() = test {
        val vm = blockedUpdate(ProgramModeBlocker.ARMED)

        assertTrue(assertIs<FirmwareStep.Blocked>(vm.state.value.firmware).block.canDisarm)
        assertNull(vm.state.value.pin)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `disarming from the dialog sends firmware mode`() = test {
        val vm = blockedUpdate(ProgramModeBlocker.ARMED)

        vm.onBlockDisarm()
        runCurrent()

        assertEquals(1, disarm.calls)
        assertEquals(2, programMode.calls)
        assertEquals(1, repository.calls.size)
        assertIs<FirmwareStep.Closing>(vm.state.value.firmware)
    }

    @Test
    fun `a failed disarm stays in the dialog with an error`() = test {
        disarm.results = listOf(Response.Error(IllegalStateException("no answer")))
        val vm = blockedUpdate(ProgramModeBlocker.ARMED)

        vm.onBlockDisarm()
        runCurrent()

        assertTrue(assertIs<FirmwareStep.Blocked>(vm.state.value.firmware).block.disarmFailed)
        assertEquals(1, programMode.calls)
    }

    @Test
    fun `a block without the armed reason only closes`() = test {
        val vm = blockedUpdate(ProgramModeBlocker.ENGINE_RUNNING)

        assertFalse(assertIs<FirmwareStep.Blocked>(vm.state.value.firmware).block.canDisarm)
        vm.onBlockDisarm()
        vm.onFirmwareDismiss()
        runCurrent()

        assertEquals(0, disarm.calls)
        assertNull(vm.state.value.firmware)
    }

    @Test
    fun `a block reported by the firmware mode command shows the same dialog`() = test {
        repository.firmwareReply = blocked(ProgramModeBlocker.IGNITION_ON)
        val vm = viewModel()
        val tag = peripheral()
        step(PeripheralType.TAG, 0, repository.types.size, tag)
        vm.onUpdate(tag.key)
        runCurrent()
        vm.onFirmwareConfirm()
        runCurrent()

        val step = assertIs<FirmwareStep.Blocked>(vm.state.value.firmware)
        assertEquals(setOf(ProgramModeBlocker.IGNITION_ON), step.block.blockers)
    }

    private fun TestScope.listed(vararg devices: SystemPeripheral): SystemDevicesViewModel {
        val vm = viewModel()
        devices.groupBy { it.type }.forEach { (type, list) ->
            step(type, 0, repository.types.size, *list.toTypedArray())
        }
        return vm
    }

    @Test
    fun `tap asks the unit by address and opens details only after the answer`() = test {
        val gate = CompletableDeferred<Unit>()
        repository.detailsGate = gate
        val tag = peripheral()
        val vm = listed(tag)

        vm.onSelect(tag.key)
        runCurrent()
        assertEquals(DeviceInfoState.Loading(tag.key), vm.state.value.info)
        assertTrue(vm.state.value.loadingInfo(tag.key))
        assertFalse(vm.state.value.detailsOpen)

        gate.complete(Unit)
        runCurrent()
        assertTrue(vm.state.value.detailsOpen)
        assertEquals("2.14", vm.state.value.loadedInfo(tag.key)?.firmwareVersion)
        assertEquals(listOf("BT-760"), catalog.calls)
    }

    @Test
    fun `repeated tap while asking sends one request`() = test {
        val gate = CompletableDeferred<Unit>()
        repository.detailsGate = gate
        val tag = peripheral()
        val vm = listed(tag)

        vm.onSelect(tag.key)
        runCurrent()
        vm.onSelect(tag.key)
        runCurrent()
        gate.complete(Unit)
        runCurrent()

        assertEquals(listOf("details ${tag.address}"), repository.calls)
        assertTrue(vm.state.value.detailsOpen)
    }

    @Test
    fun `tap on another row replaces the pending request`() = test {
        val gate = CompletableDeferred<Unit>()
        repository.detailsGate = gate
        val first = peripheral(number = 1)
        val second = peripheral(number = 2)
        val vm = listed(first, second)

        vm.onSelect(first.key)
        runCurrent()
        vm.onSelect(second.key)
        runCurrent()
        assertTrue(vm.state.value.loadingInfo(second.key))
        gate.complete(Unit)
        runCurrent()

        assertEquals(second.key, vm.state.value.selected)
        assertEquals(second.address, vm.state.value.loadedInfo(second.key)?.address)
        assertNull(vm.state.value.loadedInfo(first.key))
    }

    @Test
    fun `no answer shows a snackbar and keeps details closed`() = test {
        repository.detailsReply = { Response.Error(PeripheralException(PeripheralFailure.INFO_NO_ANSWER)) }
        val tag = peripheral()
        val vm = listed(tag)

        vm.onSelect(tag.key)
        runCurrent()

        assertNull(vm.state.value.info)
        assertFalse(vm.state.value.detailsOpen)
        assertEquals(SystemDevicesEffect.InfoFailed(tag.key, PeripheralType.TAG, 1, notFound = false), effects.last())
        assertTrue(catalog.calls.isEmpty())
    }

    @Test
    fun `unknown address is reported as not found`() = test {
        repository.detailsReply = { Response.Error(PeripheralException(PeripheralFailure.INFO_NOT_FOUND)) }
        val tag = peripheral()
        val vm = listed(tag)

        vm.onSelect(tag.key)
        runCurrent()

        assertTrue(assertIs<SystemDevicesEffect.InfoFailed>(effects.last()).notFound)
    }

    @Test
    fun `tyre sensors open details without asking the unit`() = test {
        val tpms = peripheral(type = PeripheralType.TPMS, link = PeripheralLink.PAIRED)
        val vm = listed(tpms)

        vm.onSelect(tpms.key)
        runCurrent()

        assertTrue(vm.state.value.detailsOpen)
        assertNull(vm.state.value.info)
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun `offline device answers without data and the server is not asked`() = test {
        repository.detailsReply = { Response.Success(info(it, online = false)) }
        val tag = peripheral(link = PeripheralLink.OFFLINE, signalDbm = null)
        val vm = listed(tag)

        vm.onSelect(tag.key)
        runCurrent()

        val loaded = assertIs<DeviceInfoState.Loaded>(vm.state.value.info).info
        assertNull(loaded.model)
        assertEquals(FirmwareStatus.Offline, vm.state.value.firmwareStatus(loaded))
        assertTrue(catalog.calls.isEmpty())
    }

    @Test
    fun `device without a model is not checked on the server`() = test {
        repository.detailsReply = { Response.Success(info(it, model = null)) }
        val tag = peripheral()
        val vm = listed(tag)

        vm.onSelect(tag.key)
        runCurrent()

        assertEquals(FirmwareStatus.NoModel, vm.state.value.firmwareStatus(vm.state.value.loadedInfo(tag.key)!!))
        assertTrue(catalog.calls.isEmpty())
    }

    @Test
    fun `server version is asked once per model for the screen`() = test {
        catalog.replies = mapOf("BT-760" to Response.Success("2.20"))
        val first = peripheral(number = 1)
        val second = peripheral(number = 2)
        val vm = listed(first, second)

        vm.onSelect(first.key)
        runCurrent()
        val status = vm.state.value.firmwareStatus(vm.state.value.loadedInfo(first.key)!!)
        assertEquals(FirmwareStatus.UpdateAvailable("2.20"), status)
        vm.onDetailsDismiss()
        vm.onSelect(second.key)
        runCurrent()

        assertEquals(listOf("BT-760"), catalog.calls)
        assertTrue(vm.state.value.detailsOpen)
    }

    @Test
    fun `server failure offers retry and retry asks again`() = test {
        catalog.replies = mapOf("BT-760" to Response.Error(IllegalStateException("offline")))
        val tag = peripheral()
        val vm = listed(tag)
        vm.onSelect(tag.key)
        runCurrent()
        val loaded = vm.state.value.loadedInfo(tag.key)!!
        assertEquals(FirmwareStatus.Failed, vm.state.value.firmwareStatus(loaded))

        catalog.replies = mapOf("BT-760" to Response.Success("2.14"))
        vm.onCatalogRetry()
        runCurrent()

        assertEquals(listOf("BT-760", "BT-760"), catalog.calls)
        assertEquals(FirmwareStatus.Actual, vm.state.value.firmwareStatus(loaded))
    }

    @Test
    fun `link loss drops the pending request`() = test {
        val gate = CompletableDeferred<Unit>()
        repository.detailsGate = gate
        val tag = peripheral()
        val vm = listed(tag)
        vm.onSelect(tag.key)
        runCurrent()

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        gate.complete(Unit)
        runCurrent()

        assertNull(vm.state.value.info)
        assertFalse(vm.state.value.detailsOpen)
    }

    @Test
    fun `closing details forgets the answer`() = test {
        val tag = peripheral()
        val vm = listed(tag)
        vm.onSelect(tag.key)
        runCurrent()

        vm.onDetailsDismiss()
        runCurrent()

        assertNull(vm.state.value.info)
        assertFalse(vm.state.value.detailsOpen)
    }
}
