package ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.screen.file

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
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
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareChannel
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareModule
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareModuleKind
import ru.alarmtrade.specmp.feature.device.firmware.domain.session.FirmwareBootEntry
import ru.alarmtrade.specmp.feature.device.firmware.domain.session.FirmwareBootRequest
import ru.alarmtrade.specmp.feature.device.firmware.domain.session.FirmwareBootRequester
import ru.alarmtrade.specmp.feature.device.firmware.ui.FakeFirmwareRepository
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.model.FirmwareError
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.screen.check.CheckDialog
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BootModeResult
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BootModeTarget
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceOperationMode
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceReboot
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ServicePinCooldown
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDisarmRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession

class FirmwareFileViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val device = AlarmDevice(
        systemId = 77,
        systemName = "DX4G",
        firmwareVersion = "VER3.57",
        mode = DeviceOperationMode.MAIN,
        features = emptySet(),
        can = null,
    )

    private val mainModule = FirmwareModule(
        id = 1,
        kind = FirmwareModuleKind.AlarmMain,
        systemName = "DX4G",
        title = "Pandora DX 4G",
        bootTarget = BootModeTarget.MainProgram,
    )
    private val bluetoothModule = FirmwareModule(
        id = 2,
        kind = FirmwareModuleKind.BluetoothModule,
        systemName = "BTM2",
        title = "Pandora BT",
        bootTarget = BootModeTarget.BluetoothModule,
    )

    private val repository = FakeFirmwareRepository()
    private val sessionRepository = FakeDeviceSessionRepository(device)
    private val time = TestTimeSource()
    private val cooldown = ServicePinCooldown(time)
    private val requester = FirmwareBootRequester()
    private val viewModels = mutableListOf<FirmwareFileViewModel>()
    private lateinit var session: DeviceSession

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

    private fun TestScope.viewModel(): FirmwareFileViewModel {
        val dispatchers = testDispatchers(dispatcher)
        session = testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.BLE)
        val vm = FirmwareFileViewModel(
            session,
            repository,
            FirmwareBootEntry(session, requester, cooldown, disarm, dispatchers),
            dispatchers,
        ).also {
            viewModels +=
                it
        }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()
        return vm
    }

    @Test
    fun `main program of the block is the update target`() = test {
        repository.modulesResult = Response.Success(listOf(bluetoothModule, mainModule))
        val vm = viewModel()

        assertEquals("DX4G", vm.state.value.deviceName)
        assertEquals(77L, vm.state.value.deviceId)
        assertEquals(LCEState.Content(FileTarget.Supported(1)), vm.state.value.target)
    }

    @Test
    fun `block without main program module is not supported`() = test {
        repository.modulesResult = Response.Success(listOf(bluetoothModule))
        val vm = viewModel()
        assertEquals(LCEState.Content(FileTarget.NotSupported), vm.state.value.target)

        vm.onUpdateClick()
        runCurrent()
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `module list failure shows an error and retry loads it`() = test {
        repository.modulesResult = Response.Error(IllegalStateException("offline"))
        val vm = viewModel()
        assertEquals(LCEState.Error(FirmwareError.LoadFailed), vm.state.value.target)

        repository.modulesResult = Response.Success(listOf(mainModule))
        vm.onRetry()
        runCurrent()
        assertEquals(LCEState.Content(FileTarget.Supported(1)), vm.state.value.target)
    }

    @Test
    fun `confirmed boot leaves the request for the bootloader screen`() = test {
        repository.modulesResult = Response.Success(listOf(mainModule))
        val vm = viewModel()

        vm.onUpdateClick()
        runCurrent()
        assertEquals(CheckDialog.ConfirmBoot(1), vm.state.value.dialog)

        vm.onConfirmBoot()
        runCurrent()
        assertEquals(listOf(BootModeTarget.MainProgram), sessionRepository.bootTargets.distinct())
        assertEquals(DeviceReboot.ToBoot, session.reboot.value)
        assertEquals(FirmwareBootRequest(1, FirmwareChannel.RELEASE), requester.take())
        assertNull(vm.state.value.dialog)
        assertEquals(false, vm.state.value.bootFailed)
    }

    @Test
    fun `dialog is dismissed`() = test {
        repository.modulesResult = Response.Success(listOf(mainModule))
        val vm = viewModel()
        vm.onUpdateClick()
        runCurrent()

        vm.onDialogDismiss()
        runCurrent()
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `command error shows the banner`() = test {
        repository.modulesResult = Response.Success(listOf(mainModule))
        sessionRepository.bootResults = listOf(Response.Error(IllegalStateException("no answer")))
        val vm = viewModel()

        vm.onUpdateClick()
        runCurrent()
        vm.onConfirmBoot()
        runCurrent()

        assertEquals(true, vm.state.value.bootFailed)
        assertNull(vm.state.value.dialog)
        assertNull(session.reboot.value)
        assertEquals(1, sessionRepository.bootCalls)
    }

    @Test
    fun `wrong pin opens the locked pin dialog, wrong entered pin counts and locks again`() = test {
        repository.modulesResult = Response.Success(listOf(mainModule))
        sessionRepository.bootResults = listOf(Response.Success(BootModeResult.WrongPin))
        val vm = viewModel()

        vm.onUpdateClick()
        runCurrent()
        vm.onConfirmBoot()
        runCurrent()
        val silent = vm.state.value.dialog
        assertIs<CheckDialog.Pin>(silent)
        assertEquals(false, silent.wrong)
        assertEquals(15.seconds, silent.lockedFor)

        // Пока идёт блокировка, ввод ничего не отправляет.
        vm.onPinSubmit("1234")
        runCurrent()
        assertEquals(1, sessionRepository.bootCalls)

        time += 15.seconds
        advanceTimeBy(500)
        runCurrent()
        assertNull((vm.state.value.dialog as CheckDialog.Pin).lockedFor)

        vm.onPinSubmit("0000")
        runCurrent()
        val wrong = vm.state.value.dialog
        assertIs<CheckDialog.Pin>(wrong)
        assertEquals(true, wrong.wrong)
        assertEquals(1, wrong.wrongCount)
        assertEquals(true, Duration.ZERO < (wrong.lockedFor ?: Duration.ZERO))
        assertNull(session.reboot.value)
    }

    @Test
    fun `reconnect of the same block does not reload the target`() = test {
        repository.modulesResult = Response.Success(listOf(mainModule))
        val vm = viewModel()
        repository.modulesResult = Response.Error(IllegalStateException("offline"))

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        sessionRepository.link.value = DeviceLinkState.READY
        runCurrent()

        assertEquals(LCEState.Content(FileTarget.Supported(1)), vm.state.value.target)
    }

    private val disarm = FakeDisarmRepository()

    private fun TestScope.blockedBoot(vararg blockers: ProgramModeBlocker) = run {
        repository.modulesResult = Response.Success(listOf(mainModule))
        sessionRepository.bootResults = listOf(
            Response.Error(ProgramModeBlockedException(blockers.toSet())),
            Response.Success(BootModeResult.Entered),
        )
        val vm = viewModel()
        vm.onUpdateClick()
        runCurrent()
        vm.onConfirmBoot()
        runCurrent()
        vm
    }

    @Test
    fun `an armed unit blocks boot mode with a disarm dialog, no pin and no expected reboot`() = test {
        val vm = blockedBoot(ProgramModeBlocker.ARMED, ProgramModeBlocker.IGNITION_ON)

        val dialog = assertIs<CheckDialog.Blocked>(vm.state.value.dialog)
        assertEquals(true, dialog.block.canDisarm)
        assertEquals(false, vm.state.value.bootFailed)
        assertNull(session.reboot.value)
        assertNull(requester.take())
        assertEquals(1, sessionRepository.bootCalls)
    }

    @Test
    fun `disarming from the dialog sends the boot command again`() = test {
        val vm = blockedBoot(ProgramModeBlocker.ARMED)

        vm.onBlockDisarm()
        runCurrent()

        assertEquals(1, disarm.calls)
        assertNull(vm.state.value.dialog)
        assertEquals(DeviceReboot.ToBoot, session.reboot.value)
        assertEquals(2, sessionRepository.bootCalls)
    }

    @Test
    fun `a failed disarm stays in the dialog with an error`() = test {
        disarm.results = listOf(Response.Error(IllegalStateException("no answer")))
        val vm = blockedBoot(ProgramModeBlocker.ARMED)

        vm.onBlockDisarm()
        runCurrent()

        assertEquals(true, assertIs<CheckDialog.Blocked>(vm.state.value.dialog).block.disarmFailed)
        assertEquals(1, sessionRepository.bootCalls)
    }

    @Test
    fun `a block without the armed reason only closes`() = test {
        val vm = blockedBoot(ProgramModeBlocker.ENGINE_RUNNING)

        assertEquals(false, assertIs<CheckDialog.Blocked>(vm.state.value.dialog).block.canDisarm)
        vm.onBlockDisarm()
        vm.onDialogDismiss()
        runCurrent()

        assertEquals(0, disarm.calls)
        assertNull(vm.state.value.dialog)
        assertEquals(1, sessionRepository.bootCalls)
    }
}
