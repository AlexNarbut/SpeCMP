package ru.alarmtrade.specmp.feature.device.selection.ui.presentation.screen.scan

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.permissions.common.DeniedAlwaysException
import ru.alarmtrade.permissions.common.Permission
import ru.alarmtrade.permissions.common.PermissionState
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.permissions.DeviceAccessRequirement
import ru.alarmtrade.specmp.core.testing.FakeAppForegroundProvider
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceConnectionState
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceConnectionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession
import ru.alarmtrade.specmp.feature.device.selection.domain.model.DeviceKind
import ru.alarmtrade.specmp.feature.device.selection.domain.model.DeviceTransport
import ru.alarmtrade.specmp.feature.device.selection.domain.model.ScannedDevice
import ru.alarmtrade.specmp.feature.device.selection.domain.model.ScannedDeviceMode
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.model.DeviceUiItem
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.model.canRemovePhoneBond
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.model.toUiItem

class ScanDeviceViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun dispatchers() = testDispatchers(testDispatcher)

    private var lastSession: DeviceSession? = null

    private val foregroundProvider = FakeAppForegroundProvider()

    // Связь в тестах поиска не поднимается: сессия только запоминает транспорт.
    private fun TestScope.deviceSession(connection: FakeDeviceConnectionRepository) = testDeviceSession(
        FakeDeviceSessionRepository(link = MutableStateFlow(DeviceLinkState.DISCONNECTED)),
        connection,
        dispatcher = testDispatcher,
    ).also { lastSession = it }

    private fun TestScope.viewModel(
        scan: FakeDeviceScanRepository = FakeDeviceScanRepository(),
        connection: FakeDeviceConnectionRepository = FakeDeviceConnectionRepository(),
        permissions: FakePermissionsProvider = FakePermissionsProvider(),
        serialEnabled: Boolean = false,
        alarmsOnly: Boolean = false,
    ) = ScanDeviceViewModel(
        scan,
        connection,
        deviceSession(connection),
        permissions,
        foregroundProvider,
        dispatchers(),
        scan.transports,
        serialEnabled,
        alarmsOnly,
    )

    private val comPort = ScannedDevice.Serial(
        id = "/dev/ttyUSB0",
        name = "CP2102",
        vendorId = 0x10C4,
        productId = 0xEA60,
    )

    private fun comScan() = FakeDeviceScanRepository(
        serial = listOf(comPort),
        transports = setOf(DeviceTransport.BLE, DeviceTransport.USB, DeviceTransport.SERIAL),
    )

    @Test
    fun `com ports are not searched unless enabled`() = runTest(testDispatcher) {
        val viewModel = viewModel(scan = comScan())
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        assertTrue(DeviceTransport.SERIAL !in viewModel.state.value.supportedTransports)
        assertTrue(viewModel.state.value.devices !is LCEState.Content)
    }

    @Test
    fun `picking com port connects it and attaches serial session`() = runTest(testDispatcher) {
        val connection = FakeDeviceConnectionRepository()
        val effects = mutableListOf<ScanDeviceEffect>()
        val viewModel = viewModel(scan = comScan(), connection = connection, serialEnabled = true)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        val item = assertIs<DeviceUiItem.Serial>((viewModel.state.value.devices as LCEState.Content).content.single())
        viewModel.onDeviceSelected(item, isSplit = false)
        advanceUntilIdle()

        assertEquals(listOf<ScanDeviceEffect>(ScanDeviceEffect.SessionCreated(ConnectionTransport.SERIAL)), effects)
        assertEquals(1, connection.serialConnectCount)
        assertEquals(0, connection.bleConnectCount)
        assertEquals(ConnectionTransport.SERIAL, lastSession?.transport?.value)
        assertEquals(false, lastSession?.peripheral?.value)
    }

    @Test
    fun `scanning shows found devices as content`() = runTest(testDispatcher) {
        // На jvm deviceAccessRequirements() пуст → начальный шаг сразу Scanning,
        // реактивный скан стартует при первой подписке на state (без start-интента).
        val bleDevice = ScannedDevice.Ble(
            id = "AA:BB",
            name = "Pandora",
            kind = DeviceKind.ALARM,
            mode = ScannedDeviceMode.BASE,
            rssi = -50,
            hasDeviceBond = false,
            hasPhoneBond = false,
        )
        val viewModel = viewModel(scan = FakeDeviceScanRepository(ble = listOf(bleDevice)))
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        assertEquals(ScanStep.Scanning, viewModel.state.value.step)
        val devices = viewModel.state.value.devices
        assertTrue(devices is LCEState.Content)
        assertEquals(1, devices.content.size)
    }

    @Test
    fun `list keeps first seen order when the scan reorders devices`() = runTest(testDispatcher) {
        fun ble(id: String, rssi: Int, mode: ScannedDeviceMode = ScannedDeviceMode.BASE) =
            ScannedDevice.Ble(id, id, DeviceKind.ALARM, mode, rssi, hasDeviceBond = false, hasPhoneBond = false)
        val emits = MutableSharedFlow<Response<List<ScannedDevice.Ble>>>(replay = 1)
        val viewModel = viewModel(scan = FakeDeviceScanRepository(bleEmits = emits))
        backgroundScope.launch { viewModel.state.collect {} }
        fun ids() = (viewModel.state.value.devices as LCEState.Content).content.map { it.id }

        emits.emit(Response.Success(listOf(ble("A", -70), ble("B", -60))))
        advanceUntilIdle()
        assertEquals(listOf("A", "B"), ids())

        emits.emit(Response.Success(listOf(ble("C", -40), ble("B", -50, ScannedDeviceMode.PAIRING), ble("A", -90))))
        advanceUntilIdle()
        assertEquals(listOf("A", "B", "C"), ids())
        val groups = viewModel.state.value.deviceGroups()
        assertEquals(listOf("B"), groups.pairing.map { it.id })
        assertEquals(listOf("A", "C"), groups.others.map { it.id })
    }

    @Test
    fun `picking for fast mount restricts everything but alarms and microbots`() = runTest(testDispatcher) {
        val kinds = listOf(DeviceKind.ALARM, DeviceKind.MICROBOT, DeviceKind.TAG, DeviceKind.OTHER)
        val found = kinds.mapIndexed { index, kind ->
            ScannedDevice.Ble(
                id = "AA:0$index",
                name = kind.name,
                kind = kind,
                mode = ScannedDeviceMode.BASE,
                rssi = -50,
                hasDeviceBond = false,
                hasPhoneBond = false,
            )
        }
        val viewModel = viewModel(scan = FakeDeviceScanRepository(ble = found), alarmsOnly = true)
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        val items = (viewModel.state.value.devices as LCEState.Content).content.filterIsInstance<DeviceUiItem.Ble>()
        assertEquals(
            mapOf(
                DeviceKind.ALARM to false,
                DeviceKind.MICROBOT to false,
                DeviceKind.TAG to true,
                DeviceKind.OTHER to true,
            ),
            items.associate { it.kind to it.restricted },
        )
    }

    @Test
    fun `connecting to ble device emits SessionCreated`() = runTest(testDispatcher) {
        val effects = mutableListOf<ScanDeviceEffect>()
        val viewModel = viewModel()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()

        viewModel.onConnect(
            DeviceUiItem.Ble(
                id = "AA:BB",
                name = "Pandora",
                address = "AC:BB:CC:DD:EE:FF",
                mode = ScannedDeviceMode.BASE,
                kind = DeviceKind.ALARM,
                rssi = -50,
                hasDeviceBond = false,
                hasPhoneBond = false,
            ),
        )
        advanceUntilIdle()

        assertEquals(listOf<ScanDeviceEffect>(ScanDeviceEffect.SessionCreated(ConnectionTransport.BLE)), effects)
        assertEquals(ConnectionTransport.BLE, lastSession?.transport?.value)
        assertEquals(false, lastSession?.peripheral?.value)
    }

    @Test
    fun `ble device that is not an alarm attaches the session as a peripheral`() = runTest(testDispatcher) {
        listOf(DeviceKind.TAG, DeviceKind.OTHER, DeviceKind.MICROBOT).forEach { kind ->
            val viewModel = viewModel()
            advanceUntilIdle()

            viewModel.onConnect(bleItem().copy(mode = ScannedDeviceMode.BOOT, kind = kind))
            advanceUntilIdle()

            assertEquals(ConnectionTransport.BLE, lastSession?.transport?.value)
            assertEquals(true, lastSession?.peripheral?.value, "kind=$kind")
        }
    }

    @Test
    fun `stale phone bond is left to the SDK`() = runTest(testDispatcher) {
        // Телефон сопряжён, контекста у блока нет: SDK сам снимет старое сопряжение и сопряжётся заново.
        val effects = mutableListOf<ScanDeviceEffect>()
        val connection = FakeDeviceConnectionRepository()
        val viewModel = viewModel(connection = connection)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()

        viewModel.onConnect(bleItem(hasDeviceBond = false, hasPhoneBond = true))
        advanceUntilIdle()

        assertEquals(1, connection.bleConnectCount)
        assertTrue(effects.any { it is ScanDeviceEffect.SessionCreated })
    }

    @Test
    fun `unit bound to another phone blocks connection`() = runTest(testDispatcher) {
        val effects = mutableListOf<ScanDeviceEffect>()
        val connection = FakeDeviceConnectionRepository()
        val viewModel = viewModel(connection = connection)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()

        viewModel.onConnect(bleItem(hasDeviceBond = true, hasPhoneBond = false))
        advanceUntilIdle()

        assertEquals(0, connection.bleConnectCount)
        assertTrue(effects.contains(ScanDeviceEffect.BoundToAnotherPhone))
        assertTrue(effects.none { it is ScanDeviceEffect.SessionCreated })
    }

    @Test
    fun `pairing required in normal mode asks to enable pairing`() = runTest(testDispatcher) {
        val effects = mutableListOf<ScanDeviceEffect>()
        val connection = FakeDeviceConnectionRepository(
            states = listOf(Response.Success(DeviceConnectionState.PAIRING_REQUIRED)),
        )
        val viewModel = viewModel(connection = connection)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()

        viewModel.onConnect(bleItem(hasDeviceBond = false, hasPhoneBond = true))
        advanceUntilIdle()

        assertEquals(1, connection.bleConnectCount)
        assertTrue(effects.contains(ScanDeviceEffect.PairingRequired))
        assertTrue(effects.none { it is ScanDeviceEffect.SessionCreated })
    }

    @Test
    fun `pairing required in pairing mode is retried once`() = runTest(testDispatcher) {
        val effects = mutableListOf<ScanDeviceEffect>()
        val pairingDevice = ScannedDevice.Ble(
            id = "AA:BB",
            name = "Pandora",
            kind = DeviceKind.ALARM,
            mode = ScannedDeviceMode.PAIRING,
            rssi = -50,
            hasDeviceBond = false,
            hasPhoneBond = true,
        )
        val connection = FakeDeviceConnectionRepository(
            bleAttempts = listOf(
                listOf(Response.Success(DeviceConnectionState.PAIRING_REQUIRED)),
                listOf(Response.Success(DeviceConnectionState.CONNECTED)),
            ),
        )
        val viewModel = viewModel(scan = FakeDeviceScanRepository(ble = listOf(pairingDevice)), connection = connection)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()

        viewModel.onConnect(pairingDevice.toUiItem())
        advanceUntilIdle()

        assertEquals(2, connection.bleConnectCount)
        assertTrue(effects.any { it is ScanDeviceEffect.SessionCreated })
        assertTrue(effects.none { it is ScanDeviceEffect.PairingRequired })
    }

    @Test
    fun `stale phone bond asks to forget the device without retry`() = runTest(testDispatcher) {
        val effects = mutableListOf<ScanDeviceEffect>()
        val pairingDevice = ScannedDevice.Ble(
            id = "AA:BB",
            name = "Pandora",
            kind = DeviceKind.ALARM,
            mode = ScannedDeviceMode.PAIRING,
            rssi = -50,
            hasDeviceBond = false,
            hasPhoneBond = true,
        )
        val connection = FakeDeviceConnectionRepository(
            bleAttempts = listOf(
                listOf(Response.Success(DeviceConnectionState.PHONE_BOND_REMOVAL_REQUIRED)),
                listOf(Response.Success(DeviceConnectionState.CONNECTED)),
            ),
        )
        val viewModel = viewModel(scan = FakeDeviceScanRepository(ble = listOf(pairingDevice)), connection = connection)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()

        viewModel.onConnect(pairingDevice.toUiItem())
        advanceUntilIdle()

        assertEquals(1, connection.bleConnectCount)
        assertEquals(ScanDeviceDialog.PhoneBondRemovalRequired, viewModel.state.value.dialog)
        assertTrue(effects.none { it is ScanDeviceEffect.SessionCreated })
        assertTrue(effects.none { it is ScanDeviceEffect.ConnectionFailed })

        viewModel.onDialogDismiss()
        advanceUntilIdle()

        assertNull(viewModel.state.value.dialog)
    }

    @Test
    fun `failed ble connection emits ConnectionFailed`() = runTest(testDispatcher) {
        val effects = mutableListOf<ScanDeviceEffect>()
        val connection = FakeDeviceConnectionRepository(
            states = listOf(Response.Success(DeviceConnectionState.FAILED)),
        )
        val viewModel = viewModel(connection = connection)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()

        viewModel.onConnect(
            DeviceUiItem.Ble(
                id = "AA:BB",
                name = "Pandora",
                address = "AC:BB:CC:DD:EE:FF",
                mode = ScannedDeviceMode.BASE,
                kind = DeviceKind.ALARM,
                rssi = -50,
                hasDeviceBond = false,
                hasPhoneBond = false,
            ),
        )
        advanceUntilIdle()

        assertTrue(effects.any { it is ScanDeviceEffect.ConnectionFailed })
        assertTrue(connection.closed)
    }

    @Test
    fun `stale session is closed before the first scan`() = runTest(testDispatcher) {
        val connection = FakeDeviceConnectionRepository()
        val viewModel = viewModel(connection = connection)
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        assertEquals(1, connection.closeCount)
        assertEquals(ScanStep.Scanning, viewModel.state.value.step)
    }

    @Test
    fun `failed connection closes session and restarts scan`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository()
        val connection = FakeDeviceConnectionRepository(
            states = listOf(Response.Success(DeviceConnectionState.FAILED)),
            connectDelayMillis = 1_000,
        )
        val viewModel = viewModel(scan = scan, connection = connection)
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
        val scansBefore = scan.bleScanStarts
        val closesBefore = connection.closeCount

        viewModel.onConnect(bleItem())
        advanceUntilIdle()

        assertEquals(ScanStep.Scanning, viewModel.state.value.step)
        assertEquals(closesBefore + 1, connection.closeCount)
        assertEquals(scansBefore + 1, scan.bleScanStarts)
    }

    @Test
    fun `cancel connecting closes session and restarts scan`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository()
        val connection = FakeDeviceConnectionRepository(
            states = listOf(Response.Success(DeviceConnectionState.CONNECTING)),
            hangAfterStates = true,
        )
        val viewModel = viewModel(scan = scan, connection = connection)
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
        val scansBefore = scan.bleScanStarts
        val closesBefore = connection.closeCount

        viewModel.onConnect(bleItem())
        assertTrue(viewModel.state.value.step is ScanStep.Connecting)

        viewModel.onCancelConnecting()
        advanceUntilIdle()

        assertEquals(ScanStep.Scanning, viewModel.state.value.step)
        assertEquals(closesBefore + 1, connection.closeCount)
        assertEquals(scansBefore + 1, scan.bleScanStarts)
    }

    @Test
    fun `second connect tap does not interrupt the running attempt`() = runTest(testDispatcher) {
        val connection = FakeDeviceConnectionRepository(
            states = listOf(Response.Success(DeviceConnectionState.CONNECTING)),
            hangAfterStates = true,
        )
        val viewModel = viewModel(connection = connection)
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        viewModel.onConnect(bleItem())
        viewModel.onConnect(bleItem())
        runCurrent()

        assertEquals(1, connection.bleConnectCount)
        assertTrue(viewModel.state.value.step is ScanStep.Connecting)

        viewModel.onCancelConnecting()
        advanceUntilIdle()
        assertEquals(ScanStep.Scanning, viewModel.state.value.step)
    }

    @Test
    fun `back while connecting cancels and stays on screen`() = runTest(testDispatcher) {
        val effects = mutableListOf<ScanDeviceEffect>()
        val connection = FakeDeviceConnectionRepository(
            states = listOf(Response.Success(DeviceConnectionState.CONNECTING)),
            hangAfterStates = true,
        )
        val viewModel = viewModel(connection = connection)
        backgroundScope.launch { viewModel.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()
        val closesBefore = connection.closeCount

        viewModel.onConnect(bleItem())
        viewModel.onBack()
        advanceUntilIdle()

        assertTrue(effects.none { it is ScanDeviceEffect.Close })
        assertEquals(ScanStep.Scanning, viewModel.state.value.step)
        assertEquals(closesBefore + 1, connection.closeCount)
    }

    @Test
    fun `back while scanning emits Close`() = runTest(testDispatcher) {
        val effects = mutableListOf<ScanDeviceEffect>()
        val viewModel = viewModel()
        backgroundScope.launch { viewModel.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()

        viewModel.onBack()

        assertEquals(listOf<ScanDeviceEffect>(ScanDeviceEffect.Close), effects)
    }

    @Test
    fun `connection without terminal status fails by timeout and returns to scan`() = runTest(testDispatcher) {
        val effects = mutableListOf<ScanDeviceEffect>()
        val connection = FakeDeviceConnectionRepository(
            states = listOf(Response.Success(DeviceConnectionState.CONNECTING)),
            hangAfterStates = true,
        )
        val viewModel = viewModel(connection = connection)
        backgroundScope.launch { viewModel.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()

        viewModel.onConnect(bleItem())
        advanceTimeBy(59_000)
        assertTrue(viewModel.state.value.step is ScanStep.Connecting)

        advanceUntilIdle()

        assertTrue(effects.any { it is ScanDeviceEffect.ConnectionFailed })
        assertEquals(ScanStep.Scanning, viewModel.state.value.step)
    }

    @Test
    fun `usb failed status emits ConnectionFailed`() = runTest(testDispatcher) {
        val effects = mutableListOf<ScanDeviceEffect>()
        val connection = FakeDeviceConnectionRepository(
            states = listOf(
                Response.Success(DeviceConnectionState.CONNECTING),
                Response.Success(DeviceConnectionState.FAILED),
            ),
        )
        val viewModel = viewModel(connection = connection)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()

        viewModel.onConnect(
            DeviceUiItem.Usb(
                id = "usb-1",
                name = "Pandora USB",
                address = "Pandora · 0483:5710",
                manufacturerName = "Pandora",
                vidPid = "0483:5710",
                systemId = null,
                firmwareVersion = null,
                isBootMode = null,
            ),
        )
        advanceUntilIdle()

        assertTrue(effects.any { it is ScanDeviceEffect.ConnectionFailed })
        assertTrue(effects.none { it is ScanDeviceEffect.SessionCreated })
    }

    @Test
    fun `error of one transport keeps devices found by another`() = runTest(testDispatcher) {
        val usbDevice = ScannedDevice.Usb(
            id = "usb-1",
            name = "Pandora USB",
            manufacturerName = "Pandora",
            vendorId = 0x0483,
            productId = 0x5710,
            systemId = null,
            firmwareVersion = null,
            isBootMode = null,
        )
        val viewModel = viewModel(
            scan = FakeDeviceScanRepository(
                bleResponse = Response.Error(IllegalStateException("BLE scan failed")),
                usb = listOf(usbDevice),
            ),
        )
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        val devices = viewModel.state.value.devices
        assertTrue(devices is LCEState.Content)
        assertEquals(listOf("usb-1"), devices.content.map { it.id })
    }

    @Test
    fun `unknown phone bond does not block connection`() = runTest(testDispatcher) {
        val effects = mutableListOf<ScanDeviceEffect>()
        val viewModel = viewModel()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()

        // iOS: устройство помнит телефон (hasContext), а о сопряжении на телефоне платформа не сообщает.
        viewModel.onConnect(bleItem(hasDeviceBond = true, hasPhoneBond = null))
        advanceUntilIdle()

        assertTrue(effects.none { it is ScanDeviceEffect.BoundToAnotherPhone })
        assertTrue(effects.any { it is ScanDeviceEffect.SessionCreated })
    }

    private val usbUnit = ScannedDevice.Usb(
        id = "usb-1",
        name = "DX4G",
        manufacturerName = "NPO Telemetry",
        vendorId = 0x0483,
        productId = 0x5710,
        systemId = null,
        firmwareVersion = null,
        isBootMode = false,
    )

    private fun bleItem(hasDeviceBond: Boolean = false, hasPhoneBond: Boolean? = false) = DeviceUiItem.Ble(
        id = "AA:BB",
        name = "Pandora",
        address = "AC:BB:CC:DD:EE:FF",
        mode = ScannedDeviceMode.BASE,
        kind = DeviceKind.ALARM,
        rssi = -50,
        hasDeviceBond = hasDeviceBond,
        hasPhoneBond = hasPhoneBond,
    )

    @Test
    fun `removing phone bond reports success and restarts the scan`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository()
        val effects = mutableListOf<ScanDeviceEffect>()
        val viewModel = viewModel(scan = scan)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.state.collect {} }
        advanceUntilIdle()
        val scansBefore = scan.bleScanStarts

        viewModel.onRemovePhoneBond(bleItem(hasPhoneBond = true))
        advanceUntilIdle()
        viewModel.onRemovePhoneBondConfirmed()
        advanceUntilIdle()

        assertEquals(listOf("AA:BB"), scan.removedBonds)
        assertEquals(listOf<ScanDeviceEffect>(ScanDeviceEffect.PhoneBondRemoved), effects)
        assertNull(viewModel.state.value.dialog)
        assertEquals(scansBefore + 1, scan.bleScanStarts)
    }

    @Test
    fun `failed phone bond removal reports error and keeps the scan`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository(removeBondResponse = Response.Error(IllegalStateException("bond")))
        val effects = mutableListOf<ScanDeviceEffect>()
        val viewModel = viewModel(scan = scan)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.state.collect {} }
        advanceUntilIdle()
        val scansBefore = scan.bleScanStarts

        viewModel.onRemovePhoneBond(bleItem(hasPhoneBond = true))
        advanceUntilIdle()
        viewModel.onRemovePhoneBondConfirmed()
        advanceUntilIdle()

        assertEquals(listOf("AA:BB"), scan.removedBonds)
        assertEquals(listOf<ScanDeviceEffect>(ScanDeviceEffect.PhoneBondRemovalFailed), effects)
        assertEquals(scansBefore, scan.bleScanStarts)
    }

    @Test
    fun `phone bond removal is ignored for devices without known phone bond`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository()
        val effects = mutableListOf<ScanDeviceEffect>()
        val viewModel = viewModel(scan = scan)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        advanceUntilIdle()

        viewModel.onRemovePhoneBond(bleItem(hasPhoneBond = false))
        viewModel.onRemovePhoneBond(bleItem(hasPhoneBond = null))
        viewModel.onRemovePhoneBond(bleItem(hasPhoneBond = false).copy(restricted = true))
        viewModel.onRemovePhoneBond(usbUnit.toUiItem())
        advanceUntilIdle()

        assertTrue(scan.removedBonds.isEmpty())
        assertTrue(effects.isEmpty())
        assertNull(viewModel.state.value.dialog)
    }

    @Test
    fun `remove bond asks for confirmation first`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository()
        val viewModel = viewModel(scan = scan)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.state.collect {} }
        advanceUntilIdle()
        val item = bleItem(hasPhoneBond = true)

        viewModel.onRemovePhoneBond(item)
        advanceUntilIdle()

        assertEquals(ScanDeviceDialog.RemovePhoneBondConfirm(item), viewModel.state.value.dialog)
        assertTrue(scan.removedBonds.isEmpty())
    }

    @Test
    fun `cancelled confirmation does not remove the bond`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository()
        val effects = mutableListOf<ScanDeviceEffect>()
        val viewModel = viewModel(scan = scan)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.sideEffect.collect { effects += it } }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.state.collect {} }
        advanceUntilIdle()

        viewModel.onRemovePhoneBond(bleItem(hasPhoneBond = true))
        viewModel.onDialogDismiss()
        advanceUntilIdle()
        viewModel.onRemovePhoneBondConfirmed()
        advanceUntilIdle()

        assertNull(viewModel.state.value.dialog)
        assertTrue(scan.removedBonds.isEmpty())
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `remove bond item is offered only for bonded ble devices from the scan`() = runTest(testDispatcher) {
        val bonded = ScannedDevice.Ble("AA:01", "Bonded", DeviceKind.ALARM, ScannedDeviceMode.BASE, -50, false, true)
        val notBonded = bonded.copy(id = "AA:02", hasPhoneBond = false)
        val unknown = bonded.copy(id = "AA:03", hasPhoneBond = null)
        val tag = bonded.copy(id = "AA:04", kind = DeviceKind.TAG)
        val tagNotBonded = tag.copy(id = "AA:05", hasPhoneBond = false)
        val viewModel = viewModel(
            scan = FakeDeviceScanRepository(
                ble = listOf(bonded, notBonded, unknown, tag, tagNotBonded),
                usb = listOf(usbUnit),
            ),
            alarmsOnly = true,
        )
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.state.collect {} }
        advanceUntilIdle()

        val offered = (viewModel.state.value.devices as LCEState.Content).content
            .filter { it.canRemovePhoneBond }
            .map { it.id }
        assertEquals(listOf("AA:01", "AA:04"), offered)
    }

    @Test
    fun `restricted device bonded with the phone can remove its bond`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository()
        val viewModel = viewModel(scan = scan)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.state.collect {} }
        advanceUntilIdle()
        val item = bleItem(hasPhoneBond = true).copy(restricted = true)

        viewModel.onRemovePhoneBond(item)
        advanceUntilIdle()
        assertEquals(ScanDeviceDialog.RemovePhoneBondConfirm(item), viewModel.state.value.dialog)

        viewModel.onRemovePhoneBondConfirmed()
        advanceUntilIdle()
        assertEquals(listOf(item.id), scan.removedBonds)
    }

    @Test
    fun `returning to the app restarts the scan flow`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository()
        val viewModel = viewModel(scan = scan)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.state.collect {} }
        advanceUntilIdle()
        assertEquals(1, scan.bleScanStarts)

        foregroundProvider.foregroundReturns.emit(Unit)
        advanceUntilIdle()

        assertEquals(ScanStep.Scanning, viewModel.state.value.step)
        assertEquals(2, scan.bleScanStarts)
    }

    @Test
    fun `returning to the app does not interrupt connecting`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository()
        val connection = FakeDeviceConnectionRepository(states = emptyList(), hangAfterStates = true)
        val viewModel = viewModel(scan = scan, connection = connection)
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { viewModel.state.collect {} }
        advanceUntilIdle()
        viewModel.onConnect(bleItem())
        runCurrent() // не advanceUntilIdle: он промотает таймаут подключения
        val scansBefore = scan.bleScanStarts

        foregroundProvider.foregroundReturns.emit(Unit)
        runCurrent()

        assertTrue(viewModel.state.value.step is ScanStep.Connecting)
        assertEquals(scansBefore, scan.bleScanStarts)
    }

    private val cableUnit = ScannedDevice.Usb(
        id = "usb-1",
        name = "Pandora USB",
        manufacturerName = "Pandora",
        vendorId = 0x0483,
        productId = 0x5710,
        systemId = null,
        firmwareVersion = null,
        isBootMode = null,
    )

    private val androidRequirements = listOf(DeviceAccessRequirement.BLUETOOTH, DeviceAccessRequirement.USB)

    @Test
    fun `bluetooth off with usb keeps usb search and shows banner`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository(usb = listOf(cableUnit))
        val viewModel = viewModel(
            scan = scan,
            permissions = FakePermissionsProvider(requirements = androidRequirements, bluetoothEnabled = false),
        )
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(ScanStep.Scanning, state.step)
        assertEquals(BluetoothIssue.AdapterOff, state.bluetoothIssue)
        assertEquals(listOf("usb-1"), (state.devices as LCEState.Content).content.map { it.id })
        assertEquals(0, scan.bleScanStarts)
    }

    @Test
    fun `bluetooth off without usb blocks the whole screen`() = runTest(testDispatcher) {
        val viewModel = viewModel(
            scan = FakeDeviceScanRepository(transports = setOf(DeviceTransport.BLE)),
            permissions = FakePermissionsProvider(
                requirements = listOf(DeviceAccessRequirement.BLUETOOTH),
                bluetoothEnabled = false,
            ),
        )
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        assertEquals(ScanStep.AdapterOff, viewModel.state.value.step)
        assertEquals(null, viewModel.state.value.bluetoothIssue)
    }

    @Test
    fun `denied bluetooth permission with usb keeps usb search`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository(usb = listOf(cableUnit))
        val viewModel = viewModel(
            scan = scan,
            permissions = FakePermissionsProvider(
                controller = FakePermissionsController(
                    state = PermissionState.Denied,
                    denial = DeniedAlwaysException(Permission.BLUETOOTH_SCAN),
                ),
                blePermissions = listOf(Permission.BLUETOOTH_SCAN),
                requirements = androidRequirements,
            ),
        )
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(ScanStep.Scanning, state.step)
        assertEquals(BluetoothIssue.Denied(canOpenSettings = true), state.bluetoothIssue)
        assertEquals(listOf("usb-1"), (state.devices as LCEState.Content).content.map { it.id })
        assertEquals(0, scan.bleScanStarts)
    }

    @Test
    fun `location off with usb keeps usb search`() = runTest(testDispatcher) {
        val viewModel = viewModel(
            scan = FakeDeviceScanRepository(usb = listOf(cableUnit)),
            permissions = FakePermissionsProvider(requirements = androidRequirements, locationEnabled = false),
        )
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        assertEquals(ScanStep.Scanning, viewModel.state.value.step)
        assertEquals(BluetoothIssue.LocationOff, viewModel.state.value.bluetoothIssue)
    }

    @Test
    fun `turning bluetooth on in place removes banner and starts ble search`() = runTest(testDispatcher) {
        val scan = FakeDeviceScanRepository(usb = listOf(cableUnit))
        val permissions = FakePermissionsProvider(requirements = androidRequirements, bluetoothEnabled = false)
        val viewModel = viewModel(scan = scan, permissions = permissions)
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
        assertEquals(0, scan.bleScanStarts)

        permissions.bluetoothEnabled = true
        permissions.adapterEvents.emit(Unit)
        advanceUntilIdle()

        assertEquals(ScanStep.Scanning, viewModel.state.value.step)
        assertEquals(null, viewModel.state.value.bluetoothIssue)
        assertTrue(scan.bleScanStarts > 0)
    }

    @Test
    fun `turning bluetooth off in place shows banner and keeps usb`() = runTest(testDispatcher) {
        val permissions = FakePermissionsProvider(requirements = androidRequirements)
        val viewModel = viewModel(scan = FakeDeviceScanRepository(usb = listOf(cableUnit)), permissions = permissions)
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()

        permissions.bluetoothEnabled = false
        permissions.adapterEvents.emit(Unit)
        advanceUntilIdle()

        assertEquals(BluetoothIssue.AdapterOff, viewModel.state.value.bluetoothIssue)
        assertEquals(listOf("usb-1"), (viewModel.state.value.devices as LCEState.Content).content.map { it.id })
    }

    @Test
    fun `turning bluetooth on in place leaves full screen stub without usb`() = runTest(testDispatcher) {
        val permissions = FakePermissionsProvider(
            requirements = listOf(DeviceAccessRequirement.BLUETOOTH),
            bluetoothEnabled = false,
        )
        val viewModel = viewModel(
            scan = FakeDeviceScanRepository(transports = setOf(DeviceTransport.BLE)),
            permissions = permissions,
        )
        backgroundScope.launch { viewModel.state.collect {} }
        advanceUntilIdle()
        assertEquals(ScanStep.AdapterOff, viewModel.state.value.step)

        permissions.bluetoothEnabled = true
        permissions.adapterEvents.emit(Unit)
        advanceUntilIdle()

        assertEquals(ScanStep.Scanning, viewModel.state.value.step)
    }
}
