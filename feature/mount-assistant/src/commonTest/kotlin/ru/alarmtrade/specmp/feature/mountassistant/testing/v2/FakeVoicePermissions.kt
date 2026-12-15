package ru.alarmtrade.specmp.feature.mountassistant.testing.v2

import ru.alarmtrade.permissions.common.Permission
import ru.alarmtrade.permissions.common.PermissionsController
import ru.alarmtrade.specmp.core.permissions.PermissionResult
import ru.alarmtrade.specmp.core.permissions.PermissionsProvider

internal class FakeVoicePermissions(var granted: Boolean = true) : PermissionsProvider {
    var requestResult: PermissionResult = PermissionResult.Granted
    var requests = 0
    var settingsOpened = 0

    override fun getController(): PermissionsController = error("not used")

    override fun getBlePermission(): List<Permission> = emptyList()

    override fun isLocationEnabled(): Boolean = true

    override fun openLocationSettings() = Unit

    override fun openBluetoothSettings() = Unit

    override fun openAppSettings() {
        settingsOpened++
    }

    override suspend fun isMicrophonePermissionGranted(): Boolean = granted

    override suspend fun requestMicrophonePermission(): PermissionResult {
        requests++
        if (requestResult == PermissionResult.Granted) granted = true
        return requestResult
    }
}
