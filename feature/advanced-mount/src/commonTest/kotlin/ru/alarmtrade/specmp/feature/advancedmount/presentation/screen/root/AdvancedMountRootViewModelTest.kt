package ru.alarmtrade.specmp.feature.advancedmount.presentation.screen.root

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.feature.advancedmount.domain.model.DeviceAccess
import ru.alarmtrade.specmp.feature.advancedmount.domain.repository.AdvancedMountRepository
import ru.alarmtrade.specmp.feature.advancedmount.presentation.model.MountError
import ru.alarmtrade.specmp.feature.advancedmount.presentation.model.MountSection
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.CanInfo
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceFeature
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceOperationMode
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession

@OptIn(ExperimentalCoroutinesApi::class)
class AdvancedMountRootViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val device = AlarmDevice(
        systemId = 1076884189,
        systemName = "DX4G",
        firmwareVersion = "VER3.57",
        mode = DeviceOperationMode.MAIN,
        features = setOf(DeviceFeature.FIRMWARE_UPDATE, DeviceFeature.SETTINGS, DeviceFeature.CLONE),
        can = null,
    )

    private class FakeMountRepository : AdvancedMountRepository {
        var access: Response<DeviceAccess> = Response.Success(DeviceAccess(hasAccess = true, message = ""))
        var verifyCount = 0
        var gate: CompletableDeferred<Unit>? = null
        var unread = 0
        override suspend fun verify(
            systemId: Long,
            systemName: String,
            firmwareVersion: String,
        ): Response<DeviceAccess> {
            verifyCount++
            gate?.await()
            return access
        }
        override fun observeUnreadChatCount(): Flow<Response<Int>> = flow {
            while (currentCoroutineContext().isActive) {
                emit(Response.Success(unread))
                delay(60_000)
            }
        }
        var remote: Flow<Response<Boolean>> = flowOf(Response.Success(true))
        override fun remoteMountAvailable(): Flow<Response<Boolean>> = remote
        override suspend fun isProductInfoEnabled(): Response<Boolean> = Response.Success(true)
    }

    private val sessionRepository = FakeDeviceSessionRepository(device)
    private val mountRepository = FakeMountRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private val viewModels = mutableListOf<AdvancedMountRootViewModel>()

    /** VM опрашивает непрочитанные бесконечно — в конце теста гасим его скоуп, иначе runTest не завершится. */
    private fun test(block: suspend TestScope.() -> Unit): TestResult = runTest(dispatcher) {
        try {
            block()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun TestScope.viewModel(
        transport: ConnectionTransport = ConnectionTransport.USB,
    ): Pair<AdvancedMountRootViewModel, MutableList<AdvancedMountRootEffect>> {
        val dispatchers = testDispatchers(dispatcher)
        val session = testDeviceSession(sessionRepository, dispatcher = dispatcher, transport = transport)
        val vm = AdvancedMountRootViewModel(session, mountRepository, dispatchers).also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        val effects = mutableListOf<AdvancedMountRootEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        runCurrent()
        return vm to effects
    }

    @Test
    fun `ready device is verified and sections are shown`(): TestResult = test {
        val (vm, _) = viewModel()
        val state = vm.state.value

        assertEquals(device, state.device)
        assertEquals(ConnectionTransport.USB, state.transport)
        assertEquals("351756051523999", state.imei)
        assertTrue(state.remoteAvailable)
        assertTrue(state.productInfo)
        val content = assertIs<MountAccess.Ready>(state.content.content)
        assertEquals(false, content.unsupported)
        assertTrue(MountSection.CLONE in content.sections)
    }

    @Test
    fun `remote mount error is shown as unavailable`(): TestResult = test {
        mountRepository.remote = flowOf(Response.Success(true), Response.Error(IllegalStateException("chat closed")))
        val (vm, _) = viewModel()

        assertEquals(false, vm.state.value.remoteAvailable)
    }

    @Test
    fun `sections are shown before the server answers`(): TestResult = test {
        val gate = CompletableDeferred<Unit>().also { mountRepository.gate = it }
        val (vm, _) = viewModel()

        val pending = assertIs<LCEState.Content<MountAccess, MountError>>(vm.state.value.content)
        assertTrue(MountSection.CLONE in assertIs<MountAccess.Ready>(pending.content).sections)
        assertTrue(pending.isUpdating)
        assertEquals(false, vm.state.value.verified)

        gate.complete(Unit)
        runCurrent()
        val checked = assertIs<LCEState.Content<MountAccess, MountError>>(vm.state.value.content)
        assertIs<MountAccess.Ready>(checked.content)
        assertEquals(false, checked.isUpdating)
        assertTrue(vm.state.value.verified)
    }

    @Test
    fun `verify error keeps sections and retry clears the error`(): TestResult = test {
        mountRepository.access = Response.Error(IllegalStateException("offline"))
        val (vm, _) = viewModel()
        assertIs<MountAccess.Ready>(vm.state.value.content.content)
        assertEquals(MountError.VerifyFailed, vm.state.value.content.verifyError)
        assertEquals(false, vm.state.value.verified)

        val gate = CompletableDeferred<Unit>().also { mountRepository.gate = it }
        mountRepository.access = Response.Success(DeviceAccess(true, ""))
        vm.onRetry()
        runCurrent()
        assertEquals(null, vm.state.value.content.verifyError)
        assertIs<MountAccess.Ready>(vm.state.value.content.content)

        gate.complete(Unit)
        runCurrent()
        assertEquals(null, vm.state.value.content.verifyError)
        assertTrue(vm.state.value.verified)
    }

    @Test
    fun `denied access replaces sections with the server message`(): TestResult = test {
        val gate = CompletableDeferred<Unit>().also { mountRepository.gate = it }
        mountRepository.access = Response.Success(DeviceAccess(hasAccess = false, message = "Блок заблокирован"))
        val (vm, _) = viewModel()
        assertIs<MountAccess.Ready>(vm.state.value.content.content)

        gate.complete(Unit)
        runCurrent()
        assertEquals(LCEState.Content(MountAccess.Denied("Блок заблокирован")), vm.state.value.content)
        assertEquals(false, vm.state.value.verified)
    }

    @Test
    fun `retry from denied keeps the refusal until the server answers`(): TestResult = test {
        mountRepository.access = Response.Success(DeviceAccess(hasAccess = false, message = "Блок заблокирован"))
        val (vm, _) = viewModel()

        val gate = CompletableDeferred<Unit>().also { mountRepository.gate = it }
        mountRepository.access = Response.Success(DeviceAccess(true, ""))
        vm.onRetry()
        runCurrent()
        assertIs<MountAccess.Denied>(vm.state.value.content.content)

        gate.complete(Unit)
        runCurrent()
        assertIs<MountAccess.Ready>(vm.state.value.content.content)
    }

    @Test
    fun `remote mount is subscribed only after a successful verify`(): TestResult = test {
        mountRepository.access = Response.Error(IllegalStateException("offline"))
        val (vm, _) = viewModel()
        assertIs<MountAccess.Ready>(vm.state.value.content.content)
        assertEquals(false, vm.state.value.remoteAvailable)

        mountRepository.access = Response.Success(DeviceAccess(true, ""))
        vm.onRetry()
        runCurrent()
        assertTrue(vm.state.value.remoteAvailable)
    }

    @Test
    fun `reconnect of the same device re-verifies after a verify error`(): TestResult = test {
        mountRepository.access = Response.Error(IllegalStateException("offline"))
        val (vm, _) = viewModel()
        assertEquals(1, mountRepository.verifyCount)

        mountRepository.access = Response.Success(DeviceAccess(true, ""))
        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        sessionRepository.link.value = DeviceLinkState.READY
        runCurrent()

        assertEquals(2, mountRepository.verifyCount)
        assertEquals(null, vm.state.value.content.verifyError)
        assertTrue(vm.state.value.verified)
    }

    @Test
    fun `unread features show the unsupported menu`(): TestResult = test {
        sessionRepository.device = device.copy(features = null)
        val (vm, _) = viewModel()

        val content = assertIs<MountAccess.Ready>(vm.state.value.content.content)
        assertTrue(content.unsupported)
        assertEquals(
            listOf(
                MountSection.ASSISTANT,
                MountSection.FIRMWARE_UPDATE,
                MountSection.VEHICLES,
                MountSection.SUPPORT_CHAT,
            ),
            content.sections,
        )
    }

    @Test
    fun `factory CAN locks configuration sections behind the CAN dialog`(): TestResult = test {
        sessionRepository.device = device.copy(can = CanInfo(firmwareVersion = "12.05", code = "", isFactory = true))
        val (vm, effects) = viewModel()
        assertTrue(vm.state.value.canLocked)

        vm.onSectionClick(MountSection.CLONE)
        assertEquals(MountDialog.CAN_UPDATE, vm.state.value.dialog)
        assertTrue(effects.isEmpty())

        vm.onSectionClick(MountSection.FIRMWARE_UPDATE)
        assertEquals(
            listOf<AdvancedMountRootEffect>(AdvancedMountRootEffect.OpenSection(MountSection.FIRMWARE_UPDATE)),
            effects,
        )

        effects.clear()
        vm.onCanUpdateConfirm()
        runCurrent()
        assertEquals(null, vm.state.value.dialog)
        // Переход к обновлению — экран проверки прошивок (он сам запрашивает PIN и вход в загрузчик), не прямая команда.
        assertEquals(
            listOf<AdvancedMountRootEffect>(AdvancedMountRootEffect.OpenSection(MountSection.FIRMWARE_UPDATE)),
            effects,
        )
        assertEquals(0, sessionRepository.bootCalls)
    }

    @Test
    fun `state check over bluetooth opens with diagnostics tabs`(): TestResult = test {
        sessionRepository.device = device.copy(can = CanInfo(firmwareVersion = "12.05", code = "", isFactory = false))
        val (vm, effects) = viewModel(transport = ConnectionTransport.BLE)

        vm.onSectionClick(MountSection.CHECK_STATE)
        vm.onSectionClick(MountSection.CAN_DIAGNOSTICS)

        assertEquals(
            listOf<AdvancedMountRootEffect>(
                AdvancedMountRootEffect.OpenSection(MountSection.CHECK_STATE, checkStateDiagnostics = true),
                AdvancedMountRootEffect.OpenSection(MountSection.CAN_DIAGNOSTICS),
            ),
            effects,
        )
    }

    @Test
    fun `state check with factory CAN opens without diagnostics tabs`(): TestResult = test {
        sessionRepository.device = device.copy(can = CanInfo(firmwareVersion = "12.05", code = "", isFactory = true))
        val (vm, effects) = viewModel(transport = ConnectionTransport.BLE)

        vm.onSectionClick(MountSection.CHECK_STATE)

        assertEquals(
            listOf<AdvancedMountRootEffect>(
                AdvancedMountRootEffect.OpenSection(MountSection.CHECK_STATE, checkStateDiagnostics = false),
            ),
            effects,
        )
    }

    @Test
    fun `chat tile opens support chat and unread count is polled`(): TestResult = test {
        mountRepository.unread = 2
        val (vm, effects) = viewModel()
        assertEquals(2, vm.state.value.unreadCount)

        mountRepository.unread = 5
        advanceTimeBy(60_001)
        runCurrent()
        assertEquals(5, vm.state.value.unreadCount)

        vm.onSectionClick(MountSection.SUPPORT_CHAT)
        assertEquals(listOf<AdvancedMountRootEffect>(AdvancedMountRootEffect.OpenSupportChat), effects)
    }

    @Test
    fun `mount passport tile opens passports of the connected unit even with factory CAN`(): TestResult = test {
        sessionRepository.device = device.copy(can = CanInfo(firmwareVersion = "12.05", code = "", isFactory = true))
        val (vm, effects) = viewModel()

        vm.onSectionClick(MountSection.MOUNT_PASSPORT)
        runCurrent()

        assertEquals(null, vm.state.value.dialog)
        assertEquals(
            listOf<AdvancedMountRootEffect>(AdvancedMountRootEffect.OpenMountPassport(device.systemId)),
            effects,
        )
    }

    @Test
    fun `reconnect of the same device keeps sections without re-verify`(): TestResult = test {
        val (vm, _) = viewModel()
        assertEquals(1, mountRepository.verifyCount)

        sessionRepository.link.value = DeviceLinkState.DISCONNECTED
        runCurrent()
        sessionRepository.link.value = DeviceLinkState.READY
        runCurrent()

        assertEquals(1, mountRepository.verifyCount)
        assertIs<MountAccess.Ready>(vm.state.value.content.content)
    }
}
