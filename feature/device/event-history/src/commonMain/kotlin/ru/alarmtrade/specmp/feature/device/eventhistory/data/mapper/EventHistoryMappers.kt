package ru.alarmtrade.specmp.feature.device.eventhistory.data.mapper

import ru.alarmtrade.devices.domain.alarmDevice.event.DeviceEventType
import ru.alarmtrade.devices.domain.alarmDevice.event.DeviceMainEventType
import ru.alarmtrade.devices.domain.alarmDevice.event.EventsHistoryPageEnd
import ru.alarmtrade.devices.domain.alarmDevice.event.EventsHistoryPageItem
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.AlarmZoneStatus
import ru.alarmtrade.devices.domain.alarmDevice.state.status.SecurityStatus
import ru.alarmtrade.devices.domain.alarmDevice.state.status.ServiceZoneStatus
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.GeoPoint
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryAlarmCause
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryCarState
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEvent
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEventKind
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryMetrics
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageEnd
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageItem
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistorySecurity

private const val GSM_SUB_LOST = 1
private const val GSM_SUB_INCOMING_CALL = 3

internal fun EventsHistoryPageItem.toHistoryPageItem(): HistoryPageItem = when (this) {
    is EventsHistoryPageItem.Event -> HistoryPageItem.Event(state.toHistoryEvent())
    is EventsHistoryPageItem.End -> HistoryPageItem.End(end.toHistoryPageEnd())
}

private fun EventsHistoryPageEnd.toHistoryPageEnd(): HistoryPageEnd = when (this) {
    EventsHistoryPageEnd.MORE -> HistoryPageEnd.MORE
    EventsHistoryPageEnd.JOURNAL_END -> HistoryPageEnd.JOURNAL_END
    EventsHistoryPageEnd.INTERRUPTED -> HistoryPageEnd.INTERRUPTED
}

// SDK заполняет title для всех кодов, кроме пустой записи и CAR_STATE, — их в порции нет.
internal fun DeviceState.toHistoryEvent(): HistoryEvent {
    val event = lastEvent
    return HistoryEvent(
        time = event.time,
        kind = event.event.toHistoryKind(),
        title = event.eventTitle.orEmpty(),
        subtitle = event.eventSubtitle?.takeIf { it.isNotBlank() },
        alarmCause = event.event.toAlarmCause(),
        location = GeoPoint(event.latitude, event.longitude).takeUnless { it.latitude == 0f && it.longitude == 0f },
        metrics = HistoryMetrics(
            voltage = carState.voltage.takeIf { it > 0f },
            engineTemp = event.engineTemperature,
            cabinTemp = event.cabinTemperature,
            outsideTemp = event.outsideTemperature,
            fuelPercent = event.fuelLevel.takeIf { it > 0 },
        ),
        car = toHistoryCar(),
    )
}

private fun DeviceState.toHistoryCar(): HistoryCarState {
    val car = carState
    return HistoryCarState(
        security = when (alarmDeviceState.securityStatus) {
            SecurityStatus.DISARMED -> HistorySecurity.DISARMED
            SecurityStatus.ARMED -> HistorySecurity.ARMED
            SecurityStatus.ACTIVE_ARMED -> HistorySecurity.ACTIVE_ARMED
        },
        alarm = alarmDeviceState.isAlarm,
        doorFrontLeftOpen = car.frontLeftDoor.isOn(),
        doorFrontRightOpen = car.frontRightDoor.isOn(),
        doorRearLeftOpen = car.rearLeftDoor.isOn(),
        doorRearRightOpen = car.rearRightDoor.isOn(),
        hoodOpen = car.hood.isOn(),
        trunkOpen = car.trunk.isOn(),
        ignitionOn = car.ignition.isOn(),
        engineRunning = car.engineState.engineStatus.isStarted(),
        brakePressed = car.brake.isOn(),
        neutral = car.parking.isOn(),
        lightsOn = car.light,
        heaterOn = car.heaterState.heaterStatus == ServiceZoneStatus.OPEN,
        serviceMode = alarmDeviceState.serviceMode == ServiceZoneStatus.OPEN,
        programmingMode = alarmDeviceState.programMode == ServiceZoneStatus.OPEN,
    )
}

private fun AlarmZoneStatus.isOn(): Boolean = this != AlarmZoneStatus.CLOSE

// Подсобытие 0x03: 1…16 — по порядку этого списка; 17 (штатная сигнализация) и прочие — без своей зоны.
private val ALARM_CAUSES_BY_SUB = listOf(
    HistoryAlarmCause.VOLTAGE,
    HistoryAlarmCause.EXTRA_SENSOR_WARNING,
    HistoryAlarmCause.EXTRA_SENSOR,
    HistoryAlarmCause.SHOCK_WARNING,
    HistoryAlarmCause.SHOCK,
    HistoryAlarmCause.BRAKE,
    HistoryAlarmCause.HANDBRAKE,
    HistoryAlarmCause.TILT,
    HistoryAlarmCause.MOTION,
    HistoryAlarmCause.IGNITION,
    HistoryAlarmCause.TRUNK,
    HistoryAlarmCause.DOOR_FRONT_LEFT,
    HistoryAlarmCause.DOOR_FRONT_RIGHT,
    HistoryAlarmCause.DOOR_REAR_LEFT,
    HistoryAlarmCause.DOOR_REAR_RIGHT,
    HistoryAlarmCause.HOOD,
)

internal fun DeviceEventType.toAlarmCause(): HistoryAlarmCause? =
    if (eventType == DeviceMainEventType.ALARM) ALARM_CAUSES_BY_SUB.getOrNull(subEvent - 1) else null

internal fun DeviceEventType.toHistoryKind(): HistoryEventKind = when (eventType) {
    DeviceMainEventType.GSM_CONNECTION -> when (subEvent) {
        GSM_SUB_LOST -> HistoryEventKind.GSM_CONNECTION_LOST
        GSM_SUB_INCOMING_CALL -> HistoryEventKind.GSM_INCOMING_CALL
        else -> HistoryEventKind.GSM_CONNECTION
    }

    else -> eventType.toHistoryKind()
}

@Suppress("CyclomaticComplexMethod", "LongMethod")
internal fun DeviceMainEventType.toHistoryKind(): HistoryEventKind = when (this) {
    DeviceMainEventType.ARMING -> HistoryEventKind.ARMING

    DeviceMainEventType.DISARMING -> HistoryEventKind.DISARMING

    DeviceMainEventType.ALARM -> HistoryEventKind.ALARM

    DeviceMainEventType.REMOTE_ENGINE_START -> HistoryEventKind.REMOTE_ENGINE_START

    DeviceMainEventType.ENGINE_STOP -> HistoryEventKind.ENGINE_STOP

    DeviceMainEventType.ENGINE_BLOCKED -> HistoryEventKind.ENGINE_BLOCKED

    DeviceMainEventType.SERVICE_MODE_ACTIVATION -> HistoryEventKind.SERVICE_MODE_ACTIVATION

    DeviceMainEventType.SETTINGS_CHANGED -> HistoryEventKind.SETTINGS_CHANGED

    DeviceMainEventType.FUELING -> HistoryEventKind.FUELING

    DeviceMainEventType.CRASH -> HistoryEventKind.CRASH

    DeviceMainEventType.GSM_CONNECTION -> HistoryEventKind.GSM_CONNECTION

    DeviceMainEventType.EMERGENCY_CALL -> HistoryEventKind.EMERGENCY_CALL

    DeviceMainEventType.UNSUCCESSFUL_ENGINE_START -> HistoryEventKind.UNSUCCESSFUL_ENGINE_START

    DeviceMainEventType.TRACKING_ACTIVATION -> HistoryEventKind.TRACKING_ACTIVATION

    DeviceMainEventType.TRACKING_DEACTIVATION -> HistoryEventKind.TRACKING_DEACTIVATION

    DeviceMainEventType.POWER_OFF -> HistoryEventKind.POWER_OFF

    DeviceMainEventType.TRUNK_OPENING -> HistoryEventKind.TRUNK_OPENING

    DeviceMainEventType.PRODUCTION_TEST -> HistoryEventKind.PRODUCTION_TEST

    DeviceMainEventType.LOW_VOLTAGE -> HistoryEventKind.LOW_VOLTAGE

    DeviceMainEventType.CAR_STATE -> HistoryEventKind.CAR_STATE

    DeviceMainEventType.ENTER_PROGRAMING_MODE -> HistoryEventKind.ENTER_PROGRAMMING_MODE

    DeviceMainEventType.ACTIVE_SECURITY_ARMING -> HistoryEventKind.ACTIVE_SECURITY_ARMING

    DeviceMainEventType.ACTIVE_SECURITY_DISARMING -> HistoryEventKind.ACTIVE_SECURITY_DISARMING

    DeviceMainEventType.ACTIVE_SECURITY_ALARM -> HistoryEventKind.ACTIVE_SECURITY_ALARM

    DeviceMainEventType.ENGINE_HEATER_ACTIVATING -> HistoryEventKind.ENGINE_HEATER_ACTIVATING

    DeviceMainEventType.ENGINE_HEATER_DEACTIVATING -> HistoryEventKind.ENGINE_HEATER_DEACTIVATING

    DeviceMainEventType.POTHOLE_ON_ROAD -> HistoryEventKind.POTHOLE_ON_ROAD

    DeviceMainEventType.DRIVING_STYLE -> HistoryEventKind.DRIVING_STYLE

    DeviceMainEventType.ACCELERATION_SENSOR_CALIBRATED -> HistoryEventKind.ACCELERATION_SENSOR_CALIBRATED

    DeviceMainEventType.PROLONG_ENGINE_RUNNING -> HistoryEventKind.PROLONG_ENGINE_RUNNING

    DeviceMainEventType.SERVICE_MODE_DEACTIVATION -> HistoryEventKind.SERVICE_MODE_DEACTIVATION

    DeviceMainEventType.NAV11_STATUS -> HistoryEventKind.NAV11_STATUS

    DeviceMainEventType.GSM_CHANNEL_ACTIVATING -> HistoryEventKind.GSM_CHANNEL_ACTIVATING

    DeviceMainEventType.GSM_CHANNEL_DEACTIVATING -> HistoryEventKind.GSM_CHANNEL_DEACTIVATING

    DeviceMainEventType.POINT -> HistoryEventKind.POINT

    DeviceMainEventType.BLUETOOTH_STATUS -> HistoryEventKind.BLUETOOTH_STATUS

    DeviceMainEventType.DTC_CODES_READ_REQUEST -> HistoryEventKind.DTC_CODES_READ_REQUEST

    DeviceMainEventType.DTC_CODES_READ_ERROR -> HistoryEventKind.DTC_CODES_READ_ERROR

    DeviceMainEventType.DTC_CODES_READ_SUCCESS -> HistoryEventKind.DTC_CODES_READ_SUCCESS

    DeviceMainEventType.DTC_CODES_DELETE_REQUEST -> HistoryEventKind.DTC_CODES_DELETE_REQUEST

    DeviceMainEventType.DTC_CODES_DELETE_RESULT -> HistoryEventKind.DTC_CODES_DELETE_RESULT

    DeviceMainEventType.SYSTEM_MESSAGE -> HistoryEventKind.SYSTEM_MESSAGE

    DeviceMainEventType.ECO_MODE_ACTIVATION -> HistoryEventKind.ECO_MODE_ACTIVATION

    DeviceMainEventType.ECO_MODE_DEACTIVATION -> HistoryEventKind.ECO_MODE_DEACTIVATION

    DeviceMainEventType.DEFLATED_TYRE -> HistoryEventKind.DEFLATED_TYRE

    DeviceMainEventType.ENABLE_DISARMING_WITHOUT_TAG_PROHIBITION ->
        HistoryEventKind.ENABLE_DISARMING_WITHOUT_TAG_PROHIBITION

    DeviceMainEventType.DISABLE_DISARMING_WITHOUT_TAG_PROHIBITION ->
        HistoryEventKind.DISABLE_DISARMING_WITHOUT_TAG_PROHIBITION

    DeviceMainEventType.ENABLE_TAG_INQUIRY -> HistoryEventKind.ENABLE_TAG_INQUIRY

    DeviceMainEventType.DISABLE_TAG_INQUIRY -> HistoryEventKind.DISABLE_TAG_INQUIRY

    DeviceMainEventType.START_CHARGING -> HistoryEventKind.START_CHARGING

    DeviceMainEventType.STOP_CHARGING -> HistoryEventKind.STOP_CHARGING

    DeviceMainEventType.EMPTY, DeviceMainEventType.UNKNOWN -> HistoryEventKind.UNKNOWN
}
