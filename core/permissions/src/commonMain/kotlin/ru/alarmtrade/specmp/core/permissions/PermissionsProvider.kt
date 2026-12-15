package ru.alarmtrade.specmp.core.permissions

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.koin.core.module.Module
import ru.alarmtrade.permissions.common.DeniedAlwaysException
import ru.alarmtrade.permissions.common.DeniedException
import ru.alarmtrade.permissions.common.Permission
import ru.alarmtrade.permissions.common.PermissionState
import ru.alarmtrade.permissions.common.PermissionsController
import ru.alarmtrade.permissions.common.RequestCanceledException

/** Контроллер биндится один раз в корне приложения (`BindEffect`), фичам инжектится напрямую. */
interface PermissionsProvider {
    fun getController(): PermissionsController
    fun getBlePermission(): List<Permission>

    /** Android < 12: BLE-скан работает только с включённой геолокацией; на остальных платформах — всегда `true`. */
    fun isLocationEnabled(): Boolean

    fun openLocationSettings()

    /** Открыть системные настройки Bluetooth, если платформа это позволяет (иначе no-op). */
    fun openBluetoothSettings()

    /** Требования доступа для поиска устройств на платформе (пусто — desktop: сразу скан). */
    fun deviceAccessRequirements(): List<DeviceAccessRequirement> = platformDeviceAccessRequirements()

    /** Включён ли Bluetooth-адаптер (без BLE / со своим системным UI — всегда true). */
    fun isBluetoothEnabled(): Boolean = platformBluetoothEnabled()

    /** Сигнал о смене состояния Bluetooth-адаптера или службы геолокации (Android); на остальных платформах — пусто. */
    fun adapterChanges(): Flow<Unit> = emptyFlow()

    fun openAppSettings() = getController().openAppSettings()

    suspend fun requestBlePermissions(): PermissionResult {
        val controller = getController()
        getBlePermission().forEach { permission ->
            try {
                if (controller.getPermissionState(permission) != PermissionState.Granted) {
                    controller.providePermission(permission)
                }
            } catch (ignored: DeniedAlwaysException) {
                return PermissionResult.Denied(canOpenSettings = true)
            } catch (ignored: DeniedException) {
                return PermissionResult.Denied(canOpenSettings = false)
            } catch (ignored: RequestCanceledException) {
                return PermissionResult.Denied(canOpenSettings = false)
            }
        }
        return PermissionResult.Granted
    }

    /** Камера для сканера штрих-кода; уже выдано — без системного диалога. */
    suspend fun requestCameraPermission(): PermissionResult = requestPermission(Permission.CAMERA)

    /** Микрофон для голосового ввода; уже выдано — без системного диалога. */
    suspend fun requestMicrophonePermission(): PermissionResult = requestPermission(Permission.RECORD_AUDIO)

    /** Выдан ли микрофон сейчас; системный диалог не показывает. */
    suspend fun isMicrophonePermissionGranted(): Boolean = getController().isPermissionGranted(Permission.RECORD_AUDIO)

    /** Показ уведомлений (Android 13+, iOS); где разрешения нет (desktop, старый Android) — сразу `Granted`. */
    suspend fun requestNotificationPermission(): PermissionResult = requestPermission(Permission.REMOTE_NOTIFICATION)

    private suspend fun requestPermission(permission: Permission): PermissionResult {
        val controller = getController()
        return try {
            if (controller.getPermissionState(permission) != PermissionState.Granted) {
                controller.providePermission(permission)
            }
            PermissionResult.Granted
        } catch (ignored: DeniedAlwaysException) {
            PermissionResult.Denied(canOpenSettings = true)
        } catch (ignored: DeniedException) {
            PermissionResult.Denied(canOpenSettings = false)
        } catch (ignored: RequestCanceledException) {
            PermissionResult.Denied(canOpenSettings = false)
        }
    }
}

/** Результат запроса разрешения (BLE, камера); [Denied.canOpenSettings] — отклонено навсегда: только в настройках. */
sealed interface PermissionResult {
    data object Granted : PermissionResult

    data class Denied(val canOpenSettings: Boolean) : PermissionResult
}

expect fun permissionsModule(): Module
