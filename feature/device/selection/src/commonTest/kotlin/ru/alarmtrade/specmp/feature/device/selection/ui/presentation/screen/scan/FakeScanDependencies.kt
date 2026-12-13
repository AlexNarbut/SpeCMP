package ru.alarmtrade.specmp.feature.device.selection.ui.presentation.screen.scan

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import ru.alarmtrade.permissions.common.Permission
import ru.alarmtrade.permissions.common.PermissionState
import ru.alarmtrade.permissions.common.PermissionsController
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.permissions.DeviceAccessRequirement
import ru.alarmtrade.specmp.core.permissions.PermissionsProvider
import ru.alarmtrade.specmp.feature.device.selection.domain.model.DeviceTransport
import ru.alarmtrade.specmp.feature.device.selection.domain.model.ScannedDevice
import ru.alarmtrade.specmp.feature.device.selection.domain.repository.DeviceScanRepository

class FakeDeviceScanRepository(
    ble: List<ScannedDevice.Ble> = emptyList(),
    usb: List<ScannedDevice.Usb> = emptyList(),
    private val serial: List<ScannedDevice.Serial> = emptyList(),
    val transports: Set<DeviceTransport> = setOf(DeviceTransport.BLE, DeviceTransport.USB),
    private val bleResponse: Response<List<ScannedDevice.Ble>> = Response.Success(ble),
    private val usbResponse: Response<List<ScannedDevice.Usb>> = Response.Success(usb),
    private val removeBondResponse: Response<Unit> = Response.Success(Unit),
    private val bleEmits: Flow<Response<List<ScannedDevice.Ble>>>? = null,
) : DeviceScanRepository {
    val removedBonds = mutableListOf<String>()

    // Число подписок на BLE-поиск (перезапуски поиска).
    var bleScanStarts: Int = 0
        private set

    override fun scanBluetooth(): Flow<Response<List<ScannedDevice.Ble>>> = flow {
        bleScanStarts++
        if (bleEmits != null) emitAll(bleEmits) else emit(bleResponse)
    }
    override fun scanUsb(): Flow<Response<List<ScannedDevice.Usb>>> = flowOf(usbResponse)
    override fun scanSerial(): Flow<Response<List<ScannedDevice.Serial>>> = flowOf(Response.Success(serial))
    override suspend fun removePhoneBond(id: String): Response<Unit> {
        removedBonds += id
        return removeBondResponse
    }
}

class FakePermissionsController(
    private val state: PermissionState = PermissionState.Granted,
    private val denial: Exception? = null,
) : PermissionsController {
    override suspend fun providePermission(permission: Permission) {
        denial?.let { throw it }
    }
    override suspend fun isPermissionGranted(permission: Permission): Boolean = state == PermissionState.Granted
    override suspend fun getPermissionState(permission: Permission): PermissionState = state
    override fun openAppSettings() = Unit
}

class FakePermissionsProvider(
    private val controller: PermissionsController = FakePermissionsController(),
    private val blePermissions: List<Permission> = emptyList(),
    private val locationEnabled: Boolean = true,
    private val requirements: List<DeviceAccessRequirement> = emptyList(),
    var bluetoothEnabled: Boolean = true,
) : PermissionsProvider {
    val adapterEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override fun adapterChanges(): Flow<Unit> = adapterEvents
    override fun getController(): PermissionsController = controller
    override fun deviceAccessRequirements(): List<DeviceAccessRequirement> = requirements
    override fun isBluetoothEnabled(): Boolean = bluetoothEnabled
    override fun getBlePermission(): List<Permission> = blePermissions
    override fun isLocationEnabled(): Boolean = locationEnabled
    override fun openLocationSettings() = Unit
    override fun openBluetoothSettings() = Unit
}
