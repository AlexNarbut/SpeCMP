package ru.alarmtrade.specmp.feature.account.ui

import ru.alarmtrade.permissions.common.Permission
import ru.alarmtrade.permissions.common.PermissionsController
import ru.alarmtrade.specmp.core.permissions.PermissionResult
import ru.alarmtrade.specmp.core.permissions.PermissionsProvider

internal class FakeCameraPermissions(var cameraResult: PermissionResult = PermissionResult.Granted) :
    PermissionsProvider {
    var cameraRequests = 0

    override suspend fun requestCameraPermission(): PermissionResult {
        cameraRequests++
        return cameraResult
    }

    override suspend fun requestNotificationPermission(): PermissionResult = error("not used")
    override fun getController(): PermissionsController = error("not used")
    override fun getBlePermission(): List<Permission> = error("not used")
    override fun isLocationEnabled(): Boolean = error("not used")
    override fun openLocationSettings() = error("not used")
    override fun openBluetoothSettings() = error("not used")
}
