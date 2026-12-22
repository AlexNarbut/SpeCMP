package ru.alarmtrade.specmp.feature.advancedmount.presentation.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceFeature

/**
 * [needsCan] — раздел недоступен, пока у блока заводские CAN-настройки (сначала CAN-прошивка); [firmwareDependent] —
 * на плитке оговорка «Работа зависит от версии прошивки блока».
 */
@Serializable
@SerialName("advanced-mount.MountSection")
enum class MountSection(val needsCan: Boolean = false, val firmwareDependent: Boolean = false) {
    /** Открывается при любом CAN: сам показывает, что закрыто заводским CAN. */
    ASSISTANT,
    FIRMWARE_UPDATE,

    /** Живое состояние блока и команды — только по Bluetooth (SDK не отдаёт телеметрию по USB). */
    CHECK_STATE,

    /** Журнал событий блока — только по Bluetooth (команды есть только в BLE-протоколе) и не у Микробота. */
    EVENT_HISTORY,
    SETTINGS(needsCan = true),
    CONFIGURATOR,
    BYPASS_LEARNING(needsCan = true),
    CLONE(needsCan = true),
    VEHICLES,

    /** Периферия по типам — только по Bluetooth (SDK читает её только по BLE). */
    SYSTEM_DEVICES,
    DYNAMIC_DEVICES(needsCan = true),

    /** Служебный лог блока — только по Bluetooth (блок шлёт его только по BLE). */
    SIGNAL_LOG,

    /** Диагностика: команды и телеметрия блока — только по Bluetooth и не у Микробота. */
    CLIMATE(needsCan = true, firmwareDependent = true),
    CAN_DIAGNOSTICS(needsCan = true, firmwareDependent = true),
    OUTPUTS_DIAGNOSTICS(needsCan = true, firmwareDependent = true),
    HEATER(needsCan = true, firmwareDependent = true),
    FUEL_CALIBRATION(needsCan = true, firmwareDependent = true),

    MOUNT_PASSPORT,
    VOICE_FIRMWARE,
    COMMUNITY_MAPS,
    TECH_REQUESTS,
    SUPPORT_CHAT,
}

internal val UnsupportedSections =
    listOf(MountSection.ASSISTANT, MountSection.FIRMWARE_UPDATE, MountSection.VEHICLES, MountSection.SUPPORT_CHAT)

/**
 * `null` — возможности не прочитаны: только [UnsupportedSections]; «Проверка состояния», «История событий», «Устройства
 * системы», разделы диагностики и «Лог состояния» — только по Bluetooth; у Микробота ([microbot]) нет «Проверки
 * состояния», «Истории событий», «Устройств системы» и диагностики.
 */
internal fun Set<DeviceFeature>?.toSections(bluetooth: Boolean, microbot: Boolean = false): List<MountSection> {
    if (this == null) return UnsupportedSections
    return MountSection.entries.filter { section ->
        when (section) {
            MountSection.FIRMWARE_UPDATE -> DeviceFeature.FIRMWARE_UPDATE in this

            MountSection.SETTINGS,
            MountSection.CONFIGURATOR,
            MountSection.TECH_REQUESTS,
            MountSection.COMMUNITY_MAPS,
            -> DeviceFeature.SETTINGS in this

            MountSection.BYPASS_LEARNING -> DeviceFeature.BYPASS_LEARNING in this

            MountSection.CLONE -> DeviceFeature.CLONE in this

            MountSection.DYNAMIC_DEVICES -> DeviceFeature.DYNAMIC_DEVICES in this

            MountSection.VOICE_FIRMWARE -> DeviceFeature.VOICE_FIRMWARE in this

            MountSection.CHECK_STATE,
            MountSection.EVENT_HISTORY,
            MountSection.SYSTEM_DEVICES,
            MountSection.CLIMATE,
            MountSection.CAN_DIAGNOSTICS,
            MountSection.OUTPUTS_DIAGNOSTICS,
            MountSection.HEATER,
            MountSection.FUEL_CALIBRATION,
            -> bluetooth && !microbot

            MountSection.SIGNAL_LOG -> bluetooth

            MountSection.ASSISTANT,
            MountSection.MOUNT_PASSPORT,
            MountSection.SUPPORT_CHAT,
            MountSection.VEHICLES,
            -> true
        }
    }
}

/**
 * Вкладки «Климат», «CAN команды» и «Выходы» в «Проверке состояния»: все три раздела диагностики доступны и CAN не
 * заводской.
 */
internal fun List<MountSection>.hasCheckStateDiagnostics(canLocked: Boolean): Boolean = MountSection.CLIMATE in this &&
    MountSection.CAN_DIAGNOSTICS in this &&
    MountSection.OUTPUTS_DIAGNOSTICS in this &&
    !canLocked

@Serializable
@SerialName("advanced-mount.MountExtra")
enum class MountExtra {
    REMOTE_SYNC,
}
