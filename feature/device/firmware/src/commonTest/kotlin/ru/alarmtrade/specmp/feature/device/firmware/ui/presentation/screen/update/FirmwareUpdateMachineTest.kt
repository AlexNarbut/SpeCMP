package ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.screen.update

import kotlin.test.Test
import kotlin.test.assertEquals
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareModule
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareModuleKind
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BluetoothManufacturer
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BootModeTarget
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceOperationMode
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceReboot
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceSessionState

class FirmwareUpdateMachineTest {

    private val device = AlarmDevice(1, "DX-9X", "VER3.57", DeviceOperationMode.MAIN, emptySet(), can = null)
    private val boot = DeviceSessionState.FirmwareBoot(device.copy(mode = DeviceOperationMode.BOOT))

    private fun profile(overBle: Boolean) = BootBlock(
        kind = UpdateProfile.Main,
        target = BootModeTarget.MainProgram,
        deviceName = "DX-9X",
        deviceTitle = "DX-9X  1",
        currentVersion = "3.57",
        modules = emptyList(),
        canExit = overBle,
        overBle = overBle,
    )

    private fun phaseOf(core: UpdateCore, session: DeviceSessionState, reboot: DeviceReboot?) =
        phaseOf(core.copy(session = session, reboot = reboot))

    @Test
    fun `reboot into the loader shows entering until the unit is in boot`() {
        assertEquals(UpdatePhase.Entering, phaseOf(UpdateCore(), DeviceSessionState.Ready(device), DeviceReboot.ToBoot))
        assertEquals(UpdatePhase.Loading, phaseOf(UpdateCore(), boot, DeviceReboot.ToBoot))
    }

    @Test
    fun `unit back in main mode after apply means success`() {
        assertEquals(
            UpdatePhase.Success,
            phaseOf(UpdateCore(stage = UpdatePhase.Apply), DeviceSessionState.Ready(device), null),
        )
    }

    @Test
    fun `finished peripheral stays done whatever happens to the link`() {
        val done = UpdateCore(stage = UpdatePhase.Done, profile = profile(overBle = true), peripheral = true)

        assertEquals(UpdatePhase.Done, phaseOf(done, DeviceSessionState.Disconnected, null))
        assertEquals(UpdatePhase.Done, phaseOf(done, DeviceSessionState.Connecting, DeviceReboot.ToMain))
        assertEquals(UpdatePhase.Done, phaseOf(done, boot, null))
        assertEquals(UpdatePhase.Done, phaseOf(done, DeviceSessionState.Ready(device), null))
        assertEquals(true, done.toState().locked)
    }

    @Test
    fun `bluetooth loader without modules in the base offers the file only`() {
        val source = requireNotNull(
            DeviceSessionState.BluetoothBoot(BluetoothManufacturer("1", "BTM790", "BTM-790 boot", "1.0", "1.14"))
                .bootSource(),
        )

        val unknown = UpdateCore().withBlock(source, emptyList(), ConnectionTransport.BLE)
        assertEquals(UpdatePhase.Source, unknown.stage)
        assertEquals(true, unknown.toState().fileOnly)
        assertEquals(BootModeTarget.BluetoothModule, unknown.profile?.target)

        val failed = UpdateCore().withBlock(source, null, ConnectionTransport.BLE)
        assertEquals(UpdatePhase.DataError, failed.stage)
        assertEquals(false, failed.toState().fileOnly)
    }

    @Test
    fun `microbot module in the main program loader opens the source step`() {
        val source = requireNotNull(boot.bootSource())
        val microbot = FirmwareModule(5, FirmwareModuleKind.Microbot, "MB2", "MicroBot 2", BootModeTarget.MainProgram)

        val core = UpdateCore().withBlock(source, listOf(microbot), ConnectionTransport.USB)

        assertEquals(UpdatePhase.Source, core.stage)
        assertEquals(5L, core.selectedModuleId)
        assertEquals(true, core.selectedCanFiltered)
    }

    @Test
    fun `microbot over usb can exit the loader by command, other blocks over usb cannot`() {
        val source = requireNotNull(boot.bootSource())
        val microbot = FirmwareModule(5, FirmwareModuleKind.Microbot, "MB2", "MicroBot 2", BootModeTarget.MainProgram)
        val alarm = FirmwareModule(1, FirmwareModuleKind.AlarmMain, "DX-9X", "DX-9X", BootModeTarget.MainProgram)

        fun canExit(modules: List<FirmwareModule>?, transport: ConnectionTransport) =
            UpdateCore().withBlock(source, modules, transport).toState().canExitBoot

        assertEquals(true, canExit(listOf(microbot), ConnectionTransport.USB))
        assertEquals(false, canExit(listOf(alarm), ConnectionTransport.USB))
        assertEquals(false, canExit(null, ConnectionTransport.USB))
        assertEquals(true, canExit(listOf(alarm), ConnectionTransport.BLE))
    }

    @Test
    fun `main program loader without modules is still a data error`() {
        val source = requireNotNull(boot.bootSource())

        val core = UpdateCore().withBlock(source, emptyList(), ConnectionTransport.BLE)

        assertEquals(UpdatePhase.DataError, core.stage)
        assertEquals(false, core.toState().fileOnly)
    }

    @Test
    fun `lost link during a running BLE transfer is a reconnect, not a loss`() {
        val transfer =
            UpdateCore(stage = UpdatePhase.Transfer(percent = 40), profile = profile(overBle = true), running = true)

        assertEquals(
            UpdatePhase.Transfer(percent = 40, reconnecting = true),
            phaseOf(transfer, DeviceSessionState.Disconnected, null),
        )
    }

    @Test
    fun `lost link while preparing over USB is a loss during the update`() {
        val prepare = UpdateCore(stage = UpdatePhase.Prepare, profile = profile(overBle = false), running = true)

        assertEquals(UpdatePhase.Lost(updating = true), phaseOf(prepare, DeviceSessionState.Connecting, null))
        assertEquals(
            UpdatePhase.Lost(updating = false),
            phaseOf(UpdateCore(stage = UpdatePhase.Source), DeviceSessionState.Disconnected, null),
        )
    }
}
