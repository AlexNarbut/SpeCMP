package ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.screen.update

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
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
import kotlinx.datetime.LocalDate
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareCan
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareChannel
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareDeviceUnknownException
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareFailure
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareFileHeader
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareModule
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareModuleKind
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareNotFoundException
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareUpdateProgress
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareVersion
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.WriteFailureReason
import ru.alarmtrade.specmp.feature.device.firmware.domain.session.FirmwareBootRequest
import ru.alarmtrade.specmp.feature.device.firmware.domain.session.FirmwareBootRequester
import ru.alarmtrade.specmp.feature.device.firmware.domain.session.FirmwarePreselect
import ru.alarmtrade.specmp.feature.device.firmware.ui.FakeFirmwareRepository
import ru.alarmtrade.specmp.feature.device.firmware.ui.FakeUpdateRepository
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.model.FirmwareError
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.navigation.FirmwareArchivePicker
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.platform.FirmwareFilePickResult
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.screen.archive.FirmwareArchiveRequest
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BluetoothManufacturer
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BluetoothModule
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BluetoothModuleMode
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BootModeTarget
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.CanInfo
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceOperationMode
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceReboot
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceSessionState
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceConnectionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession

class FirmwareUpdateViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private val workDevice = AlarmDevice(
        systemId = 77,
        systemName = "DX4G",
        firmwareVersion = "VER3.57",
        mode = DeviceOperationMode.MAIN,
        features = emptySet(),
        can = null,
    )
    private val bootDevice = workDevice.copy(mode = DeviceOperationMode.BOOT)

    private val alarmModule = FirmwareModule(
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
    private val otherAlarmModule = alarmModule.copy(id = 4, title = "Pandora Second", systemName = "DX2")

    private fun version(value: String, description: String = "") =
        FirmwareVersion(0, value, LocalDate(2026, 10, 14), description, "https://fw/$value")

    private val repository = FakeFirmwareRepository()
    private val sessionRepository = FakeDeviceSessionRepository(bootDevice)
    private val connectionRepository = FakeDeviceConnectionRepository()
    private val updateRepository = FakeUpdateRepository()
    private val requester = FirmwareBootRequester()
    private val picker = FirmwareArchivePicker()
    private val viewModels = mutableListOf<FirmwareUpdateViewModel>()
    private val stateCollectors = mutableListOf<Job>()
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

    private fun TestScope.viewModel(
        transport: ConnectionTransport = ConnectionTransport.USB,
        peripheral: Boolean = false,
    ): Pair<FirmwareUpdateViewModel, MutableList<FirmwareUpdateEffect>> {
        val dispatchers = testDispatchers(dispatcher)
        session = testDeviceSession(
            sessionRepository,
            connectionRepository,
            dispatcher = dispatcher,
            transport = transport,
            peripheral = peripheral,
        )
        val vm = FirmwareUpdateViewModel(session, repository, updateRepository, requester, picker, dispatchers)
            .also { viewModels += it }
        stateCollectors += backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        val effects = mutableListOf<FirmwareUpdateEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        runCurrent()
        return vm to effects
    }

    private fun prepareMain() {
        repository.modulesResult = Response.Success(listOf(alarmModule, bluetoothModule, otherAlarmModule))
    }

    /** Блок в загрузчике, выбрана версия и подтверждено обновление: процесс запущен, прогресс подаётся из теста. */
    private fun TestScope.startedUpdate(): FirmwareUpdateViewModel = startedUpdateWithEffects().first

    private fun TestScope.startedUpdateWithEffects(): Pair<FirmwareUpdateViewModel, MutableList<FirmwareUpdateEffect>> {
        prepareMain()
        repository.latest[1L to FirmwareChannel.RELEASE] = Response.Success(version("3.61", "notes"))
        val (vm, effects) = viewModel()
        vm.onDownloadClick()
        runCurrent()
        vm.onConfirmUpdate()
        runCurrent()
        return vm to effects
    }

    private fun linkDrop() {
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
    }

    private fun TestScope.linkBack(device: AlarmDevice) {
        sessionRepository.device = device
        sessionRepository.link.value = DeviceLinkState.READY
        runCurrent()
    }

    @Test
    fun `bootloader opens the source step with the requested channel and the main modules only`() = test {
        prepareMain()
        requester.request(FirmwareBootRequest(moduleId = 4, channel = FirmwareChannel.BETA))
        val (vm, _) = viewModel()

        val state = vm.state.value
        assertEquals(UpdatePhase.Source, state.phase)
        assertEquals(UpdateProfile.Main, state.profile)
        assertEquals("DX4G  77", state.deviceTitle)
        assertEquals(listOf("Pandora DX 4G (DX4G)", "Pandora Second (DX2)"), state.moduleTitles)
        assertEquals(1, state.selectedModule)
        assertEquals("3.57", state.currentVersion)
        assertEquals(FirmwareChannel.BETA, state.channel)
        // Запрос из экрана проверки забран: второй экран его не увидит.
        assertNull(requester.take())
    }

    @Test
    fun `without a request the first module and the release channel are used`() = test {
        prepareMain()
        val (vm, _) = viewModel()

        assertEquals(0, vm.state.value.selectedModule)
        assertEquals(FirmwareChannel.RELEASE, vm.state.value.channel)

        vm.onModuleSelected(1)
        vm.onChannelSelected(FirmwareChannel.ALPHA)
        runCurrent()
        assertEquals(1, vm.state.value.selectedModule)
        assertEquals(FirmwareChannel.ALPHA, vm.state.value.channel)
    }

    @Test
    fun `bluetooth module in the bootloader uses its own version and module`() = test {
        sessionRepository.bluetoothVersions = listOf(
            Response.Success(
                BluetoothModule(
                    BluetoothModuleMode.BOOT,
                    BluetoothManufacturer("1", "BT-DX4G", "DX4G", "1.0", "1.14"),
                ),
            ),
        )
        prepareMain()
        requester.request(FirmwareBootRequest(2, FirmwareChannel.RELEASE))
        val (vm, _) = viewModel(ConnectionTransport.BLE)

        val state = vm.state.value
        assertEquals(UpdatePhase.Source, state.phase)
        assertEquals(UpdateProfile.Bluetooth, state.profile)
        assertEquals("Pandora BT (BTM2)", state.deviceTitle)
        assertEquals(listOf("Pandora BT (BTM2)"), state.moduleTitles)
        assertEquals("1.14", state.currentVersion)
    }

    @Test
    fun `no subsystems shows the data error and retry reads them again`() = test {
        repository.modulesResult = Response.Error(IllegalStateException("offline"))
        val (vm, _) = viewModel()
        assertEquals(UpdatePhase.DataError, vm.state.value.phase)

        prepareMain()
        vm.onRetry()
        runCurrent()

        assertEquals(UpdatePhase.Source, vm.state.value.phase)
    }

    private fun tagInBootloader() {
        sessionRepository.bluetoothVersions = listOf(
            Response.Success(
                BluetoothModule(
                    BluetoothModuleMode.BOOT,
                    BluetoothManufacturer("1", "BTM790", "BTM-790 boot", "1.0", "1.14"),
                ),
            ),
        )
    }

    private fun TestScope.confirmFile(vm: FirmwareUpdateViewModel) {
        vm.onFilePicked(FirmwareFilePickResult.Picked("tag.bin", "/cache/tag.bin"))
        runCurrent()
        vm.onConfirmUpdate()
        runCurrent()
    }

    @Test
    fun `bluetooth loader of a device missing in the base offers the file only and updates from it`() = test {
        tagInBootloader()
        repository.modulesResult = Response.Error(FirmwareDeviceUnknownException())
        val (vm, _) = viewModel(ConnectionTransport.BLE)

        val state = vm.state.value
        assertEquals(UpdatePhase.Source, state.phase)
        assertTrue(state.fileOnly)
        assertEquals(UpdateProfile.Bluetooth, state.profile)
        assertEquals("BTM-790 boot", state.deviceTitle)
        assertEquals(emptyList(), state.moduleTitles)
        assertEquals("1.14", state.currentVersion)

        // «Скачать» и «Архив» без модуля ничего не делают.
        vm.onDownloadClick()
        vm.onArchiveClick()
        runCurrent()
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertEquals(emptyList(), repository.latestCalls)

        confirmFile(vm)
        assertEquals(listOf(BootModeTarget.BluetoothModule to "/cache/tag.bin"), updateRepository.headerCalls)
        assertEquals(listOf(BootModeTarget.BluetoothModule to "/cache/tag.bin"), updateRepository.fileCalls)
        assertEquals(UpdatePhase.Prepare, vm.state.value.phase)
    }

    @Test
    fun `bluetooth loader without a module to flash over ble offers the file only`() = test {
        tagInBootloader()
        // В базе у устройства только модуль, который по BLE не прошить.
        repository.modulesResult = Response.Success(listOf(alarmModule))
        val (vm, _) = viewModel(ConnectionTransport.BLE)

        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertTrue(vm.state.value.fileOnly)
    }

    @Test
    fun `base read failure in the bluetooth loader stays a data error`() = test {
        tagInBootloader()
        repository.modulesResult = Response.Error(IllegalStateException("db"))
        val (vm, _) = viewModel(ConnectionTransport.BLE)

        assertEquals(UpdatePhase.DataError, vm.state.value.phase)
        assertEquals(false, vm.state.value.fileOnly)

        vm.onFilePicked(FirmwareFilePickResult.Picked("tag.bin", "/cache/tag.bin"))
        runCurrent()
        assertEquals(UpdatePhase.DataError, vm.state.value.phase)
    }

    @Test
    fun `main program loader of a device missing in the base stays a data error`() = test {
        repository.modulesResult = Response.Error(FirmwareDeviceUnknownException())
        val (vm, _) = viewModel(ConnectionTransport.BLE)

        assertEquals(UpdatePhase.DataError, vm.state.value.phase)
        assertEquals(false, vm.state.value.fileOnly)
    }

    @Test
    fun `finished update of a peripheral ends at once and the button closes the session and opens the search`() = test {
        tagInBootloader()
        repository.modulesResult = Response.Error(FirmwareDeviceUnknownException())
        val (vm, effects) = viewModel(ConnectionTransport.BLE, peripheral = true)
        confirmFile(vm)
        updateRepository.emit(FirmwareUpdateProgress.Sending(100))
        updateRepository.emit(FirmwareUpdateProgress.Finished)
        runCurrent()

        assertEquals(UpdatePhase.Done, vm.state.value.phase)
        assertTrue(vm.state.value.locked)
        // Устройство уже выходит из загрузчика — его не перечитываем.
        assertEquals(0, sessionRepository.deviceReads)
        // Команда перезагрузки ушла, а ожидания возврата нет.
        assertEquals(listOf(BootModeTarget.BluetoothModule), sessionRepository.exitTargets)
        assertNull(session.reboot.value)

        // Устройство перезагрузилось и молчит: экран не превращается в «Завершаем» или «Связь потеряна».
        linkDrop()
        advanceTimeBy(61_000)
        runCurrent()
        assertEquals(UpdatePhase.Done, vm.state.value.phase)

        // «OK» и системная «Назад» здесь не действуют — только кнопка поиска.
        vm.onResultOk()
        vm.onBackClick()
        runCurrent()
        assertEquals(UpdatePhase.Done, vm.state.value.phase)
        assertEquals(emptyList(), effects)
        assertEquals(ConnectionTransport.BLE, session.transport.value)

        vm.onSearchClick()
        runCurrent()

        assertEquals(listOf<FirmwareUpdateEffect>(FirmwareUpdateEffect.ExitToSearch), effects)
        assertNull(session.transport.value)
        assertEquals(false, session.peripheral.value)
        assertEquals(1, connectionRepository.closeCount)
    }

    @Test
    fun `exit from the update of a peripheral sends the command, closes the session and opens the search`() = test {
        tagInBootloader()
        repository.modulesResult = Response.Error(FirmwareDeviceUnknownException())
        val (vm, effects) = viewModel(ConnectionTransport.BLE, peripheral = true)
        val phases = mutableListOf<UpdatePhase>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect { phases += it.phase } }
        assertTrue(vm.state.value.canExitBoot)

        vm.onExitBootClick()
        runCurrent()

        assertEquals(listOf(BootModeTarget.BluetoothModule), sessionRepository.exitTargets)
        assertEquals(listOf<FirmwareUpdateEffect>(FirmwareUpdateEffect.ExitToSearch), effects)
        assertNull(session.transport.value)
        assertNull(session.reboot.value)
        // Связь не рвём, пока устройство само не перезагрузится: иначе команда не успеет уйти.
        assertEquals(0, connectionRepository.closeCount)
        linkDrop()
        runCurrent()
        assertEquals(1, connectionRepository.closeCount)
        assertEquals(0, sessionRepository.reconnectCount)
        advanceTimeBy(61_000)
        runCurrent()
        assertTrue(UpdatePhase.Finishing !in phases)
    }

    @Test
    fun `peripheral that does not answer the exit command is still left at once`() = test {
        tagInBootloader()
        repository.modulesResult = Response.Success(listOf(bluetoothModule))
        sessionRepository.exitHangs = true
        val (vm, effects) = viewModel(ConnectionTransport.BLE, peripheral = true)
        val phases = mutableListOf<UpdatePhase>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect { phases += it.phase } }

        vm.onExitBootClick()
        runCurrent()

        // Эффект и снятие транспорта — сразу, закрытие — после короткого ожидания ответа.
        assertEquals(listOf<FirmwareUpdateEffect>(FirmwareUpdateEffect.ExitToSearch), effects)
        assertEquals(listOf(BootModeTarget.BluetoothModule), sessionRepository.exitTargets)
        assertNull(session.transport.value)
        assertNull(session.reboot.value)
        assertEquals(0, connectionRepository.closeCount)
        advanceTimeBy(3_001)
        runCurrent()
        assertEquals(1, connectionRepository.closeCount)
        assertTrue(UpdatePhase.Finishing !in phases)
    }

    @Test
    fun `exit from the update after an error of a peripheral update leaves at once too`() = test {
        tagInBootloader()
        repository.modulesResult = Response.Success(listOf(bluetoothModule))
        val (vm, effects) = viewModel(ConnectionTransport.BLE, peripheral = true)
        confirmFile(vm)
        updateRepository.fail(FirmwareFailure.Write(WriteFailureReason.Crc))
        runCurrent()
        assertIs<UpdatePhase.Error>(vm.state.value.phase)

        vm.onRetry()
        runCurrent()
        vm.onExitBootClick()
        runCurrent()

        assertEquals(listOf<FirmwareUpdateEffect>(FirmwareUpdateEffect.ExitToSearch), effects)
        assertEquals(1, sessionRepository.exitCalls)
        assertNull(session.transport.value)
    }

    @Test
    fun `failed exit command after the update of a peripheral still ends the scenario`() = test {
        tagInBootloader()
        repository.modulesResult = Response.Success(listOf(bluetoothModule))
        sessionRepository.exitResults = listOf(Response.Error(IllegalStateException("no link")))
        val (vm, _) = viewModel(ConnectionTransport.BLE, peripheral = true)
        confirmFile(vm)
        updateRepository.emit(FirmwareUpdateProgress.Finished)
        runCurrent()

        assertEquals(UpdatePhase.Done, vm.state.value.phase)
        assertEquals(1, sessionRepository.exitCalls)
    }

    @Test
    fun `finished bluetooth module update of an alarm keeps the usual result and exit command`() = test {
        tagInBootloader()
        repository.modulesResult = Response.Success(listOf(bluetoothModule))
        val (vm, effects) = viewModel(ConnectionTransport.BLE)
        confirmFile(vm)
        updateRepository.emit(FirmwareUpdateProgress.Finished)
        runCurrent()

        assertEquals(UpdatePhase.Success, vm.state.value.phase)
        assertEquals(0, sessionRepository.exitCalls)

        // Кнопка поиска вне итога не сигнализации ничего не делает.
        vm.onSearchClick()
        runCurrent()
        assertEquals(emptyList(), effects)
        assertEquals(ConnectionTransport.BLE, session.transport.value)

        vm.onResultOk()
        runCurrent()
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        vm.onExitBootClick()
        runCurrent()
        assertEquals(UpdatePhase.Finishing, vm.state.value.phase)
        assertEquals(DeviceReboot.ToMain, session.reboot.value)
    }

    @Test
    fun `version chosen before the bootloader goes straight to the confirmation`() = test {
        prepareMain()
        val chosen = version("3.40", "old notes")
        requester.request(FirmwareBootRequest(1, FirmwareChannel.RELEASE, FirmwarePreselect.Version(chosen)))
        val (vm, _) = viewModel()

        val state = vm.state.value
        assertEquals(UpdatePhase.Confirm, state.phase)
        assertEquals(ConfirmUi("3.57", "3.40", "old notes", older = true), state.confirm)
        assertEquals(emptyList(), repository.latestCalls)
    }

    @Test
    fun `latest requested before the bootloader is fetched and confirmed without the source step`() = test {
        prepareMain()
        repository.latest[1L to FirmwareChannel.RELEASE] = Response.Success(version("3.57", "same"))
        requester.request(FirmwareBootRequest(1, FirmwareChannel.RELEASE, FirmwarePreselect.Latest))
        val (vm, _) = viewModel()

        assertEquals(UpdatePhase.Confirm, vm.state.value.phase)
        assertEquals(listOf(1L to FirmwareChannel.RELEASE), repository.latestCalls)

        vm.onCancelConfirm()
        runCurrent()
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
    }

    @Test
    fun `latest requested before the bootloader stays on the source step with factory can`() = test {
        sessionRepository.device = bootDevice.copy(can = CanInfo("0.00", "0000", isFactory = true))
        prepareMain()
        repository.latest[1L to FirmwareChannel.RELEASE] = Response.Success(version("3.61"))
        requester.request(FirmwareBootRequest(1, FirmwareChannel.RELEASE, FirmwarePreselect.Latest))
        val (vm, _) = viewModel()

        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertEquals(emptyList(), repository.latestCalls)
    }

    @Test
    fun `download fetches the latest version and asks for confirmation`() = test {
        prepareMain()
        repository.latest[1L to FirmwareChannel.RELEASE] = Response.Success(version("3.61", "notes"))
        val (vm, _) = viewModel()

        vm.onDownloadClick()
        runCurrent()

        val state = vm.state.value
        assertEquals(UpdatePhase.Confirm, state.phase)
        assertEquals(ConfirmUi("3.57", "3.61", "notes", older = false), state.confirm)
        assertEquals(listOf(1L to FirmwareChannel.RELEASE), repository.latestCalls)
    }

    @Test
    fun `an older server version is flagged on the confirmation`() = test {
        prepareMain()
        repository.latest[1L to FirmwareChannel.RELEASE] = Response.Success(version("3.9"))
        val (vm, _) = viewModel()

        vm.onDownloadClick()
        runCurrent()

        assertEquals(true, vm.state.value.confirm?.older)
    }

    @Test
    fun `failed download goes back to the source step with an error and cancel returns from confirmation`() = test {
        prepareMain()
        val (vm, _) = viewModel()

        vm.onDownloadClick()
        runCurrent()
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertEquals(FirmwareError.LoadFailed, vm.state.value.sourceError)

        repository.latest[1L to FirmwareChannel.RELEASE] = Response.Success(version("3.61"))
        vm.onDownloadClick()
        runCurrent()
        assertEquals(UpdatePhase.Confirm, vm.state.value.phase)
        assertEquals(null, vm.state.value.sourceError)

        vm.onCancelConfirm()
        runCurrent()
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertNull(vm.state.value.confirm)
    }

    @Test
    fun `no firmware on the server is a not found message with the can of the unit, not an error`() = test {
        sessionRepository.device = bootDevice.copy(can = CanInfo("1.03", "1124", isFactory = false, version = 103))
        prepareMain()
        repository.latest[1L to FirmwareChannel.RELEASE] = Response.Error(FirmwareNotFoundException())
        val (vm, _) = viewModel()

        vm.onDownloadClick()
        runCurrent()

        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertEquals(SourceNotFoundUi("1124", FirmwareChannel.RELEASE), vm.state.value.sourceNotFound)
        assertNull(vm.state.value.sourceError)

        vm.onChannelSelected(FirmwareChannel.BETA)
        runCurrent()
        assertNull(vm.state.value.sourceNotFound)
    }

    @Test
    fun `no firmware without a can filter is a not found message without a code`() = test {
        prepareMain()
        repository.latest[1L to FirmwareChannel.BETA] = Response.Error(FirmwareNotFoundException())
        val (vm, _) = viewModel()
        vm.onChannelSelected(FirmwareChannel.BETA)

        vm.onDownloadClick()
        runCurrent()

        assertEquals(SourceNotFoundUi(null, FirmwareChannel.BETA), vm.state.value.sourceNotFound)
        assertNull(vm.state.value.sourceError)
    }

    @Test
    fun `update runs through the stages and a finished update leaves the block in the bootloader`() = test {
        val vm = startedUpdate()
        assertEquals(UpdatePhase.Prepare, vm.state.value.phase)
        assertEquals(listOf(BootModeTarget.MainProgram), updateRepository.calls.map { it.first })
        assertEquals("3.61", updateRepository.calls.single().second.version)

        updateRepository.emit(FirmwareUpdateProgress.Preparing)
        updateRepository.emit(FirmwareUpdateProgress.Sending(42))
        runCurrent()
        assertEquals(UpdatePhase.Transfer(42), vm.state.value.phase)

        updateRepository.emit(FirmwareUpdateProgress.Verifying)
        runCurrent()
        assertEquals(UpdatePhase.Verify, vm.state.value.phase)

        updateRepository.emit(FirmwareUpdateProgress.Applying)
        runCurrent()
        assertEquals(UpdatePhase.Apply, vm.state.value.phase)
        // Блок мог бы перезагрузиться сам: обрыв связи на применении ожидаем.
        assertEquals(DeviceReboot.ToMain, session.reboot.value)

        updateRepository.emit(FirmwareUpdateProgress.Finished)
        runCurrent()
        assertEquals(UpdatePhase.Success, vm.state.value.phase)
        assertTrue(vm.state.value.locked)
        // Блок остался в загрузчике: экран успеха это показывает.
        assertTrue(vm.state.value.inBoot)

        // «OK» — обычное состояние выбора источника: можно выбрать другую прошивку или выйти командой.
        vm.onResultOk()
        runCurrent()
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertNull(vm.state.value.confirm)
        assertNull(session.reboot.value)
    }

    @Test
    fun `block that came back after applying without a result counts as success`() = test {
        val vm = startedUpdate()
        updateRepository.emit(FirmwareUpdateProgress.Applying)
        runCurrent()

        // Связь рвётся (ожидаемо) — это не «потеря связи», экран остаётся на применении.
        linkDrop()
        runCurrent()
        assertEquals(UpdatePhase.Apply, vm.state.value.phase)

        linkBack(workDevice)
        assertEquals(UpdatePhase.Success, vm.state.value.phase)
        // Экран результата ждёт «OK» — ожидание не снимается само.
        assertEquals(DeviceReboot.ToMain, session.reboot.value)

        vm.onResultOk()
        runCurrent()
        assertNull(session.reboot.value)
    }

    @Test
    fun `block that returns to the bootloader after applying waits for the sdk verdict`() = test {
        val vm = startedUpdate()
        updateRepository.emit(FirmwareUpdateProgress.Applying)
        runCurrent()
        linkDrop()
        runCurrent()

        linkBack(bootDevice)
        assertEquals(UpdatePhase.Apply, vm.state.value.phase)

        updateRepository.emit(FirmwareUpdateProgress.Finished)
        runCurrent()
        assertEquals(UpdatePhase.Success, vm.state.value.phase)
    }

    @Test
    fun `applying error reported by the sdk after the bootloader returned is shown`() = test {
        val vm = startedUpdate()
        updateRepository.emit(FirmwareUpdateProgress.Applying)
        runCurrent()
        linkDrop()
        runCurrent()
        linkBack(bootDevice)

        updateRepository.fail(FirmwareFailure.Write(WriteFailureReason.ApplyingError))
        runCurrent()

        assertEquals(UpdatePhase.Error(FailureKind.ApplyingError), vm.state.value.phase)
        assertNull(session.reboot.value)
    }

    @Test
    fun `write failure shows its reason and retry returns to the source step`() = test {
        val vm = startedUpdate()
        updateRepository.emit(FirmwareUpdateProgress.Sending(10))
        updateRepository.fail(FirmwareFailure.Write(WriteFailureReason.Crc))
        runCurrent()

        assertEquals(UpdatePhase.Error(FailureKind.Crc), vm.state.value.phase)
        assertEquals(false, vm.state.value.locked)

        vm.onRetry()
        runCurrent()
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertNull(vm.state.value.confirm)
    }

    @Test
    fun `unknown failure without a link drop is an error`() = test {
        val vm = startedUpdate()
        updateRepository.fail(FirmwareFailure.Unknown)
        runCurrent()
        advanceTimeBy(3_500)
        runCurrent()

        assertEquals(UpdatePhase.Error(FailureKind.Unknown), vm.state.value.phase)
    }

    @Test
    fun `untyped process error is an unknown failure and ends the process`() = test {
        val vm = startedUpdate()
        updateRepository.emit(FirmwareUpdateProgress.Sending(10))
        updateRepository.progress.emit(Response.Error(IllegalStateException("sdk")))
        runCurrent()
        advanceTimeBy(3_500)
        runCurrent()

        assertEquals(UpdatePhase.Error(FailureKind.Unknown), vm.state.value.phase)
        assertTrue(!vm.state.value.locked)
    }

    @Test
    fun `finished update rereads the block in the bootloader and shows the new version`() = test {
        val vm = startedUpdate()
        updateRepository.emit(FirmwareUpdateProgress.Sending(100))
        updateRepository.emit(FirmwareUpdateProgress.Applying)
        runCurrent()
        val reads = sessionRepository.deviceReads
        sessionRepository.device = bootDevice.copy(firmwareVersion = "VER3.61")

        updateRepository.emit(FirmwareUpdateProgress.Finished)
        runCurrent()

        assertEquals(UpdatePhase.Success, vm.state.value.phase)
        assertEquals(reads + 1, sessionRepository.deviceReads)
        assertEquals("3.61", vm.state.value.currentVersion)
        assertEquals("VER3.61", (session.state.value as DeviceSessionState.FirmwareBoot).device.firmwareVersion)

        vm.onResultOk()
        runCurrent()
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertEquals("3.61", vm.state.value.currentVersion)
    }

    @Test
    fun `crc failure rereads the block`() = test {
        assertRereadAfter(FirmwareFailure.Write(WriteFailureReason.Crc), FailureKind.Crc)
    }

    @Test
    fun `applying error rereads the block`() = test {
        assertRereadAfter(FirmwareFailure.Write(WriteFailureReason.ApplyingError), FailureKind.ApplyingError)
    }

    @Test
    fun `write timeout rereads the block`() = test {
        assertRereadAfter(FirmwareFailure.Write(WriteFailureReason.Timeout), FailureKind.Timeout)
    }

    private suspend fun TestScope.assertRereadAfter(failure: FirmwareFailure, kind: FailureKind) {
        val vm = startedUpdate()
        updateRepository.emit(FirmwareUpdateProgress.Sending(60))
        runCurrent()
        val reads = sessionRepository.deviceReads
        sessionRepository.device = bootDevice.copy(firmwareVersion = "VER3.59")

        updateRepository.fail(failure)
        runCurrent()

        assertEquals(UpdatePhase.Error(kind), vm.state.value.phase)
        assertEquals(reads + 1, sessionRepository.deviceReads)
        assertEquals("3.59", vm.state.value.currentVersion)
    }

    @Test
    fun `block that does not answer the reread keeps the result and the old version`() = test {
        val vm = startedUpdate()
        updateRepository.emit(FirmwareUpdateProgress.Sending(100))
        runCurrent()
        val reads = sessionRepository.deviceReads
        sessionRepository.deviceReadError = IllegalStateException("rebooting")

        updateRepository.emit(FirmwareUpdateProgress.Finished)
        runCurrent()
        advanceTimeBy(2_000)
        runCurrent()

        assertEquals(UpdatePhase.Success, vm.state.value.phase)
        assertEquals(reads + 3, sessionRepository.deviceReads)
        assertEquals("3.57", vm.state.value.currentVersion)
        assertEquals(DeviceSessionState.FirmwareBoot(bootDevice), session.state.value)

        vm.onResultOk()
        runCurrent()
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
    }

    @Test
    fun `failure while the link is down is not reread until the block returns`() = test {
        val vm = startedUpdate()
        updateRepository.emit(FirmwareUpdateProgress.Sending(60))
        runCurrent()
        linkDrop()
        runCurrent()
        val reads = sessionRepository.deviceReads

        updateRepository.fail(FirmwareFailure.Write(WriteFailureReason.LostPacket))
        runCurrent()
        assertEquals(reads, sessionRepository.deviceReads)

        sessionRepository.device = bootDevice.copy(firmwareVersion = "VER3.59")
        linkBack(sessionRepository.device)
        assertEquals("3.59", vm.state.value.currentVersion)
    }

    @Test
    fun `link loss in the middle of the transfer shows lost and the source step after the block returns`() = test {
        val vm = startedUpdate()
        updateRepository.emit(FirmwareUpdateProgress.Sending(30))
        runCurrent()

        linkDrop()
        runCurrent()
        assertEquals(UpdatePhase.Lost(updating = true), vm.state.value.phase)

        // Поток SDK падает уже после обрыва — это тот же обрыв, а не отдельная ошибка.
        updateRepository.fail(FirmwareFailure.Unknown)
        runCurrent()
        assertEquals(UpdatePhase.Lost(updating = true), vm.state.value.phase)

        linkBack(bootDevice)
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertNull(vm.state.value.confirm)
    }

    @Test
    fun `update keeps running while nobody watches the screen`() = test {
        val vm = startedUpdate()
        updateRepository.emit(FirmwareUpdateProgress.Sending(10))
        runCurrent()
        stateCollectors.forEach { it.cancel() }
        advanceTimeBy(10_000)
        runCurrent()

        // Процесс без подписчика state не отменён: поток SDK по-прежнему собирается.
        assertEquals(1, updateRepository.progress.subscriptionCount.value)
        updateRepository.emit(FirmwareUpdateProgress.Sending(80))
        updateRepository.emit(FirmwareUpdateProgress.Verifying)
        runCurrent()

        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()
        assertEquals(UpdatePhase.Verify, vm.state.value.phase)
        assertEquals(1, updateRepository.calls.size)
    }

    @Test
    fun `version picked in the archive while the screen is covered goes to the confirmation`() = test {
        prepareMain()
        val (vm, _) = viewModel()
        stateCollectors.forEach { it.cancel() }
        advanceTimeBy(10_000)
        runCurrent()

        picker.pick(version("3.55"))
        runCurrent()

        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()
        assertEquals(UpdatePhase.Confirm, vm.state.value.phase)
        assertEquals("3.55", vm.state.value.confirm?.newVersion)
    }

    /** Блок с Bluetooth-модулем в загрузчике (BLE), версия подтверждена, передача идёт. */
    private fun TestScope.startedBluetoothTransfer(percent: Int? = 30): FirmwareUpdateViewModel {
        sessionRepository.bluetoothVersions = listOf(
            Response.Success(
                BluetoothModule(
                    BluetoothModuleMode.BOOT,
                    BluetoothManufacturer("1", "BT-DX4G", "DX4G", "1.0", "1.14"),
                ),
            ),
        )
        prepareMain()
        repository.latest[2L to FirmwareChannel.RELEASE] = Response.Success(version("1.20"))
        requester.request(FirmwareBootRequest(2, FirmwareChannel.RELEASE))
        val (vm, _) = viewModel(ConnectionTransport.BLE)
        vm.onDownloadClick()
        runCurrent()
        vm.onConfirmUpdate()
        runCurrent()
        updateRepository.progress.tryEmit(Response.Success(FirmwareUpdateProgress.Sending(percent)))
        runCurrent()
        return vm
    }

    @Test
    fun `bluetooth transfer at zero percent is lost on a link drop and returns to the source step`() = test {
        val vm = startedBluetoothTransfer(percent = 0)

        linkDrop()
        runCurrent()
        assertEquals(UpdatePhase.Lost(updating = true), vm.state.value.phase)
        assertEquals(0, updateRepository.progress.subscriptionCount.value)

        linkBack(bootDevice)
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertNull(vm.state.value.confirm)
        assertEquals(1, updateRepository.calls.size)
    }

    @Test
    fun `bluetooth transfer survives a link drop and continues after the module returns`() = test {
        val vm = startedBluetoothTransfer()
        assertEquals(listOf(BootModeTarget.BluetoothModule), updateRepository.calls.map { it.first })

        linkDrop()
        runCurrent()
        assertEquals(UpdatePhase.Transfer(30, reconnecting = true), vm.state.value.phase)
        assertTrue(vm.state.value.locked)

        linkBack(bootDevice)
        assertEquals(UpdatePhase.Transfer(30), vm.state.value.phase)
        // Тот же процесс: обновление не перезапускалось, прогресс SDK продолжает двигать экран.
        assertEquals(1, updateRepository.calls.size)
        updateRepository.emit(FirmwareUpdateProgress.Sending(55))
        runCurrent()
        assertEquals(UpdatePhase.Transfer(55), vm.state.value.phase)
    }

    @Test
    fun `main program transfer over bluetooth survives a link drop without rereading the block`() = test {
        prepareMain()
        repository.latest[1L to FirmwareChannel.RELEASE] = Response.Success(version("3.61"))
        val (vm, _) = viewModel(ConnectionTransport.BLE)
        vm.onDownloadClick()
        runCurrent()
        vm.onConfirmUpdate()
        runCurrent()
        updateRepository.emit(FirmwareUpdateProgress.Sending(30))
        runCurrent()
        assertEquals(listOf(BootModeTarget.MainProgram), updateRepository.calls.map { it.first })
        val reads = sessionRepository.bluetoothReads

        linkDrop()
        runCurrent()
        assertEquals(UpdatePhase.Transfer(30, reconnecting = true), vm.state.value.phase)

        linkBack(bootDevice)
        assertEquals(UpdatePhase.Transfer(30), vm.state.value.phase)
        // Режим на переподключении не перечитывался: передача держит протокол блока.
        assertEquals(reads, sessionRepository.bluetoothReads)
        assertEquals(1, updateRepository.calls.size)

        // Передача закончилась — дальше (применение) режим блока снова определяется по связи.
        updateRepository.emit(FirmwareUpdateProgress.Verifying)
        runCurrent()
        linkDrop()
        runCurrent()
        linkBack(bootDevice)
        assertTrue(sessionRepository.bluetoothReads > reads)
    }

    @Test
    fun `bluetooth transfer that the sdk gave up on is lost and returns to the source step`() = test {
        val vm = startedBluetoothTransfer()
        linkDrop()
        runCurrent()

        updateRepository.fail(FirmwareFailure.Unknown)
        runCurrent()
        assertEquals(UpdatePhase.Lost(updating = true), vm.state.value.phase)

        linkBack(bootDevice)
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
    }

    @Test
    fun `link loss while choosing the source is lost without an update and the screen stays`() = test {
        prepareMain()
        val (vm, _) = viewModel()
        linkDrop()
        runCurrent()
        assertEquals(UpdatePhase.Lost(updating = false), vm.state.value.phase)

        vm.onReconnect()
        runCurrent()
        assertEquals(1, sessionRepository.reconnectCount)

        linkBack(bootDevice)
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
    }

    @Test
    fun `expected reboot into the bootloader shows entering until the block returns in it`() = test {
        sessionRepository.device = workDevice
        prepareMain()
        requester.request(FirmwareBootRequest(1, FirmwareChannel.RELEASE))
        val (vm, _) = viewModel()
        // Экран создан, пока блок ещё в рабочем режиме (хост показывает слот при ожидаемой перезагрузке).
        session.expectReboot(DeviceReboot.ToBoot)
        runCurrent()
        assertEquals(UpdatePhase.Entering, vm.state.value.phase)
        assertTrue(vm.state.value.locked)

        linkDrop()
        runCurrent()
        assertEquals(UpdatePhase.Entering, vm.state.value.phase)

        linkBack(bootDevice)
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertEquals(2, vm.state.value.moduleTitles.size)
    }

    @Test
    fun `back asks for confirmation on choice steps, is locked during the process and leaves after an error`() = test {
        prepareMain()
        val (vm, effects) = viewModel()

        vm.onBackClick()
        runCurrent()
        assertEquals(true, vm.state.value.exitDialog)
        vm.onExitDialogDismiss()
        runCurrent()
        assertEquals(false, vm.state.value.exitDialog)
        assertTrue(effects.isEmpty())

        vm.onBackClick()
        vm.onExitConfirm()
        runCurrent()
        assertEquals(listOf<FirmwareUpdateEffect>(FirmwareUpdateEffect.Exit), effects)
        assertEquals(false, vm.state.value.exitDialog)
    }

    @Test
    fun `back is ignored during the process and leaves at once after an error`() = test {
        val (vm, effects) = startedUpdateWithEffects()

        vm.onBackClick()
        runCurrent()
        assertEquals(false, vm.state.value.exitDialog)
        assertTrue(effects.isEmpty())

        updateRepository.fail(FirmwareFailure.Preparation)
        runCurrent()
        assertIs<UpdatePhase.Error>(vm.state.value.phase)
        vm.onBackClick()
        runCurrent()
        assertEquals(listOf<FirmwareUpdateEffect>(FirmwareUpdateEffect.Exit), effects)
    }

    @Test
    fun `archive is a one-shot effect and opens only from the source step`() = test {
        prepareMain()
        val (vm, effects) = viewModel()

        vm.onArchiveClick()
        runCurrent()
        assertEquals(
            listOf<FirmwareUpdateEffect>(
                FirmwareUpdateEffect.OpenArchive(
                    FirmwareArchiveRequest(
                        1,
                        FirmwareChannel.RELEASE,
                        "3.57",
                        "DX4G  77",
                        UpdateProfile.Main,
                        deviceName = "DX4G",
                    ),
                ),
            ),
            effects,
        )

        vm.onDisconnect()
        runCurrent()
        assertEquals(FirmwareUpdateEffect.Exit, effects.last())
    }

    @Test
    fun `version picked in the archive goes straight to the confirmation`() = test {
        prepareMain()
        val (vm, _) = viewModel()

        picker.pick(version("3.55", "old notes"))
        runCurrent()

        val state = vm.state.value
        assertEquals(UpdatePhase.Confirm, state.phase)
        assertEquals(ConfirmUi("3.57", "3.55", "old notes", older = true), state.confirm)

        // Выбор в другой фазе (например, пока идёт процесс) игнорируется.
        vm.onConfirmUpdate()
        runCurrent()
        picker.pick(version("3.99"))
        runCurrent()
        assertEquals(UpdatePhase.Prepare, vm.state.value.phase)
        assertEquals("3.55", vm.state.value.confirm?.newVersion)
    }

    @Test
    fun `file picked in the file manager goes to the confirmation and updates from that file`() = test {
        prepareMain()
        val (vm, _) = viewModel()

        vm.onFilePicked(FirmwareFilePickResult.Picked("X-4GADS_EG0_rls_v370.pld", "/tmp/fw.pld"))
        runCurrent()

        val state = vm.state.value
        assertEquals(UpdatePhase.Confirm, state.phase)
        assertEquals(listOf(BootModeTarget.MainProgram to "/tmp/fw.pld"), updateRepository.headerCalls)
        assertEquals(
            ConfirmUi("3.57", "3.70", "", older = false, localFile = true, fileName = "X-4GADS_EG0_rls_v370.pld"),
            state.confirm,
        )

        vm.onConfirmUpdate()
        runCurrent()
        assertEquals(listOf(BootModeTarget.MainProgram to "/tmp/fw.pld"), updateRepository.fileCalls)
        assertEquals(emptyList(), updateRepository.calls)
    }

    @Test
    fun `older file version for another unit is flagged and warned about on the confirmation`() = test {
        prepareMain()
        updateRepository.headers["/tmp/old.pld"] = Response.Success(FirmwareFileHeader("DX-90 r10", "3.55"))
        val (vm, _) = viewModel()

        vm.onFilePicked(FirmwareFilePickResult.Picked("old.pld", "/tmp/old.pld"))
        runCurrent()

        val confirm = vm.state.value.confirm
        assertEquals("3.55", confirm?.newVersion)
        assertEquals(true, confirm?.older)
        assertEquals(SystemNameMismatch("DX-90 r10", "DX4G"), confirm?.nameMismatch)
    }

    @Test
    fun `file without a version in the header shows its name instead`() = test {
        prepareMain()
        updateRepository.defaultHeader = Response.Success(FirmwareFileHeader(null, null))
        val (vm, _) = viewModel()

        vm.onFilePicked(FirmwareFilePickResult.Picked("fw.mld", "/tmp/fw.mld"))
        runCurrent()

        assertEquals(ConfirmUi("3.57", "fw.mld", "", older = false, localFile = true), vm.state.value.confirm)
    }

    @Test
    fun `file the sdk cannot parse is rejected and the confirmation is not opened`() = test {
        prepareMain()
        updateRepository.defaultHeader = Response.Error(IllegalStateException("not firmware"))
        val (vm, _) = viewModel()

        vm.onFilePicked(FirmwareFilePickResult.Picked("photo.jpg", "/tmp/photo.jpg"))
        runCurrent()
        vm.onConfirmUpdate()
        runCurrent()

        val state = vm.state.value
        assertEquals(UpdatePhase.Source, state.phase)
        assertEquals(FileError.Invalid, state.fileError)
        assertNull(state.confirm)
        assertEquals(emptyList(), updateRepository.fileCalls)
    }

    @Test
    fun `a new pick replaces the file still being parsed`() = test {
        prepareMain()
        updateRepository.headers["/tmp/a.pld"] = Response.Success(FirmwareFileHeader("DX4G", "3.60"))
        updateRepository.headers["/tmp/b.pld"] = Response.Success(FirmwareFileHeader("DX4G", "3.61"))
        val gate = CompletableDeferred<Unit>()
        updateRepository.headerGate = gate
        val (vm, _) = viewModel()

        vm.onFilePicked(FirmwareFilePickResult.Picked("a.pld", "/tmp/a.pld"))
        runCurrent()
        vm.onFilePicked(FirmwareFilePickResult.Picked("b.pld", "/tmp/b.pld"))
        runCurrent()
        assertEquals(UpdatePhase.Source, vm.state.value.phase)

        gate.complete(Unit)
        runCurrent()
        assertEquals("3.61", vm.state.value.confirm?.newVersion)
        vm.onConfirmUpdate()
        runCurrent()
        assertEquals(listOf(BootModeTarget.MainProgram to "/tmp/b.pld"), updateRepository.fileCalls)
    }

    @Test
    fun `a rejected pick cancels the file still being parsed`() = test {
        prepareMain()
        updateRepository.headerGate = CompletableDeferred()
        val (vm, _) = viewModel()

        vm.onFilePicked(FirmwareFilePickResult.Picked("a.pld", "/tmp/a.pld"))
        runCurrent()
        vm.onFilePicked(FirmwareFilePickResult.TooLarge)
        runCurrent()
        updateRepository.headerGate?.complete(Unit)
        runCurrent()

        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertEquals(FileError.TooLarge, vm.state.value.fileError)
    }

    @Test
    fun `cancelled file pick changes nothing and a rejected file shows its error until the next action`() = test {
        prepareMain()
        val (vm, _) = viewModel()

        vm.onFilePicked(FirmwareFilePickResult.Cancelled)
        runCurrent()
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertEquals(null, vm.state.value.fileError)

        vm.onFilePicked(FirmwareFilePickResult.TooLarge)
        runCurrent()
        assertEquals(FileError.TooLarge, vm.state.value.fileError)
        vm.onFilePicked(FirmwareFilePickResult.Failed)
        runCurrent()
        assertEquals(FileError.Failed, vm.state.value.fileError)

        vm.onChannelSelected(FirmwareChannel.BETA)
        runCurrent()
        assertEquals(null, vm.state.value.fileError)
    }

    @Test
    fun `exit command is offered over bluetooth`() = test {
        prepareMain()
        val (ble, _) = viewModel(ConnectionTransport.BLE)
        assertTrue(ble.state.value.canExitBoot)
    }

    @Test
    fun `microbot over usb exits the bootloader by command and waits for the work mode`() = test {
        sessionRepository.device = bootDevice.copy(systemName = "MB2")
        val microbot = alarmModule.copy(id = 5, kind = FirmwareModuleKind.Microbot, systemName = "MB2")
        repository.modulesResult = Response.Success(listOf(microbot, bluetoothModule))
        val (vm, _) = viewModel(ConnectionTransport.USB)
        assertTrue(vm.state.value.canExitBoot)

        vm.onExitBootClick()
        runCurrent()

        assertEquals(listOf(BootModeTarget.MainProgram), sessionRepository.exitTargets)
        assertEquals(DeviceReboot.ToMain, session.reboot.value)
        assertEquals(UpdatePhase.Finishing, vm.state.value.phase)

        linkDrop()
        runCurrent()
        linkBack(workDevice.copy(systemName = "MB2"))
        assertNull(session.reboot.value)
    }

    @Test
    fun `usb has no exit command for an alarm`() = test {
        prepareMain()
        val (usb, _) = viewModel(ConnectionTransport.USB)
        assertEquals(false, usb.state.value.canExitBoot)

        usb.onExitBootClick()
        runCurrent()
        assertEquals(0, sessionRepository.exitCalls)
    }

    @Test
    fun `exit command restarts the block and waits for it to come back`() = test {
        prepareMain()
        val (vm, _) = viewModel(ConnectionTransport.BLE)

        vm.onExitBootClick()
        runCurrent()

        assertEquals(listOf(BootModeTarget.MainProgram), sessionRepository.exitTargets)
        assertEquals(DeviceReboot.ToMain, session.reboot.value)
        assertEquals(UpdatePhase.Finishing, vm.state.value.phase)

        // Блок перезагрузился и вернулся в рабочий режим — ожидание снято, хост уйдёт со слота.
        linkDrop()
        runCurrent()
        linkBack(workDevice)
        assertNull(session.reboot.value)
    }

    @Test
    fun `block that comes back in the bootloader after the exit command returns to the source step`() = test {
        prepareMain()
        val (vm, _) = viewModel(ConnectionTransport.BLE)
        vm.onExitBootClick()
        runCurrent()

        linkDrop()
        runCurrent()
        assertEquals(UpdatePhase.Finishing, vm.state.value.phase)

        linkBack(bootDevice)
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertEquals(true, vm.state.value.exitError)
        assertNull(session.reboot.value)
    }

    @Test
    fun `exit command without the block coming back shows the link loss after the wait`() = test {
        prepareMain()
        val (vm, _) = viewModel(ConnectionTransport.BLE)
        vm.onExitBootClick()
        runCurrent()
        linkDrop()
        runCurrent()
        assertEquals(UpdatePhase.Finishing, vm.state.value.phase)

        advanceTimeBy(61_000)
        runCurrent()
        assertNull(session.reboot.value)
        assertEquals(UpdatePhase.Lost(updating = false), vm.state.value.phase)

        linkBack(bootDevice)
        assertEquals(UpdatePhase.Source, vm.state.value.phase)
    }

    @Test
    fun `failed exit command with the block still in the bootloader shows an error`() = test {
        prepareMain()
        sessionRepository.exitResults = listOf(Response.Error(IllegalStateException("no answer")))
        val (vm, _) = viewModel(ConnectionTransport.BLE)

        vm.onExitBootClick()
        runCurrent()

        val state = vm.state.value
        assertEquals(UpdatePhase.Source, state.phase)
        assertEquals(true, state.exitError)
        assertNull(session.reboot.value)
        // Одна команда на нажатие; повтор — кнопкой.
        assertEquals(1, sessionRepository.exitCalls)

        sessionRepository.exitResults = listOf(Response.Success(Unit))
        vm.onExitBootClick()
        runCurrent()
        assertEquals(false, vm.state.value.exitError)
        assertEquals(UpdatePhase.Finishing, vm.state.value.phase)
    }

    @Test
    fun `exit command is offered only on the source step`() = test {
        prepareMain()
        repository.latest[1L to FirmwareChannel.RELEASE] = Response.Success(version("3.61"))
        val (vm, _) = viewModel(ConnectionTransport.BLE)
        vm.onDownloadClick()
        runCurrent()
        assertEquals(UpdatePhase.Confirm, vm.state.value.phase)

        vm.onExitBootClick()
        runCurrent()

        assertEquals(0, sessionRepository.exitCalls)
    }

    @Test
    fun `block can from the bootloader filters download, opens the archive on it and is shown on the source step`() =
        test {
            sessionRepository.device = bootDevice.copy(can = CanInfo("1.03", "2154", isFactory = false, version = 103))
            prepareMain()
            repository.latest[1L to FirmwareChannel.RELEASE] =
                Response.Success(version("3.61").copy(canCode = "3312", canVersion = "1.01"))
            val (vm, effects) = viewModel()

            assertEquals(BlockCanUi("2154", "1.03"), vm.state.value.blockCan)
            assertEquals(BlockCanUi("2154", "1.03"), vm.state.value.sourceCan)

            vm.onArchiveClick()
            runCurrent()
            val request = (effects.single() as FirmwareUpdateEffect.OpenArchive).args
            assertEquals("2154", request.deviceCanCode)
            assertEquals(103, request.deviceCanVersion)
            assertEquals("1.03", request.deviceCanProfile)
            assertEquals(false, request.deviceCanFactory)

            vm.onDownloadClick()
            runCurrent()
            assertEquals(listOf<FirmwareCan?>(FirmwareCan("2154", 103, "1.03")), repository.latestCans)
            assertEquals(ConfirmCanUi("2154", "3312", "1.01"), vm.state.value.confirm?.can)
            assertEquals(false, vm.state.value.confirm?.can?.same)
        }

    @Test
    fun `factory can settings open the archive without a code and show factory settings`() = test {
        sessionRepository.device = bootDevice.copy(can = CanInfo("0.00", "0000", isFactory = true))
        prepareMain()
        val (vm, effects) = viewModel()

        assertEquals(BlockCanUi(null, null), vm.state.value.blockCan)
        assertEquals(BlockCanUi(null, null), vm.state.value.sourceCan)
        vm.onArchiveClick()
        runCurrent()
        val request = (effects.single() as FirmwareUpdateEffect.OpenArchive).args
        assertNull(request.deviceCanCode)
        assertEquals(true, request.deviceCanFactory)
    }

    @Test
    fun `source buttons ignore the block can for a module without can firmware`() = test {
        sessionRepository.device = bootDevice.copy(can = CanInfo("0.00", "0000", isFactory = true))
        val gps = alarmModule.copy(id = 7, kind = FirmwareModuleKind.GpsTracker, systemName = "GPS")
        repository.modulesResult = Response.Success(listOf(alarmModule, gps))
        val (vm, _) = viewModel()
        assertEquals(BlockCanUi(null, null), vm.state.value.sourceCan)

        vm.onModuleSelected(1)
        runCurrent()

        assertEquals(BlockCanUi(null, null), vm.state.value.blockCan)
        assertNull(vm.state.value.sourceCan)
    }

    @Test
    fun `block without single can firmware has no can row`() = test {
        prepareMain()
        val (vm, _) = viewModel()

        assertNull(vm.state.value.blockCan)
        assertNull(vm.state.value.sourceCan)
    }

    @Test
    fun `microbot in the bootloader gets its module and downloads under the block can`() = test {
        sessionRepository.device = bootDevice.copy(
            systemName = "MB2",
            can = CanInfo("1.03", "2154", isFactory = false, version = 103),
        )
        val microbot = alarmModule.copy(id = 5, kind = FirmwareModuleKind.Microbot, systemName = "MB2")
        repository.modulesResult = Response.Success(listOf(microbot, bluetoothModule))
        repository.latest[5L to FirmwareChannel.RELEASE] = Response.Success(version("3.61"))
        val (vm, effects) = viewModel()

        assertEquals(UpdatePhase.Source, vm.state.value.phase)
        assertEquals(listOf("Pandora DX 4G (MB2)"), vm.state.value.moduleTitles)

        vm.onArchiveClick()
        runCurrent()
        assertEquals(true, (effects.single() as FirmwareUpdateEffect.OpenArchive).args.canFilterAllowed)

        vm.onDownloadClick()
        runCurrent()
        assertEquals(listOf<FirmwareCan?>(FirmwareCan("2154", 103, "1.03")), repository.latestCans)
    }
}
