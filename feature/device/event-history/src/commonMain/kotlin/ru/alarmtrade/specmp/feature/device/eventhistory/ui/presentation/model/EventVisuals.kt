package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model

import org.jetbrains.compose.resources.StringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_category_value_alarm
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_category_value_engine
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_category_value_link
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_category_value_other
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_category_value_security
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_category_value_service
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_category_value_trip
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_category_value_warning
import ru.alarmtrade.specmp.core.ui.view.badge.CmpIconTileTone
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.surface.CmpTagTone
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryAlarmCause
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEvent
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEventCategory
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEventKind

/** Иконка строки (`design/features/event-history/README.md`, «Иконки»): у тревоги — по зоне-причине. */
internal val HistoryEvent.icon: CmpIcons
    get() = if (kind == HistoryEventKind.ALARM) alarmCause?.icon ?: CmpIcons.Siren else kind.icon

internal val HistoryEventCategory.tileTone: CmpIconTileTone
    get() = when (this) {
        HistoryEventCategory.ALARM -> CmpIconTileTone.Error
        HistoryEventCategory.WARNING -> CmpIconTileTone.Warning
        HistoryEventCategory.SECURITY -> CmpIconTileTone.Brand
        HistoryEventCategory.ENGINE -> CmpIconTileTone.Success
        HistoryEventCategory.SERVICE -> CmpIconTileTone.Info
        HistoryEventCategory.LINK, HistoryEventCategory.TRIP, HistoryEventCategory.OTHER -> CmpIconTileTone.Neutral
    }

internal val HistoryEventCategory.tagTone: CmpTagTone
    get() = when (this) {
        HistoryEventCategory.ALARM -> CmpTagTone.Error
        HistoryEventCategory.WARNING -> CmpTagTone.Warning
        HistoryEventCategory.SECURITY -> CmpTagTone.Brand
        HistoryEventCategory.ENGINE -> CmpTagTone.Success
        HistoryEventCategory.SERVICE -> CmpTagTone.Info
        HistoryEventCategory.LINK, HistoryEventCategory.TRIP, HistoryEventCategory.OTHER -> CmpTagTone.Neutral
    }

internal val HistoryEventCategory.label: StringResource
    get() = when (this) {
        HistoryEventCategory.ALARM -> Strings.string.eventhistory_category_value_alarm
        HistoryEventCategory.WARNING -> Strings.string.eventhistory_category_value_warning
        HistoryEventCategory.SECURITY -> Strings.string.eventhistory_category_value_security
        HistoryEventCategory.ENGINE -> Strings.string.eventhistory_category_value_engine
        HistoryEventCategory.SERVICE -> Strings.string.eventhistory_category_value_service
        HistoryEventCategory.LINK -> Strings.string.eventhistory_category_value_link
        HistoryEventCategory.TRIP -> Strings.string.eventhistory_category_value_trip
        HistoryEventCategory.OTHER -> Strings.string.eventhistory_category_value_other
    }

private val HistoryAlarmCause.icon: CmpIcons
    get() = when (this) {
        HistoryAlarmCause.VOLTAGE -> CmpIcons.Battery

        HistoryAlarmCause.EXTRA_SENSOR_WARNING -> CmpIcons.ExtraSensorWarning

        HistoryAlarmCause.EXTRA_SENSOR -> CmpIcons.ExtraSensor

        HistoryAlarmCause.SHOCK_WARNING -> CmpIcons.ShockWarning

        HistoryAlarmCause.SHOCK -> CmpIcons.Shock

        HistoryAlarmCause.BRAKE -> CmpIcons.BrakePedal

        HistoryAlarmCause.HANDBRAKE -> CmpIcons.Handbrake

        HistoryAlarmCause.TILT -> CmpIcons.Tilt

        HistoryAlarmCause.MOTION -> CmpIcons.Motion

        HistoryAlarmCause.IGNITION -> CmpIcons.Ignition

        HistoryAlarmCause.TRUNK -> CmpIcons.Trunk

        HistoryAlarmCause.HOOD -> CmpIcons.Hood

        HistoryAlarmCause.DOOR_FRONT_LEFT,
        HistoryAlarmCause.DOOR_FRONT_RIGHT,
        HistoryAlarmCause.DOOR_REAR_LEFT,
        HistoryAlarmCause.DOOR_REAR_RIGHT,
        -> CmpIcons.Door
    }

@Suppress("CyclomaticComplexMethod")
private val HistoryEventKind.icon: CmpIcons
    get() = when (this) {
        HistoryEventKind.ARMING -> CmpIcons.ArmLock
        HistoryEventKind.DISARMING -> CmpIcons.DisarmLock
        HistoryEventKind.ALARM -> CmpIcons.Siren
        HistoryEventKind.REMOTE_ENGINE_START -> CmpIcons.Autostart
        HistoryEventKind.ENGINE_STOP -> CmpIcons.EngineStop
        HistoryEventKind.ENGINE_BLOCKED -> CmpIcons.EngineBlocked
        HistoryEventKind.SERVICE_MODE_ACTIVATION -> CmpIcons.ServiceModeOn
        HistoryEventKind.SETTINGS_CHANGED -> CmpIcons.Tune
        HistoryEventKind.FUELING -> CmpIcons.Fueling
        HistoryEventKind.CRASH -> CmpIcons.Crash
        HistoryEventKind.GSM_CONNECTION -> CmpIcons.GsmSignal
        HistoryEventKind.GSM_CONNECTION_LOST -> CmpIcons.GsmLost
        HistoryEventKind.GSM_INCOMING_CALL -> CmpIcons.Call
        HistoryEventKind.EMERGENCY_CALL -> CmpIcons.EmergencyCall
        HistoryEventKind.UNSUCCESSFUL_ENGINE_START -> CmpIcons.EngineStartFailed
        HistoryEventKind.TRACKING_ACTIVATION -> CmpIcons.TrackingOn
        HistoryEventKind.TRACKING_DEACTIVATION -> CmpIcons.TrackingOff
        HistoryEventKind.POWER_OFF -> CmpIcons.PowerOff
        HistoryEventKind.TRUNK_OPENING -> CmpIcons.Trunk
        HistoryEventKind.PRODUCTION_TEST -> CmpIcons.Factory
        HistoryEventKind.LOW_VOLTAGE -> CmpIcons.LowVoltage
        HistoryEventKind.CAR_STATE -> CmpIcons.DirectionsCar
        HistoryEventKind.ENTER_PROGRAMMING_MODE -> CmpIcons.ProgrammingMode
        HistoryEventKind.ACTIVE_SECURITY_ARMING -> CmpIcons.ShieldOn
        HistoryEventKind.ACTIVE_SECURITY_DISARMING -> CmpIcons.ShieldOff
        HistoryEventKind.ACTIVE_SECURITY_ALARM -> CmpIcons.ShieldAlert
        HistoryEventKind.ENGINE_HEATER_ACTIVATING -> CmpIcons.HeaterFlame
        HistoryEventKind.ENGINE_HEATER_DEACTIVATING -> CmpIcons.HeaterOff
        HistoryEventKind.POTHOLE_ON_ROAD -> CmpIcons.Pothole
        HistoryEventKind.DRIVING_STYLE -> CmpIcons.DrivingStyle
        HistoryEventKind.ACCELERATION_SENSOR_CALIBRATED -> CmpIcons.AccelCalibrated
        HistoryEventKind.PROLONG_ENGINE_RUNNING -> CmpIcons.EngineProlong
        HistoryEventKind.SERVICE_MODE_DEACTIVATION -> CmpIcons.ServiceModeOff
        HistoryEventKind.NAV11_STATUS -> CmpIcons.Nav11Status
        HistoryEventKind.GSM_CHANNEL_ACTIVATING -> CmpIcons.GsmSignal
        HistoryEventKind.GSM_CHANNEL_DEACTIVATING -> CmpIcons.GsmChannelOff
        HistoryEventKind.POINT -> CmpIcons.LocationOn
        HistoryEventKind.BLUETOOTH_STATUS -> CmpIcons.Bluetooth
        HistoryEventKind.DTC_CODES_READ_REQUEST -> CmpIcons.DtcReadRequest
        HistoryEventKind.DTC_CODES_READ_ERROR -> CmpIcons.DtcReadError
        HistoryEventKind.DTC_CODES_READ_SUCCESS -> CmpIcons.DtcReadSuccess
        HistoryEventKind.DTC_CODES_DELETE_REQUEST, HistoryEventKind.DTC_CODES_DELETE_RESULT -> CmpIcons.DtcDeleteRequest
        HistoryEventKind.SYSTEM_MESSAGE -> CmpIcons.SystemMessage
        HistoryEventKind.ECO_MODE_ACTIVATION -> CmpIcons.EcoOn
        HistoryEventKind.ECO_MODE_DEACTIVATION -> CmpIcons.EcoOff
        HistoryEventKind.DEFLATED_TYRE -> CmpIcons.TyreDeflated
        HistoryEventKind.ENABLE_DISARMING_WITHOUT_TAG_PROHIBITION -> CmpIcons.TagDisarmLockOn
        HistoryEventKind.DISABLE_DISARMING_WITHOUT_TAG_PROHIBITION -> CmpIcons.TagDisarmLockOff
        HistoryEventKind.ENABLE_TAG_INQUIRY -> CmpIcons.TagPollingOn
        HistoryEventKind.DISABLE_TAG_INQUIRY -> CmpIcons.TagPollingOff
        HistoryEventKind.START_CHARGING -> CmpIcons.EvStation
        HistoryEventKind.STOP_CHARGING -> CmpIcons.ChargingStop
        HistoryEventKind.UNKNOWN -> CmpIcons.HelpOutline
    }
