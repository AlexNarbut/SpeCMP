package ru.alarmtrade.specmp.feature.device.settings.ui.presentation.screen.editor

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlockedException
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlocker
import ru.alarmtrade.specmp.core.testing.FakePaneWidthStore
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.feature.configurator.testing.FakeLocalConfigurationsRepository
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.CanInfo
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceOperationMode
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ServicePin
import ru.alarmtrade.specmp.feature.device.interaction.domain.session.ServicePinCooldown
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDisarmRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession
import ru.alarmtrade.specmp.feature.device.presentation.core.navigation.ConfigurationPickKind
import ru.alarmtrade.specmp.feature.device.presentation.core.platform.SettingsFileSaveResult
import ru.alarmtrade.specmp.feature.device.settings.domain.model.CanCode
import ru.alarmtrade.specmp.feature.device.settings.domain.model.CanCodeSetting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.Channel
import ru.alarmtrade.specmp.feature.device.settings.domain.model.ChannelLogic
import ru.alarmtrade.specmp.feature.device.settings.domain.model.InputContactType
import ru.alarmtrade.specmp.feature.device.settings.domain.model.InputSetting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.InputValue
import ru.alarmtrade.specmp.feature.device.settings.domain.model.IntegerSetting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.Polarity
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SearchHighlights
import ru.alarmtrade.specmp.feature.device.settings.domain.model.Setting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingNameMatch
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingNode
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingValue
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsMismatchException
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSection
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSource
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsWrongPinException
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SwitchOutputSetting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SwitchSetting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.findNode
import ru.alarmtrade.specmp.feature.device.settings.domain.model.replace
import ru.alarmtrade.specmp.feature.device.settings.domain.model.settings
import ru.alarmtrade.specmp.feature.device.settings.domain.repository.DeviceSettingsRepository
import ru.alarmtrade.specmp.feature.device.settings.domain.service.DeviceSettingsSessionController
import ru.alarmtrade.specmp.feature.device.settings.domain.service.DeviceSettingsWrites
import ru.alarmtrade.specmp.feature.device.settings.domain.service.SettingsWrite
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.model.SettingsError
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarBrand
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarCard
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarFeatureGroup
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarModel
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarTrim
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CatalogQuery
import ru.alarmtrade.specmp.feature.vehicle.domain.model.VehicleDeviceFilter
import ru.alarmtrade.specmp.feature.vehicle.domain.repository.VehicleCatalogRepository

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceSettingsViewModelTest {

    // Unconfined: state — stateIn поверх _state, значение доходит сразу после интента.
    private val dispatcher = UnconfinedTestDispatcher()
    private val viewModels = mutableListOf<DeviceSettingsViewModel>()

    private val device = AlarmDevice(
        systemId = 1234567,
        systemName = "DX-9X",
        firmwareVersion = "VER3.57",
        mode = DeviceOperationMode.MAIN,
        features = emptySet(),
        can = null,
    )

    private val shock = SwitchSetting(11, "3.2.1", "Датчик удара", null, SettingValue.Switch(false), null, null)
    private val delay = IntegerSetting(12, "3.2.4", "Задержка", null, SettingValue.Integer(30), 0..120, "с", null, null)
    private val sensors = SettingsSection(10, "3.2", "Датчики", null, listOf(shock, delay))
    private val door = InputSetting(
        41, "4.1", "Концевик", null,
        SettingValue.Input(InputValue(listOf(true, false), InputContactType.NORMALLY_OPEN)),
        Channel(1, "IN1", emptyList()), Polarity.MINUS,
        availableLogics = listOf(ChannelLogic(0, "Двери", null), ChannelLogic(1, "Багажник", null)),
        enabledLogics = emptyList(),
    )
    private fun channel(id: Int, on: Boolean) = SwitchOutputSetting(
        id,
        "",
        "CH$id",
        null,
        SettingValue.SwitchOutput(on),
        Channel(id, "CH$id", emptyList()),
        Polarity.MINUS,
        emptyList(),
    )
    private val timerChannels =
        SettingsSection(50, "4.1.1", "Выбор канала", null, listOf(channel(51, true), channel(52, false)))
    private val tree = SettingsSection(
        0,
        "",
        "",
        null,
        listOf(SettingsSection(1, "3", "Охрана", null, listOf(sensors)), door, timerChannels, can),
    )
    private val can get() = CanCodeSetting(61, "6.1", "CAN-код", null, SettingValue.Can(CanCode("2154", 17)))

    private val repository = FakeSettingsRepository(tree)
    private val sessionRepository = FakeDeviceSessionRepository(device)
    private val paneWidths = FakePaneWidthStore()
    private val singleCanDevice = device.copy(can = CanInfo(firmwareVersion = "1.0", code = "2154", isFactory = false))
    private val cars = FakeCars()
    private val local = FakeLocalConfigurationsRepository()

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

    private class FakeSettingsWrites : DeviceSettingsWrites {
        val recorded = mutableListOf<SettingsWrite>()

        override fun writes(): Flow<Response<SettingsWrite>> = emptyFlow()

        override fun record(write: SettingsWrite) {
            recorded += write
        }
    }

    private val writes = FakeSettingsWrites()
    private val disarm = FakeDisarmRepository()

    // Время планировщика: settle() доводит отсчёт блокировки PIN до конца, а не крутит его вечно.
    private val pinCooldown = ServicePinCooldown(dispatcher.scheduler.timeSource)

    private fun TestScope.viewModel(
        source: SettingsSource = SettingsSource.Device,
        options: SettingsEditorOptions = SettingsEditorOptions(),
    ): DeviceSettingsViewModel {
        val dispatchers = testDispatchers(dispatcher)
        // USB: без чтения Bluetooth-модуля при подключении.
        val session = testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = ConnectionTransport.USB)
        val vm = DeviceSettingsViewModel(
            source,
            options,
            repository,
            repository,
            writes,
            local,
            paneWidths,
            cars,
            session,
            disarm,
            pinCooldown,
            dispatchers,
        )
            .also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        settle()
        return vm
    }

    /**
     * Сессия устройства и сборщики эффектов живут в `backgroundScope`, а `advanceUntilIdle` его работу не ждёт:
     * дотягиваем её `runCurrent` (без бесконечных циклов — несколько проходов достаточно).
     */
    private fun TestScope.settle() {
        repeat(SETTLE_PASSES) {
            advanceUntilIdle()
            runCurrent()
        }
    }

    private val withUnit = SettingsEditorOptions(canWriteToDevice = true)
    private val mineSource = SettingsSource.LocalConfiguration(3, "DX-9X", "Моя")
    private val savedConfiguration = SettingsSource.LocalConfiguration(100, "DX-9X", "Новая")

    private fun TestScope.effects(vm: DeviceSettingsViewModel): List<DeviceSettingsEffect> {
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        return effects
    }

    private fun TestScope.changed(source: SettingsSource, options: SettingsEditorOptions = withUnit) =
        viewModel(source, options).also {
            it.onValueChange(11, SettingValue.Switch(true))
            settle()
        }

    private fun DeviceSettingsViewModel.root() = (state.value.menu as LCEState.Content).content

    private fun DeviceSettingsViewModel.value(settingId: Int) = (root().findNode(settingId) as Setting).value

    private fun TestScope.passRereadDelay() {
        advanceTimeBy(REREAD_DELAY_MILLIS)
        runCurrent()
    }

    @Test
    fun `menu is read from the device with reload and the header shows the unit`() = test {
        sessionRepository.device = singleCanDevice
        val vm = viewModel()

        assertEquals(tree, vm.root())
        assertEquals(listOf(true), repository.openReloads)
        assertEquals(SettingsHeader("DX-9X", 1234567, "2154"), vm.state.value.header)
        assertTrue(vm.state.value.changedIds.isEmpty())
    }

    @Test
    fun `load from defaults compares, then puts values into the session and highlights them`() = test {
        repository.snapshotTree = tree.replace(shock.copy(value = SettingValue.Switch(true)))
        val vm = viewModel()
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }

        vm.onLoadRequest()
        assertEquals(SettingsDialog.LoadSources, vm.state.value.dialog)
        vm.onLoadSourcePick(LoadSourceKind.DEFAULTS)
        settle()

        val diff = assertIs<DiffState.Ready>(vm.state.value.diff)
        assertEquals(1, diff.diff.total)
        assertEquals(SettingsSource.Defaults("DX-9X"), repository.snapshotSources.single())
        assertTrue(vm.state.value.changedIds.isEmpty())

        vm.onDiffConfirm()
        settle()

        assertNull(vm.state.value.diff)
        assertEquals(setOf(11), vm.state.value.changedIds)
        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.Loaded(1)), effects)
        assertEquals(1, repository.discarded.size)
    }

    @Test
    fun `cloud load of a single CAN unit passes its CAN code to the car catalog`() = test {
        sessionRepository.device = singleCanDevice
        val vm = viewModel()

        vm.onLoadSourcePick(LoadSourceKind.CLOUD)

        val picker = vm.state.value.configurationPicker
        assertEquals(ConfigurationPickKind.CLOUD, picker?.kind)
        assertEquals("2154", picker?.firmwareCanCode)
    }

    @Test
    fun `cloud load of a multi CAN unit goes without CAN code`() = test {
        val vm = viewModel()

        vm.onLoadSourcePick(LoadSourceKind.CLOUD)

        assertEquals(ConfigurationPickKind.CLOUD, vm.state.value.configurationPicker?.kind)
        assertNull(vm.state.value.configurationPicker?.firmwareCanCode)
    }

    @Test
    fun `configuration of another model asks before comparing`() = test {
        val vm = viewModel()
        val other = SettingsSource.LocalConfiguration(5, "DX-4GS", "Нива")

        vm.onLoadSourcePick(LoadSourceKind.MINE)
        assertEquals(ConfigurationPickKind.MINE, vm.state.value.configurationPicker?.kind)
        vm.onConfigurationPicked(other)
        settle()

        val dialog = assertIs<SettingsDialog.ModelMismatch>(vm.state.value.dialog)
        assertEquals("DX-4GS", dialog.sourceDeviceName)
        assertNull(vm.state.value.diff)

        vm.onMismatchContinue()
        settle()
        assertIs<DiffState.Ready>(vm.state.value.diff)
    }

    @Test
    fun `load that does not fit the unit shows mismatch error`() = test {
        repository.snapshotTree = tree.replace(shock.copy(value = SettingValue.Switch(true)))
        repository.copyResult = Response.Error(SettingsMismatchException(IllegalStateException("size")))
        val vm = viewModel()

        vm.onLoadSourcePick(LoadSourceKind.DEFAULTS)
        settle()
        vm.onDiffConfirm()
        settle()

        assertEquals(SettingsDialog.LoadError(LoadErrorKind.MISMATCH), vm.state.value.dialog)
        assertTrue(vm.state.value.changedIds.isEmpty())
    }

    @Test
    fun `configuration of another size is rejected before comparing`() = test {
        repository.snapshotResult = Response.Error(SettingsMismatchException(IllegalStateException("size")))
        val vm = viewModel()

        vm.onLoadSourcePick(LoadSourceKind.DEFAULTS)
        settle()

        assertEquals(SettingsDialog.LoadError(LoadErrorKind.MISMATCH), vm.state.value.dialog)
        assertNull(vm.state.value.diff)
        assertEquals(listOf<SettingsSource?>(SettingsSource.Device), repository.snapshotReferences)
        assertTrue(repository.openedFiles.isEmpty())
        assertTrue(repository.discarded.isEmpty())
        assertTrue(vm.state.value.changedIds.isEmpty())
    }

    @Test
    fun `focus opens the section of the setting and the load menu once the menu is read`() = test {
        val vm = viewModel(options = SettingsEditorOptions(focusSettingId = delay.id, openLoadMenu = true))
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        settle()

        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.OpenSection(listOf(1, 10))), effects)
        assertEquals(SettingsDialog.LoadSources, vm.state.value.dialog)
        assertEquals(null, vm.state.value.pendingFocus)
    }

    @Test
    fun `retry after a failed compare keeps the session of the editor that owns the source`() = test {
        // «Записать в блок» из конфигурации: её сессию держит редактор конфигурации — не закрываем.
        val owned = SettingsSource.LocalConfiguration(5, "DX-9X", "Нива")
        repository.snapshotResult = Response.Error(IllegalStateException("snapshot"))
        val vm = viewModel(options = SettingsEditorOptions(loadOnOpen = owned))
        assertIs<DiffState.Error>(vm.state.value.diff)

        repository.snapshotResult = null
        vm.onDiffRetry()
        settle()

        assertIs<DiffState.Ready>(vm.state.value.diff)
        assertEquals(listOf<SettingsSource>(owned, owned), repository.snapshotSources)
        assertTrue(repository.closed.none { it == owned })
    }

    @Test
    fun `lost link while applying a configuration releases the progress and the snapshot`() = test {
        repository.snapshotTree = tree.replace(shock.copy(value = SettingValue.Switch(true)))
        repository.copyGate = CompletableDeferred<Unit>()
        val vm = viewModel()
        vm.onLoadSourcePick(LoadSourceKind.DEFAULTS)
        settle()

        vm.onDiffConfirm()
        settle()
        assertTrue(vm.state.value.isApplying)

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        settle()

        assertFalse(vm.state.value.isApplying)
        assertEquals(1, repository.discarded.size)
    }

    @Test
    fun `save to my configurations copies the current session`() = test {
        val vm = viewModel()

        vm.onSaveToRequest()
        vm.onSaveTargetPick(SaveTarget.MINE)
        assertNotNull(vm.state.value.saveForm)
        vm.onSaveFormChange("Нива без автозапуска", "")
        vm.onSaveFormSubmit()
        settle()

        assertEquals(
            listOf<Pair<String, SettingsSource>>("Нива без автозапуска" to SettingsSource.Device),
            local.createCalls,
        )
        assertNull(vm.state.value.saveForm)
    }

    @Test
    fun `my configuration saves itself, read-only source saves as new`() = test {
        val mine = viewModel(SettingsSource.LocalConfiguration(3, "DX-9X", "Моя"))
        assertEquals(BarAction.SAVE, mine.state.value.barAction)
        mine.onValueChange(11, SettingValue.Switch(true))
        settle()
        mine.onBarAction()
        settle()
        assertEquals(1, repository.saveCalls)
        assertTrue(mine.state.value.changedIds.isEmpty())

        val cloud = viewModel(SettingsSource.RemoteConfiguration(7, "DX-9X", "Облачная"))
        assertEquals(BarAction.SAVE_AS, cloud.state.value.barAction)
        assertTrue(cloud.state.value.source.isReadOnly)
        cloud.onValueChange(12, SettingValue.Integer(60))
        settle()
        cloud.onExitRequest()
        assertEquals(SettingsDialog.ExitSave, cloud.state.value.dialog)
        cloud.onExitSave()
        assertNull(cloud.state.value.dialog)
        assertEquals(true, cloud.state.value.saveForm?.exitAfter)
    }

    @Test
    fun `bar of each source with and without changes and unit`() = test {
        val readOnly = listOf(
            SettingsSource.RemoteConfiguration(7, "DX-9X", "Облачная"),
            SettingsSource.Defaults("DX-9X"),
            SettingsSource.File("copy.dxs", "DX-9X", inPlace = false),
        )
        readOnly.forEach { source ->
            listOf(SettingsEditorOptions(), withUnit).forEach { options ->
                val vm = viewModel(source, options)
                assertEquals(BarState(BarMain.SAVE_TO_MINE, enabled = true, changed = false), vm.state.value.bar)
                vm.onValueChange(11, SettingValue.Switch(!(vm.value(11) as SettingValue.Switch).enabled))
                settle()
                assertEquals(BarState(BarMain.SAVE_TO_MINE, enabled = true, changed = true), vm.state.value.bar)
            }
        }

        val editable = listOf(mineSource, SettingsSource.File("my.dxs", "DX-9X"))
        editable.forEach { source ->
            val noUnit = viewModel(source)
            assertEquals(BarState(BarMain.SAVE, enabled = false, changed = false), noUnit.state.value.bar)
            noUnit.onValueChange(12, SettingValue.Integer(45))
            settle()
            assertEquals(BarState(BarMain.SAVE, enabled = true, changed = true), noUnit.state.value.bar)

            val unit = viewModel(source, withUnit)
            assertEquals(BarState(BarMain.SAVE, enabled = true, changed = false), unit.state.value.bar)
            unit.onValueChange(12, SettingValue.Integer(50))
            settle()
            assertEquals(BarState(BarMain.SAVE, enabled = true, changed = true), unit.state.value.bar)
        }

        val device = viewModel()
        assertNull(device.state.value.bar)
        device.onValueChange(12, SettingValue.Integer(90))
        settle()
        assertEquals(BarState(BarMain.WRITE, enabled = true, changed = true), device.state.value.bar)
    }

    @Test
    fun `save without changes is disabled when the unit is gone`() = test {
        val mine = viewModel(mineSource, withUnit)
        assertEquals(true, mine.state.value.bar?.enabled)
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        settle()

        assertEquals(BarState(BarMain.SAVE, enabled = false, changed = false), mine.state.value.bar)
        mine.onBarAction()
        assertNull(mine.state.value.dialog)
        assertEquals(0, repository.saveCalls)
    }

    @Test
    fun `read-only source saves to mine at once without a unit`() = test {
        val cloud = viewModel(SettingsSource.RemoteConfiguration(7, "DX-9X", "Облачная"))
        val effects = effects(cloud)
        cloud.onBarAction()
        assertNull(cloud.state.value.dialog)
        assertNotNull(cloud.state.value.saveForm)
        cloud.onSaveFormSubmit()
        settle()

        assertNull(cloud.state.value.dialog)
        assertEquals(1, local.createCalls.size)
        assertEquals(
            listOf<DeviceSettingsEffect>(DeviceSettingsEffect.SavedToMine(savedConfiguration, switchTo = true)),
            effects,
        )
    }

    @Test
    fun `changes without a unit are saved at once`() = test {
        val mine = changed(mineSource, SettingsEditorOptions())
        val effects = effects(mine)
        mine.onBarAction()
        settle()

        assertNull(mine.state.value.dialog)
        assertEquals(1, repository.saveCalls)
        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.Saved), effects)
    }

    @Test
    fun `changes with a unit ask to save only or save and write`() = test {
        val mine = changed(mineSource)
        val effects = effects(mine)
        mine.onBarAction()
        assertEquals(SettingsDialog.SaveAndWrite(form = null), mine.state.value.dialog)
        assertEquals(0, repository.saveCalls)

        mine.onSaveChoice(thenWrite = false)
        settle()
        assertNull(mine.state.value.dialog)
        assertEquals(1, repository.saveCalls)
        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.Saved), effects)
    }

    @Test
    fun `save and write writes the configuration after it is saved`() = test {
        val mine = changed(mineSource)
        val effects = effects(mine)
        mine.onBarAction()
        mine.onSaveChoice(thenWrite = true)
        settle()

        assertEquals(1, repository.saveCalls)
        assertTrue(mine.state.value.changedIds.isEmpty())
        assertEquals(
            listOf(DeviceSettingsEffect.Saved, DeviceSettingsEffect.WriteToDevice(mineSource)),
            effects,
        )
    }

    @Test
    fun `failed save does not write, its retry saves and writes`() = test {
        val mine = changed(mineSource)
        val effects = effects(mine)
        repository.saveResult = Response.Error(IllegalStateException("disk"))
        mine.onBarAction()
        mine.onSaveChoice(thenWrite = true)
        settle()

        assertEquals(
            SettingsDialog.SaveError(SaveRetry.Source(exitAfter = false, thenWrite = true)),
            mine.state.value.dialog,
        )
        assertTrue(effects.isEmpty())

        repository.saveResult = Response.Success(Unit)
        mine.onSaveRetry()
        settle()
        assertEquals(
            listOf(DeviceSettingsEffect.Saved, DeviceSettingsEffect.WriteToDevice(mineSource)),
            effects,
        )
    }

    @Test
    fun `file in place confirms the overwrite before save and write`() = test {
        val file = SettingsSource.File("my.dxs", "DX-9X")
        val vm = changed(file)
        val effects = effects(vm)
        vm.onBarAction()
        vm.onSaveChoice(thenWrite = true)
        assertEquals(SettingsDialog.OverwriteConfirm(exitAfter = false, thenWrite = true), vm.state.value.dialog)
        assertEquals(0, repository.saveCalls)

        vm.onOverwriteConfirm()
        settle()
        assertEquals(1, repository.saveCalls)
        assertEquals(listOf(DeviceSettingsEffect.Saved, DeviceSettingsEffect.WriteToDevice(file)), effects)
    }

    @Test
    fun `save and write of another model asks before writing`() = test {
        val other = SettingsSource.LocalConfiguration(4, "DX-4", "Другая")
        val vm = changed(other)
        val effects = effects(vm)
        vm.onBarAction()
        vm.onSaveChoice(thenWrite = true)
        settle()

        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.Saved), effects)
        val mismatch = assertIs<SettingsDialog.ModelMismatch>(vm.state.value.dialog)
        assertTrue(mismatch.forWrite)
        vm.onMismatchContinue()
        assertEquals(listOf(DeviceSettingsEffect.Saved, DeviceSettingsEffect.WriteToDevice(other)), effects)
    }

    @Test
    fun `save without changes offers to write the configuration to the unit`() = test {
        val mine = viewModel(mineSource, withUnit)
        val effects = effects(mine)
        mine.onBarAction()
        assertEquals(SettingsDialog.WriteUnchanged, mine.state.value.dialog)

        mine.onWriteUnchangedConfirm()
        settle()
        assertNull(mine.state.value.dialog)
        assertEquals(0, repository.saveCalls)
        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.WriteToDevice(mineSource)), effects)
    }

    @Test
    fun `cancel in the save choices saves and writes nothing`() = test {
        val mine = changed(mineSource)
        val effects = effects(mine)
        mine.onBarAction()
        mine.onDialogDismiss()
        mine.onSaveChoice(thenWrite = true)
        settle()
        assertNull(mine.state.value.dialog)

        val clean = viewModel(mineSource, withUnit)
        val cleanEffects = effects(clean)
        clean.onBarAction()
        clean.onDialogDismiss()
        clean.onWriteUnchangedConfirm()
        settle()

        assertEquals(0, repository.saveCalls)
        assertTrue(effects.isEmpty())
        assertTrue(cleanEffects.isEmpty())
        assertEquals(setOf(11), mine.state.value.changedIds)
    }

    @Test
    fun `read-only source with a unit asks after the name form and switches to the saved one, then writes it`() = test {
        val cloud = changed(SettingsSource.RemoteConfiguration(7, "DX-9X", "Облачная"))
        val effects = effects(cloud)
        cloud.onBarAction()
        cloud.onSaveFormSubmit()
        val choice = assertIs<SettingsDialog.SaveAndWrite>(cloud.state.value.dialog)
        assertEquals("DX-9X", choice.form?.deviceName)
        assertNull(cloud.state.value.saveForm)
        assertTrue(local.createCalls.isEmpty())

        cloud.onSaveChoice(thenWrite = true)
        settle()
        assertEquals(1, local.createCalls.size)
        assertEquals(
            listOf<DeviceSettingsEffect>(
                DeviceSettingsEffect.SavedToMine(savedConfiguration, switchTo = true, thenWrite = true),
            ),
            effects,
        )
    }

    @Test
    fun `read-only source with a unit can be saved only, cancelled or fail without writing`() = test {
        val defaults = viewModel(SettingsSource.Defaults("DX-9X"), withUnit)
        val effects = effects(defaults)

        defaults.onBarAction()
        defaults.onSaveFormChange("Заводские", "")
        defaults.onSaveFormSubmit()
        assertIs<SettingsDialog.SaveAndWrite>(defaults.state.value.dialog)
        defaults.onDialogDismiss()
        settle()
        assertTrue(local.createCalls.isEmpty())

        defaults.onBarAction()
        defaults.onSaveFormChange("Заводские", "")
        defaults.onSaveFormSubmit()
        defaults.onSaveChoice(thenWrite = false)
        settle()
        assertEquals(
            listOf<DeviceSettingsEffect>(DeviceSettingsEffect.SavedToMine(savedConfiguration, switchTo = true)),
            effects,
        )

        local.createResult = Response.Error(IllegalStateException("db"))
        defaults.onBarAction()
        defaults.onSaveFormChange("Заводские", "")
        defaults.onSaveFormSubmit()
        defaults.onSaveChoice(thenWrite = true)
        settle()
        val retry = assertIs<SettingsDialog.SaveError>(defaults.state.value.dialog).retry
        assertEquals(true, (retry as SaveRetry.Mine).thenWrite)
        assertEquals(1, effects.size)
    }

    @Test
    fun `saving a read-only source before exit does not ask about the unit`() = test {
        val cloud = changed(SettingsSource.RemoteConfiguration(7, "DX-9X", "Облачная"))
        val effects = effects(cloud)
        cloud.onExitRequest()
        cloud.onExitSave()
        cloud.onSaveFormSubmit()
        settle()

        assertEquals(
            listOf(DeviceSettingsEffect.SavedToMine(savedConfiguration), DeviceSettingsEffect.Exit(ExitTarget.BACK)),
            effects,
        )
    }

    @Test
    fun `discarding changes closes the session without saving and reads the source again`() = test {
        val cloudSource = SettingsSource.RemoteConfiguration(7, "DX-9X", "Облачная")
        repository.onClose = { if (it == cloudSource) repository.reset() }
        val vm = viewModel(cloudSource)
        vm.onDiscardRequest()
        assertNull(vm.state.value.dialog)

        vm.onValueChange(11, SettingValue.Switch(true))
        vm.onValueChange(12, SettingValue.Integer(60))
        settle()
        assertEquals(setOf(11, 12), vm.state.value.changedIds)

        vm.onDiscardRequest()
        assertEquals(SettingsDialog.DiscardChanges, vm.state.value.dialog)
        vm.onDiscardConfirm()
        settle()

        assertNull(vm.state.value.dialog)
        assertEquals(listOf<SettingsSource>(cloudSource), repository.closed)
        assertEquals(0, repository.saveCalls)
        assertEquals(tree, vm.root())
        assertTrue(vm.state.value.changedIds.isEmpty())
        assertEquals(BarState(BarMain.SAVE_TO_MINE, enabled = true, changed = false), vm.state.value.bar)
    }

    @Test
    fun `discarding changes of the unit writes nothing to it`() = test {
        repository.onClose = { if (it == SettingsSource.Device) repository.reset() }
        val vm = viewModel()
        vm.onValueChange(11, SettingValue.Switch(true))
        settle()

        vm.onDiscardRequest()
        vm.onDiscardConfirm()
        settle()

        assertEquals(0, repository.saveCalls)
        assertEquals(listOf<SettingsSource>(SettingsSource.Device), repository.closed)
        assertEquals(SettingValue.Switch(false), vm.value(11))
        assertNull(vm.state.value.bar)
    }

    @Test
    fun `saving a read-only source to my configurations switches to the saved one, a copy or my source does not`() =
        test {
            val saved = SettingsSource.LocalConfiguration(100, "DX-9X", "Новая")
            val cloud = viewModel(SettingsSource.RemoteConfiguration(7, "DX-9X", "Облачная"))
            val effects = mutableListOf<DeviceSettingsEffect>()
            backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { cloud.sideEffect.collect { effects += it } }
            cloud.onValueChange(11, SettingValue.Switch(true))
            settle()

            cloud.onBarAction()
            cloud.onSaveFormSubmit()
            settle()
            assertEquals(
                listOf<DeviceSettingsEffect>(DeviceSettingsEffect.SavedToMine(saved, switchTo = true)),
                effects,
            )

            effects.clear()
            cloud.onCopyRequest("Копия")
            settle()
            assertEquals(
                listOf<DeviceSettingsEffect>(DeviceSettingsEffect.SavedToMine(saved, switchTo = false)),
                effects,
            )

            val mine = viewModel(SettingsSource.LocalConfiguration(3, "DX-9X", "Моя"))
            val mineEffects = mutableListOf<DeviceSettingsEffect>()
            backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) {
                mine.sideEffect.collect { mineEffects += it }
            }
            mine.onSaveToMineRequest()
            mine.onSaveFormSubmit()
            settle()
            assertEquals(
                listOf<DeviceSettingsEffect>(DeviceSettingsEffect.SavedToMine(saved, switchTo = false)),
                mineEffects,
            )
        }

    @Test
    fun `saving a read-only source before exit does not switch, it exits`() = test {
        val cloud = viewModel(SettingsSource.RemoteConfiguration(7, "DX-9X", "Облачная"))
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { cloud.sideEffect.collect { effects += it } }
        cloud.onValueChange(11, SettingValue.Switch(true))
        settle()

        cloud.onExitRequest()
        cloud.onExitSave()
        cloud.onSaveFormSubmit()
        settle()

        assertEquals(
            listOf(
                DeviceSettingsEffect.SavedToMine(SettingsSource.LocalConfiguration(100, "DX-9X", "Новая")),
                DeviceSettingsEffect.Exit(ExitTarget.BACK),
            ),
            effects,
        )
    }

    @Test
    fun `editor opened after saving to my configurations reports it once`() = test {
        val vm = viewModel(
            SettingsSource.LocalConfiguration(100, "DX-9X", "Новая"),
            SettingsEditorOptions(savedNotice = true),
        )
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        settle()

        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.SavedNotice), effects)
    }

    @Test
    fun `read error shows error and retry reads again`() = test {
        repository.openResult = Response.Error(IllegalStateException("timeout"))
        val vm = viewModel()
        assertIs<LCEState.Error<*>>(vm.state.value.menu)

        repository.openResult = null
        vm.onRetry()
        settle()

        assertEquals(tree, vm.root())
    }

    @Test
    fun `inline change is applied in the session and highlighted with section counters`() = test {
        val vm = viewModel()

        vm.onValueChange(11, SettingValue.Switch(true))
        settle()

        assertEquals(SettingValue.Switch(true), (vm.root().findNode(11) as Setting).value)
        assertEquals(setOf(11), vm.state.value.changedIds)
        // Корень (id 0) тоже считается: по нему помечается крошка «Все».
        assertEquals(mapOf(0 to 1, 1 to 1, 10 to 1), vm.state.value.sectionChanges)
    }

    @Test
    fun `returning the original value removes the highlight even if sdk still lists it as unsaved`() = test {
        val vm = viewModel()
        vm.onValueChange(12, SettingValue.Integer(45))
        settle()

        vm.onValueChange(12, SettingValue.Integer(30))
        settle()

        assertTrue(12 in repository.unsaved)
        assertTrue(vm.state.value.changedIds.isEmpty())
    }

    @Test
    fun `editor keeps the original value and applies the draft only on done`() = test {
        val vm = viewModel()

        vm.onSettingClick(12)
        vm.onDraftChange(SettingValue.Integer(60))
        assertEquals(SettingValue.Integer(30), vm.state.value.editing?.original)
        assertTrue(repository.setCalls.isEmpty())

        vm.onEditApply()
        settle()

        assertNull(vm.state.value.editing)
        assertEquals(listOf<Pair<Int, SettingValue>>(12 to SettingValue.Integer(60)), repository.setCalls)
    }

    @Test
    fun `out of range draft is not applied`() = test {
        val vm = viewModel()
        vm.onSettingClick(12)
        vm.onDraftChange(SettingValue.Integer(500))

        vm.onEditApply()
        settle()

        assertTrue(repository.setCalls.isEmpty())
    }

    @Test
    fun `switch does not open the editor`() = test {
        val vm = viewModel()
        vm.onSettingClick(11)
        assertNull(vm.state.value.editing)
    }

    @Test
    fun `write saves to the device, resets changes and reports the count`() = test {
        val vm = viewModel()
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        vm.onValueChange(11, SettingValue.Switch(true))
        settle()

        vm.onWrite()
        settle()

        assertEquals(1, repository.saveCalls)
        assertTrue(vm.state.value.changedIds.isEmpty())
        assertEquals(false, vm.state.value.isWriting)
        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.Written(1)), effects)
    }

    @Test
    fun `failed write keeps changes and shows the error dialog`() = test {
        val vm = viewModel()
        vm.onValueChange(11, SettingValue.Switch(true))
        settle()
        repository.saveResult = Response.Error(IllegalStateException("timeout"))

        vm.onWrite()
        settle()

        assertEquals(SettingsDialog.WriteError, vm.state.value.dialog)
        assertEquals(setOf(11), vm.state.value.changedIds)
        assertEquals(false, vm.state.value.isWriting)
    }

    @Test
    fun `exit with changes asks for confirmation, without changes exits`() = test {
        val vm = viewModel()
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }

        vm.onExitRequest()
        runCurrent()
        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.Exit(ExitTarget.BACK)), effects)

        vm.onValueChange(11, SettingValue.Switch(true))
        settle()
        vm.onExitRequest()
        assertEquals(SettingsDialog.ExitConfirm(ExitTarget.BACK), vm.state.value.dialog)

        vm.onExitWrite()
        settle()
        assertEquals(1, repository.saveCalls)
        assertEquals(DeviceSettingsEffect.Exit(ExitTarget.BACK), effects.last())
    }

    @Test
    fun `after reconnect the menu is read again and unsaved changes are dropped`() = test {
        val vm = viewModel()
        vm.onValueChange(11, SettingValue.Switch(true))
        settle()

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        settle()
        repository.reset()
        sessionRepository.link.value = DeviceLinkState.READY
        settle()

        // Чтения из блока (reload) — при входе и после переподключения; без reload — перечитывание после правки.
        assertEquals(listOf(true, true), repository.openReloads.filter { it })
        assertEquals(tree, vm.root())
        assertTrue(vm.state.value.changedIds.isEmpty())
    }

    @Test
    fun `tree width is restored from preferences and saved after resize`() = test {
        paneWidths.setWidthDp("settings.tree", 300)
        val vm = viewModel()
        assertEquals(300, vm.state.value.treeWidthDp)

        vm.onTreeWidthChange(360)

        assertEquals(360, vm.state.value.treeWidthDp)
        assertEquals(360, paneWidths.widthDp("settings.tree"))
    }

    @Test
    fun `input functions are edited in the window and applied on done`() = test {
        val vm = viewModel()

        vm.onSettingClick(41)
        assertEquals(
            SettingValue.Input(InputValue(listOf(true, false), InputContactType.NORMALLY_OPEN)),
            vm.state.value.editing?.original,
        )
        val draft = SettingValue.Input(InputValue(listOf(true, true), InputContactType.NORMALLY_CLOSED))
        vm.onDraftChange(draft)
        vm.onEditApply()
        settle()

        assertEquals(listOf<Pair<Int, SettingValue>>(41 to draft), repository.setCalls)
        assertEquals(draft, (vm.root().findNode(41) as Setting).value)
        assertEquals(setOf(41), vm.state.value.changedIds)
    }

    @Test
    fun `settings changed by the sdk as a side effect are shown after a change`() = test {
        val vm = viewModel()

        vm.onValueChange(52, SettingValue.SwitchOutput(true))
        runCurrent()

        // Сразу — только сама правка; соседний канал SDK уже выключил, но меню ещё не перечитано.
        assertEquals(SettingValue.SwitchOutput(true), vm.value(52))
        assertEquals(SettingValue.SwitchOutput(true), vm.value(51))

        settle()

        assertEquals(SettingValue.SwitchOutput(false), vm.value(51))
        assertEquals(SettingValue.SwitchOutput(true), vm.value(52))
        // SDK считает несохранённой только явно изменённую настройку (как в фейке): подсвечивается она.
        assertEquals(setOf(52), vm.state.value.changedIds)
    }

    @Test
    fun `change is shown as soon as the sdk accepts it, before the menu is reread`() = test {
        val vm = viewModel()
        val gate = CompletableDeferred<Unit>().also { repository.sessionGate = it }

        vm.onValueChange(11, SettingValue.Switch(true))
        runCurrent()

        assertEquals(SettingValue.Switch(true), vm.value(11))
        assertEquals(setOf(11), vm.state.value.changedIds)
        assertEquals(0, repository.sessionReads)

        passRereadDelay()
        assertEquals(1, repository.sessionReads)
        assertEquals(SettingValue.Switch(true), vm.value(11))

        gate.complete(Unit)
        settle()
        assertEquals(1, repository.sessionReads)
        assertEquals(SettingValue.Switch(true), vm.value(11))
        assertEquals(setOf(11), vm.state.value.changedIds)
    }

    @Test
    fun `quick changes reach the sdk in order and the menu is reread once after the last one`() = test {
        val vm = viewModel()

        vm.onValueChange(11, SettingValue.Switch(true))
        vm.onValueChange(12, SettingValue.Integer(45))
        vm.onValueChange(52, SettingValue.SwitchOutput(true))
        runCurrent()

        assertEquals(setOf(11, 12, 52), vm.state.value.changedIds)
        assertEquals(0, repository.sessionReads)

        settle()

        assertEquals(
            listOf<Pair<Int, SettingValue>>(
                11 to SettingValue.Switch(true),
                12 to SettingValue.Integer(45),
                52 to SettingValue.SwitchOutput(true),
            ),
            repository.setCalls,
        )
        assertEquals(1, repository.sessionReads)
        assertEquals(SettingValue.SwitchOutput(false), vm.value(51))
        assertEquals(setOf(11, 12, 52), vm.state.value.changedIds)
    }

    @Test
    fun `reread overtaken by a new change is dropped and the menu is reread again`() = test {
        val vm = viewModel()
        val gate = CompletableDeferred<Unit>().also { repository.sessionGate = it }
        vm.onValueChange(52, SettingValue.SwitchOutput(true))
        passRereadDelay()
        assertEquals(1, repository.sessionReads)

        repository.sessionGate = null
        vm.onValueChange(12, SettingValue.Integer(45))
        runCurrent()
        gate.complete(Unit)
        runCurrent()

        // Меню первого перечитывания не содержит второй правки — в state оно не попадает.
        assertEquals(SettingValue.Integer(45), vm.value(12))
        assertEquals(SettingValue.SwitchOutput(true), vm.value(51))
        assertEquals(1, repository.sessionReads)

        settle()

        assertEquals(2, repository.sessionReads)
        assertEquals(SettingValue.Integer(45), vm.value(12))
        assertEquals(SettingValue.SwitchOutput(false), vm.value(51))
        assertEquals(setOf(12, 52), vm.state.value.changedIds)
    }

    @Test
    fun `rejected change reports the failure and keeps the menu`() = test {
        val vm = viewModel()
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }

        vm.onValueChange(61, SettingValue.Can(CanCode("1111", null)))
        settle()

        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.SetValueFailed), effects)
        assertEquals(tree, vm.root())
        assertTrue(vm.state.value.changedIds.isEmpty())
        assertEquals(0, repository.sessionReads)
    }

    @Test
    fun `write right after a change rereads the menu itself and counts the change`() = test {
        val vm = viewModel()
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }

        vm.onValueChange(52, SettingValue.SwitchOutput(true))
        vm.onWrite()
        settle()

        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.Written(1)), effects)
        assertEquals(1, repository.sessionReads)
        assertEquals(1, repository.sessionReadsAtSave)
        assertEquals(SettingValue.SwitchOutput(false), vm.value(51))
        assertTrue(vm.state.value.changedIds.isEmpty())

        // «Как было» после записи — уже с каналом, который SDK выключил вместе с правкой.
        vm.onValueChange(51, SettingValue.SwitchOutput(true))
        settle()
        assertEquals(setOf(51), vm.state.value.changedIds)
    }

    @Test
    fun `lost link drops the pending reread`() = test {
        val vm = viewModel()
        vm.onValueChange(11, SettingValue.Switch(true))
        runCurrent()

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        settle()

        assertEquals(0, repository.sessionReads)
    }

    @Test
    fun `car of the stored can code is loaded for the row caption`() = test {
        val vm = viewModel()
        assertEquals("Polo", vm.state.value.cars[17]?.model)
    }

    @Test
    fun `single car found by code is attached to the code`() = test {
        val vm = viewModel()
        vm.onSettingClick(61)
        vm.onDraftChange(SettingValue.Can(CanCode("7001", null)))

        vm.onCarSearch()
        settle()

        val editing = assertNotNull(vm.state.value.editing)
        assertEquals(SettingValue.Can(CanCode("7001", 21)), editing.draft)
        assertEquals(LCEState.Content(listOf(cars.rio)), editing.carSearch)
    }

    @Test
    fun `several cars are offered to pick, none or no server keeps the code without a car`() = test {
        val vm = viewModel()
        vm.onSettingClick(61)
        vm.onDraftChange(SettingValue.Can(CanCode("7002", null)))
        vm.onCarSearch()
        settle()
        assertEquals(SettingValue.Can(CanCode("7002", null)), vm.state.value.editing?.draft)
        vm.onCarPick(22)
        assertEquals(SettingValue.Can(CanCode("7002", 22)), vm.state.value.editing?.draft)

        vm.onDraftChange(SettingValue.Can(CanCode("9999", null)))
        assertEquals(LCEState.None, vm.state.value.editing?.carSearch)
        cars.fail = true
        vm.onCarSearch()
        settle()
        assertEquals(LCEState.Error(SettingsError.LoadFailed), vm.state.value.editing?.carSearch)
    }

    @Test
    fun `car picked from the catalog sets code and car in the draft, cancel keeps the draft`() = test {
        val vm = viewModel()
        vm.onSettingClick(61)
        val before = vm.state.value.editing?.draft

        vm.onVehiclePickerOpen()
        assertTrue(vm.state.value.vehiclePicker)
        vm.onVehiclePickerClose()
        assertFalse(vm.state.value.vehiclePicker)
        assertEquals(before, vm.state.value.editing?.draft)

        vm.onVehiclePickerOpen()
        vm.onCarPicked(cars.solaris)

        val state = vm.state.value
        assertFalse(state.vehiclePicker)
        assertEquals(SettingValue.Can(CanCode("7002", 22)), state.editing?.draft)
        assertEquals(cars.solaris, state.cars[22])
    }

    @Test
    fun `factory reset asks for confirmation, resets the unit and reads the menu again`() = test {
        val vm = viewModel()
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        vm.onValueChange(11, SettingValue.Switch(true))
        settle()

        vm.onResetRequest()
        assertEquals(SettingsDialog.ResetConfirm, vm.state.value.dialog)
        assertEquals(0, repository.resetCalls)

        vm.onResetConfirm()
        settle()

        assertEquals(1, repository.resetCalls)
        assertEquals(false, vm.state.value.isResetting)
        assertEquals(tree, vm.root())
        assertTrue(vm.state.value.changedIds.isEmpty())
        assertTrue(DeviceSettingsEffect.ResetDone in effects)
    }

    @Test
    fun `repeated taps do not repeat a reset, a write with exit or a copy`() = test {
        val vm = viewModel()
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }

        vm.onResetRequest()
        vm.onResetConfirm()
        vm.onResetConfirm()
        settle()
        assertEquals(1, repository.resetCalls)

        vm.onValueChange(11, SettingValue.Switch(true))
        settle()
        vm.onExitRequest()
        vm.onExitWrite()
        vm.onExitWrite()
        settle()
        assertEquals(1, repository.saveCalls)
        assertEquals(1, effects.count { it is DeviceSettingsEffect.Exit })

        val copying = CompletableDeferred<Unit>()
        local.createGate = copying
        vm.onCopyRequest("Копия")
        vm.onCopyRequest("Копия")
        assertTrue(vm.state.value.isSaving)
        copying.complete(Unit)
        settle()
        assertEquals(1, local.createCalls.size)
        assertEquals(false, vm.state.value.isSaving)
    }

    @Test
    fun `failed factory reset shows the error and keeps the menu`() = test {
        val vm = viewModel()
        repository.resetResult = Response.Error(IllegalStateException("timeout"))

        vm.onResetRequest()
        vm.onResetConfirm()
        settle()

        assertEquals(SettingsDialog.ResetError, vm.state.value.dialog)
        assertEquals(false, vm.state.value.isResetting)
        assertEquals(tree, vm.root())
    }

    @Test
    fun `can code on a single can firmware unit leads to the firmware update instead of the editor`() = test {
        sessionRepository.device = singleCanDevice
        val vm = viewModel()
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }

        vm.onSettingClick(61)
        assertNull(vm.state.value.editing)
        assertEquals(SettingsDialog.SingleCanFirmware, vm.state.value.dialog)

        vm.onSingleCanUpdate()
        runCurrent()
        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.Exit(ExitTarget.FIRMWARE_UPDATE)), effects)
    }

    @Test
    fun `going to the firmware update with unsaved changes asks first and keeps the target`() = test {
        sessionRepository.device = singleCanDevice
        val vm = viewModel()
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        vm.onValueChange(11, SettingValue.Switch(true))
        settle()

        vm.onSettingClick(61)
        vm.onSingleCanUpdate()
        assertEquals(SettingsDialog.ExitConfirm(ExitTarget.FIRMWARE_UPDATE), vm.state.value.dialog)

        vm.onExitDiscard()
        runCurrent()
        assertEquals(DeviceSettingsEffect.Exit(ExitTarget.FIRMWARE_UPDATE), effects.last())
    }

    @Test
    fun `search finds settings by number`() = test {
        val vm = viewModel()
        vm.onSearchQueryChange("3.2.4")
        settle()

        assertEquals(listOf(12), vm.state.value.searchHits.map { it.node.id })
    }

    @Test
    fun `sdk name matches come first, local matches are added after them`() = test {
        repository.searchResult = Response.Success(listOf(SettingNameMatch(11, listOf(0..5))))
        val vm = viewModel()
        vm.onSearchQueryChange(" задер ")
        settle()

        assertEquals(listOf("задер"), repository.searchQueries)
        assertEquals(listOf(11, 12), vm.state.value.searchHits.map { it.node.id })
        assertEquals(SearchHighlights(name = listOf(0..5)), vm.state.value.searchHits[0].highlights)
        assertEquals(SearchHighlights(name = listOf(0..4)), vm.state.value.searchHits[1].highlights)
    }

    @Test
    fun `failed sdk search falls back to the local search`() = test {
        repository.searchResult = Response.Error(IllegalStateException("session closed"))
        val vm = viewModel()
        vm.onSearchQueryChange("3.2.4")
        settle()

        assertEquals(listOf(12), vm.state.value.searchHits.map { it.node.id })
        assertEquals(SearchHighlights(number = listOf(0..4)), vm.state.value.searchHits.single().highlights)
    }

    @Test
    fun `typed query reaches the state together with its hits`() = test {
        val vm = viewModel()
        vm.onSearchQueryChange("3.2.4")
        runCurrent()

        assertEquals("", vm.state.value.searchQuery)
        assertTrue(vm.state.value.searchHits.isEmpty())

        settle()
        assertEquals("3.2.4", vm.state.value.searchQuery)
        assertEquals(listOf(12), vm.state.value.searchHits.map { it.node.id })
    }

    @Test
    fun `configuration is read once and does not follow the unit connection`() = test {
        val vm = viewModel(SettingsSource.LocalConfiguration(3, "DX-9X", "Моя"))
        assertEquals(tree, vm.root())

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        settle()
        sessionRepository.link.value = DeviceLinkState.READY
        settle()

        assertEquals(listOf(true), repository.openReloads)
        assertNull(vm.state.value.header)
    }

    @Test
    fun `configuration to write is compared once after the first read, not after a reconnect`() = test {
        val owned = SettingsSource.LocalConfiguration(5, "DX-9X", "Нива")
        val vm = viewModel(options = SettingsEditorOptions(loadOnOpen = owned))
        assertIs<DiffState.Ready>(vm.state.value.diff)

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        settle()
        sessionRepository.link.value = DeviceLinkState.READY
        settle()

        assertNull(vm.state.value.diff)
        assertEquals(listOf<SettingsSource>(owned), repository.snapshotSources)
        assertEquals(1, repository.discarded.size)
    }

    @Test
    fun `dismissed compare discards its snapshot`() = test {
        val vm = viewModel()
        vm.onLoadSourcePick(LoadSourceKind.DEFAULTS)
        settle()
        assertIs<DiffState.Ready>(vm.state.value.diff)

        vm.onDiffDismiss()
        settle()

        assertNull(vm.state.value.diff)
        assertEquals(1, repository.discarded.size)
    }

    @Test
    fun `failed car caption is not requested again on every change`() = test {
        cars.summaryFails = true
        val vm = viewModel()
        vm.onValueChange(11, SettingValue.Switch(true))
        settle()
        vm.onValueChange(12, SettingValue.Integer(60))
        settle()

        assertEquals(listOf(17), cars.summaryCalls)
        assertTrue(vm.state.value.cars.isEmpty())
    }

    @Test
    fun `export keeps saving until the system save answers, then discards the snapshot`() = test {
        val vm = viewModel(SettingsSource.RemoteConfiguration(7, "DX-9X", "Облачная"))
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        vm.onValueChange(12, SettingValue.Integer(60))
        settle()

        vm.onExportRequest()
        settle()

        val export = assertIs<DeviceSettingsEffect.ExportFile>(effects.last())
        assertEquals("snapshot.dxs", export.path)
        assertTrue(vm.state.value.isSaving)
        assertTrue(repository.discarded.isEmpty())

        vm.onFileExported(SettingsFileSaveResult.Saved("Облачная.dxs"))
        settle()

        assertFalse(vm.state.value.isSaving)
        assertEquals(1, repository.discarded.size)
        assertEquals(DeviceSettingsEffect.FileSaved("Облачная.dxs"), effects.last())
        // Облачная конфигурация не сохраняет себя: после «как…» правки считаются сохранёнными.
        assertTrue(vm.state.value.changedIds.isEmpty())
    }

    @Test
    fun `cleared editor closes its session and discards leftover snapshots`() = test {
        val vm = viewModel()
        vm.onLoadSourcePick(LoadSourceKind.DEFAULTS)
        settle()
        assertIs<DiffState.Ready>(vm.state.value.diff)

        assertTrue(SettingsSource.Device !in repository.closed)

        ViewModelStore().apply { put("settings", vm) }.clear()
        settle()

        assertEquals(SettingsSource.Device, repository.closed.last())
        assertEquals(1, repository.discarded.size)
    }

    @Test
    fun `my configuration of the unit model is replaced with a fresh unit read and the menu is read again`() = test {
        val mineSource = SettingsSource.LocalConfiguration(3, "DX-9X", "Моя")
        val vm = viewModel(mineSource)
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        assertEquals(UnitReplace.AVAILABLE, vm.state.value.unitReplace)
        val readsBefore = repository.openReloads.size

        vm.onReplaceFromUnitRequest()
        assertEquals(SettingsDialog.ReplaceConfirm, vm.state.value.dialog)
        vm.onReplaceConfirm()
        settle()

        val snapshot = SettingsSource.File("unit.dxs", "DX-9X", fromDevice = true)
        assertEquals(listOf("DX-9X"), repository.deviceReads)
        assertEquals(listOf<Pair<SettingsSource, SettingsSource>>(mineSource to snapshot), local.replaceCalls)
        assertEquals(listOf(snapshot), repository.discarded)
        assertEquals(listOf<SettingsSource>(mineSource), repository.closed)
        assertEquals(listOf(true), repository.openReloads.drop(readsBefore))
        assertFalse(vm.state.value.isReplacing)
        assertNull(vm.state.value.dialog)
        assertEquals(DeviceSettingsEffect.ReplacedFromUnit, effects.last())
    }

    @Test
    fun `replace asks to discard unsaved changes first`() = test {
        val mineSource = SettingsSource.LocalConfiguration(3, "DX-9X", "Моя")
        repository.onClose = { if (it == mineSource) repository.reset() }
        val vm = viewModel(mineSource)
        vm.onValueChange(11, SettingValue.Switch(true))
        settle()

        vm.onReplaceFromUnitRequest()
        assertEquals(SettingsDialog.DiscardBeforeReplace, vm.state.value.dialog)
        vm.onReplaceDiscardConfirm()
        settle()

        assertEquals(listOf<SettingsSource>(mineSource), repository.closed)
        assertTrue(vm.state.value.changedIds.isEmpty())
        assertEquals(SettingsDialog.ReplaceConfirm, vm.state.value.dialog)
        assertTrue(repository.deviceReads.isEmpty())
        vm.onReplaceConfirm()
        settle()
        assertEquals(1, local.replaceCalls.size)
        assertEquals(0, repository.saveCalls)
    }

    @Test
    fun `replace is disabled for another model and hidden without a unit or outside my configurations`() = test {
        val other = viewModel(SettingsSource.LocalConfiguration(5, "DX-4GS", "Нива"))
        assertEquals(UnitReplace.OTHER_MODEL, other.state.value.unitReplace)
        other.onReplaceFromUnitRequest()
        assertNull(other.state.value.dialog)

        assertNull(viewModel(SettingsSource.RemoteConfiguration(7, "DX-9X", "Облачная")).state.value.unitReplace)
        assertNull(viewModel().state.value.unitReplace)

        val mine = viewModel(SettingsSource.LocalConfiguration(3, "DX-9X", "Моя"))
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        settle()
        assertNull(mine.state.value.unitReplace)
        mine.onReplaceFromUnitRequest()
        assertNull(mine.state.value.dialog)
        assertTrue(repository.deviceReads.isEmpty())
        assertTrue(local.replaceCalls.isEmpty())
    }

    @Test
    fun `failed unit read offers a retry and keeps the configuration`() = test {
        repository.unitSnapshot = Response.Error(IllegalStateException("link"))
        val vm = viewModel(SettingsSource.LocalConfiguration(3, "DX-9X", "Моя"))
        vm.onReplaceFromUnitRequest()
        vm.onReplaceConfirm()
        settle()

        assertEquals(SettingsDialog.ReplaceReadError, vm.state.value.dialog)
        assertTrue(local.replaceCalls.isEmpty())

        repository.unitSnapshot = Response.Success(SettingsSource.File("unit.dxs", "DX-9X", fromDevice = true))
        vm.onReplaceConfirm()
        settle()
        assertEquals(1, local.replaceCalls.size)
        assertNull(vm.state.value.dialog)
    }

    @Test
    fun `unit settings open read only with save to mine, never write to the unit, and drop the snapshot`() = test {
        val snapshot = SettingsSource.File("unit.dxs", "DX-9X", "DX-9X · 14.12.2026", fromDevice = true)
        val vm = viewModel(snapshot, SettingsEditorOptions(canWriteToDevice = true))

        assertEquals(SourceKind.UNIT, vm.state.value.source.kind)
        assertTrue(vm.state.value.source.isReadOnly)
        assertNull(vm.state.value.unitReplace)
        assertEquals(BarState(BarMain.SAVE_TO_MINE, enabled = true, changed = false), vm.state.value.bar)
        vm.onBarAction()
        assertEquals("DX-9X · 14.12.2026", vm.state.value.saveForm?.name)

        ViewModelStore().apply { put("settings", vm) }.clear()
        settle()
        assertEquals(listOf(snapshot), repository.discarded)
        assertEquals(0, repository.saveCalls)
    }

    private fun blocked(vararg blockers: ProgramModeBlocker): Response<Unit> =
        Response.Error(ProgramModeBlockedException(blockers.toSet()))

    private fun TestScope.blockedWrite(vararg blockers: ProgramModeBlocker): DeviceSettingsViewModel {
        val vm = viewModel()
        vm.onValueChange(11, SettingValue.Switch(true))
        settle()
        repository.saveResult = blocked(*blockers)
        vm.onWrite()
        settle()
        return vm
    }

    @Test
    fun `an armed unit blocks the write with a disarm dialog instead of the write error`() = test {
        val vm = blockedWrite(ProgramModeBlocker.ARMED, ProgramModeBlocker.IGNITION_ON)

        val dialog = assertIs<SettingsDialog.Blocked>(vm.state.value.dialog)
        assertTrue(dialog.block.canDisarm)
        assertEquals(BlockedSettingsAction.Write(exitTo = null), dialog.action)
        assertEquals(setOf(11), vm.state.value.changedIds)
        assertEquals(false, vm.state.value.isWriting)
    }

    @Test
    fun `disarming from the dialog writes the settings`() = test {
        val vm = blockedWrite(ProgramModeBlocker.ARMED)
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        repository.saveResult = Response.Success(Unit)

        vm.onBlockDisarm()
        settle()

        assertEquals(1, disarm.calls)
        assertNull(vm.state.value.dialog)
        assertTrue(vm.state.value.changedIds.isEmpty())
        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.Written(1)), effects)
    }

    @Test
    fun `a failed disarm stays in the dialog with an error`() = test {
        val vm = blockedWrite(ProgramModeBlocker.ARMED)
        disarm.results = listOf(Response.Error(IllegalStateException("no answer")))

        vm.onBlockDisarm()
        settle()

        assertTrue(assertIs<SettingsDialog.Blocked>(vm.state.value.dialog).block.disarmFailed)
        assertEquals(setOf(11), vm.state.value.changedIds)
    }

    @Test
    fun `a block without the armed reason only closes`() = test {
        val vm = blockedWrite(ProgramModeBlocker.SERVICE_MODE)

        assertFalse(assertIs<SettingsDialog.Blocked>(vm.state.value.dialog).block.canDisarm)
        vm.onBlockDisarm()
        vm.onDialogDismiss()
        settle()

        assertEquals(0, disarm.calls)
        assertNull(vm.state.value.dialog)
        assertEquals(setOf(11), vm.state.value.changedIds)
    }

    @Test
    fun `a blocked factory reset is repeated after disarming`() = test {
        val vm = viewModel()
        val effects = mutableListOf<DeviceSettingsEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        repository.resetResult = blocked(ProgramModeBlocker.ARMED)
        vm.onResetRequest()
        vm.onResetConfirm()
        settle()
        val dialog = assertIs<SettingsDialog.Blocked>(vm.state.value.dialog)
        assertEquals(BlockedSettingsAction.Reset, dialog.action)

        repository.resetResult = Response.Success(Unit)
        vm.onBlockDisarm()
        settle()

        assertNull(vm.state.value.dialog)
        assertEquals(DeviceSettingsEffect.ResetDone, effects.last())
    }

    private val wrongPin: Response<Unit> = Response.Error(SettingsWrongPinException(IllegalStateException("pin")))

    private fun TestScope.wrongPinWrite(): DeviceSettingsViewModel {
        val vm = viewModel()
        vm.onValueChange(11, SettingValue.Switch(true))
        settle()
        repository.saveResult = wrongPin
        vm.onWrite()
        settle()
        return vm
    }

    @Test
    fun `a wrong pin on write asks for the pin instead of the write error`() = test {
        val vm = wrongPinWrite()

        val dialog = assertIs<SettingsDialog.Pin>(vm.state.value.dialog)
        assertEquals(BlockedSettingsAction.Write(exitTo = null), dialog.action)
        assertEquals(device.systemId, dialog.systemId)
        assertEquals(0, dialog.pin.wrongCount)
        assertFalse(dialog.pin.wrong)
        assertEquals(setOf(11), vm.state.value.changedIds)
        assertFalse(vm.state.value.isWriting)
    }

    @Test
    fun `the entered pin is saved and the write is repeated`() = test {
        val vm = wrongPinWrite()
        val effects = effects(vm)
        repository.saveResult = Response.Success(Unit)

        vm.onPinSubmit("4321")
        settle()

        assertEquals(listOf(ServicePin.parseOrNull("4321")), sessionRepository.pins)
        assertEquals(2, repository.saveCalls)
        assertNull(vm.state.value.dialog)
        assertTrue(vm.state.value.changedIds.isEmpty())
        assertEquals(listOf<DeviceSettingsEffect>(DeviceSettingsEffect.Written(1)), effects)
    }

    @Test
    fun `a repeated wrong pin counts the attempt and locks the input`() = test {
        val vm = wrongPinWrite()

        vm.onPinSubmit("4321")
        runCurrent()

        val dialog = assertIs<SettingsDialog.Pin>(vm.state.value.dialog)
        assertEquals(1, dialog.pin.wrongCount)
        assertTrue(dialog.pin.wrong)
        assertFalse(dialog.pin.sending)
        assertNotNull(dialog.pin.lockedFor)
        assertTrue(pinCooldown.remainingNow(device.systemId) > Duration.ZERO)

        vm.onPinSubmit("5678")
        runCurrent()
        assertEquals(1, sessionRepository.pins.size)
        assertEquals(2, repository.saveCalls)
        settle()
    }

    @Test
    fun `a dismissed pin dialog only closes and keeps the changes`() = test {
        val vm = wrongPinWrite()

        vm.onDialogDismiss()
        settle()

        assertNull(vm.state.value.dialog)
        assertEquals(setOf(11), vm.state.value.changedIds)
        assertTrue(sessionRepository.pins.isEmpty())
        assertEquals(1, repository.saveCalls)
    }

    @Test
    fun `a wrong pin on factory reset asks for the pin and repeats the reset`() = test {
        val vm = viewModel()
        val effects = effects(vm)
        repository.resetResult = wrongPin
        vm.onResetRequest()
        vm.onResetConfirm()
        settle()
        assertEquals(BlockedSettingsAction.Reset, assertIs<SettingsDialog.Pin>(vm.state.value.dialog).action)

        repository.resetResult = Response.Success(Unit)
        vm.onPinSubmit("4321")
        settle()

        assertEquals(1, sessionRepository.pins.size)
        assertNull(vm.state.value.dialog)
        assertEquals(DeviceSettingsEffect.ResetDone, effects.last())
    }
}

/** Сессия SDK в памяти: правки меняют дерево и попадают в unsaved (SDK не убирает вернувшиеся значения). */
private class FakeSettingsRepository(private val initial: SettingsSection) :
    DeviceSettingsRepository,
    DeviceSettingsSessionController {
    var current = initial
    val unsaved = mutableSetOf<Int>()
    var openResult: Response<SettingsSection>? = null
    var saveResult: Response<Unit> = Response.Success(Unit)
    val openReloads = mutableListOf<Boolean>()

    /** Перечитывания из кэша сессии (без опроса блока). */
    val sessionReads get() = openReloads.count { !it }
    var sessionReadsAtSave = 0

    /** Перечитывание «висит», пока не завершён; меню — на момент начала чтения. */
    var sessionGate: CompletableDeferred<Unit>? = null
    val setCalls = mutableListOf<Pair<Int, SettingValue>>()
    var saveCalls = 0

    /** Блок перечитан после переподключения: правки сессии потеряны. */
    fun reset() {
        current = initial
        unsaved.clear()
    }

    override suspend fun open(source: SettingsSource, reload: Boolean): Response<SettingsSection> {
        // Снимки (сравнение, блок) читаются из файла; файл-конфигурация — обычная сессия.
        if (source is SettingsSource.File && (source.fromDevice || source.path == SNAPSHOT_PATH)) {
            openedFiles += source
            return Response.Success(snapshotTree)
        }
        openReloads += reload
        val result = openResult ?: Response.Success(current)
        // Как в SDK: чтение — работа без точек приостановки, отмена его не прерывает.
        if (!reload) withContext(NonCancellable) { sessionGate?.await() }
        return result
    }

    /** Меню снимка конфигурации (что загрузится). */
    var snapshotTree: SettingsSection = initial
    var copyResult: Response<SettingsSection>? = null

    /** Копирование «висит», пока не завершён (обрыв связи посреди загрузки). */
    var copyGate: CompletableDeferred<Unit>? = null
    var snapshotResult: Response<SettingsSource.File>? = null
    val snapshotSources = mutableListOf<SettingsSource>()
    val snapshotReferences = mutableListOf<SettingsSource?>()
    val openedFiles = mutableListOf<SettingsSource.File>()
    val discarded = mutableListOf<SettingsSource.File>()

    val closed = mutableListOf<SettingsSource>()

    /** Закрытие сессии без сохранения: правки сессии пропадают (задаёт тест для своего источника). */
    var onClose: (SettingsSource) -> Unit = {}

    override suspend fun close(source: SettingsSource): Response<Unit> {
        closed += source
        onClose(source)
        return Response.Success(Unit)
    }

    override fun discardSession(source: SettingsSource) {
        closed += source
    }

    override suspend fun setValue(source: SettingsSource, settingId: Int, value: SettingValue): Response<Setting> {
        setCalls += settingId to value
        val updated = when (val node: SettingNode? = current.findNode(settingId)) {
            is SwitchSetting -> node.copy(value = value as SettingValue.Switch)

            is IntegerSetting -> node.copy(value = value as SettingValue.Integer)

            is InputSetting -> node.copy(value = value as SettingValue.Input)

            is SwitchOutputSetting -> {
                // Как выбор таймерного канала: включение одного выключает остальные каналы раздела.
                if ((value as SettingValue.SwitchOutput).enabled) {
                    current.settings().filterIsInstance<SwitchOutputSetting>().filter { it.id != settingId }.forEach {
                        current = current.replace(it.copy(value = SettingValue.SwitchOutput(false)))
                    }
                }
                node.copy(value = value)
            }

            else -> return Response.Error(IllegalStateException("unsupported"))
        }
        current = current.replace(updated)
        unsaved += settingId
        return Response.Success(updated)
    }

    override suspend fun unsavedIds(source: SettingsSource): Response<Set<Int>> = Response.Success(unsaved.toSet())

    override suspend fun save(source: SettingsSource): Response<Unit> {
        saveCalls++
        sessionReadsAtSave = sessionReads
        if (saveResult is Response.Success) unsaved.clear()
        return saveResult
    }

    // Копирование снимка в сессию блока: значения конфигурации, unsaved SDK не меняется.
    override suspend fun copy(
        from: SettingsSource,
        to: SettingsSource,
        saveChanges: Boolean,
    ): Response<SettingsSection> {
        copyGate?.await()
        copyResult?.let { return it }
        if (from is SettingsSource.File) current = snapshotTree
        return Response.Success(current)
    }

    override suspend fun snapshot(
        from: SettingsSource,
        deviceName: String,
        sizeReference: SettingsSource?,
    ): Response<SettingsSource.File> {
        snapshotSources += from
        snapshotReferences += sizeReference
        snapshotResult?.let { return it }
        return Response.Success(SettingsSource.File(SNAPSHOT_PATH, deviceName))
    }

    override fun discardSnapshot(snapshot: SettingsSource.File) {
        discarded += snapshot
    }

    var unitSnapshot: Response<SettingsSource.File> =
        Response.Success(SettingsSource.File("unit.dxs", "DX-9X", fromDevice = true))
    val deviceReads = mutableListOf<String>()

    override suspend fun readDevice(deviceName: String): Response<SettingsSource.File> {
        deviceReads += deviceName
        return unitSnapshot
    }

    var resetResult: Response<Unit> = Response.Success(Unit)
    var resetCalls = 0
    var searchResult: Response<List<SettingNameMatch>> = Response.Success(emptyList())
    val searchQueries = mutableListOf<String>()

    override suspend fun search(source: SettingsSource, query: String): Response<List<SettingNameMatch>> {
        searchQueries += query
        return searchResult
    }

    override suspend fun resetDeviceToFactory(): Response<Unit> {
        resetCalls++
        if (resetResult is Response.Success) reset()
        return resetResult
    }
}

private class FakeCars : VehicleCatalogRepository {
    val polo = CarSummary(17, "Volkswagen", "Polo", "V", 2015..2020, "7000", null)
    val rio = CarSummary(21, "Kia", "Rio", "IV", 2017..2020, "7001", null)
    val solaris = CarSummary(22, "Hyundai", "Solaris", "II", 2017..2020, "7002", null)
    var fail = false
    val summaryCalls = mutableListOf<Int>()
    var summaryFails = false

    override suspend fun findByCanCode(
        canCode: String,
        device: VehicleDeviceFilter?,
        groups: Set<CarFeatureGroup>,
    ): Response<List<CarSummary>> = when {
        fail -> Response.Error(IllegalStateException("no server"))
        canCode == "7001" -> Response.Success(listOf(rio))
        canCode == "7002" -> Response.Success(listOf(rio, solaris))
        else -> Response.Success(emptyList())
    }

    override suspend fun summary(carId: Int, device: VehicleDeviceFilter?): Response<CarSummary> =
        listOf(polo, rio, solaris).also { summaryCalls += carId }.takeUnless { summaryFails }.orEmpty().firstOrNull {
            it.id ==
                carId
        }?.let { Response.Success(it) }
            ?: Response.Error(IllegalStateException("no car"))

    override suspend fun brands(query: CatalogQuery): Response<List<CarBrand>> = unused()
    override suspend fun models(query: CatalogQuery, brandId: Int): Response<List<CarModel>> = unused()
    override suspend fun trims(query: CatalogQuery, modelId: Int): Response<List<CarTrim>> = unused()
    override suspend fun card(
        carId: Int,
        device: VehicleDeviceFilter?,
        groups: Set<CarFeatureGroup>,
    ): Response<CarCard> = unused()

    private fun unused(): Response.Error = Response.Error(UnsupportedOperationException("not used by settings"))
}

private const val SETTLE_PASSES = 5
private const val SNAPSHOT_PATH = "snapshot.dxs"
private const val REREAD_DELAY_MILLIS = 300L
