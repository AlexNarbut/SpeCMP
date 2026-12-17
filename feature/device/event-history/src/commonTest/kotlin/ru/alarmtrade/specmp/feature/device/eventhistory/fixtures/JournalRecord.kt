package ru.alarmtrade.specmp.feature.device.eventhistory.fixtures

import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.devices.domain.alarmDevice.event.DeviceEvent
import ru.alarmtrade.devices.domain.alarmDevice.event.DeviceEventType
import ru.alarmtrade.devices.domain.alarmDevice.event.DeviceMainEventType
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.AlarmDeviceState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.AlarmZoneStatus
import ru.alarmtrade.devices.domain.alarmDevice.state.status.CarState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.EngineStatus
import ru.alarmtrade.devices.domain.alarmDevice.state.status.SecurityStatus
import ru.alarmtrade.devices.domain.alarmDevice.state.status.ServiceZoneStatus

/**
 * Одна запись журнала блока так, как её видно в логе телефона, — из неё собирается настоящий SDK `DeviceState`
 * (как после `AlarmDeviceTelemetryToDeviceStateMapper` + тексты журнала SDK).
 *
 * [time] — ISO по часам блока; [code]/[sub] — основной код и подсобытие; [title]/[subtitle] — строки SDK как есть;
 * [car] — флаги через пробел: `armed active alarm door_fl door_fr door_rl door_rr hood trunk ignition engine brake
 * neutral lights heater service prog`.
 */
internal data class JournalRecord(
    val time: String,
    val code: Int,
    val sub: Int = 0,
    val title: String,
    val subtitle: String? = null,
    val lat: Float = 0f,
    val lon: Float = 0f,
    val voltage: Float = 0f,
    val engineTemp: Int = 0,
    val cabinTemp: Int = 0,
    val outsideTemp: Int = 0,
    val fuel: Int = 0,
    val car: String = "",
)

private val CAR_FLAGS = setOf(
    "armed", "active", "alarm", "door_fl", "door_fr", "door_rl", "door_rr", "hood", "trunk", "ignition", "engine",
    "brake", "neutral", "lights", "heater", "service", "prog",
)

internal fun JournalRecord.toDeviceState(deviceId: Long = 1): DeviceState {
    val flags = car.split(' ').filter { it.isNotBlank() }.toSet()
    val unknown = flags - CAR_FLAGS
    require(unknown.isEmpty()) { "Unknown car flags $unknown in $this" }
    val alarm = "alarm" in flags
    val eventType = DeviceEventType(DeviceMainEventType.getRuleType(code), sub, code)
    fun zone(flag: String) = when {
        flag !in flags -> AlarmZoneStatus.CLOSE
        alarm -> AlarmZoneStatus.ALARM
        else -> AlarmZoneStatus.OPEN
    }
    fun switch(flag: String) = if (flag in flags) AlarmZoneStatus.OPEN else AlarmZoneStatus.CLOSE
    fun mode(flag: String) = if (flag in flags) ServiceZoneStatus.OPEN else ServiceZoneStatus.CLOSE
    val empty = CarState.Empty
    val carState = empty.copy(
        engineState = empty.engineState.copy(
            engineStatus = if ("engine" in flags) EngineStatus.START else EngineStatus.STOP,
            temperature = engineTemp,
        ),
        cabinTemp = cabinTemp,
        outsideTemp = outsideTemp,
        voltage = voltage,
        light = "lights" in flags,
        frontLeftDoor = zone("door_fl"),
        frontRightDoor = zone("door_fr"),
        rearLeftDoor = zone("door_rl"),
        rearRightDoor = zone("door_rr"),
        hood = zone("hood"),
        trunk = zone("trunk"),
        ignition = switch("ignition"),
        brake = switch("brake"),
        parking = switch("neutral"),
        fuel = empty.fuel.copy(fuelInPercents = fuel),
        heaterState = empty.heaterState.copy(heaterStatus = mode("heater")),
    )
    val alarmDeviceState = AlarmDeviceState.Empty.copy(
        securityStatus = when {
            "active" in flags -> SecurityStatus.ACTIVE_ARMED
            "armed" in flags -> SecurityStatus.ARMED
            else -> SecurityStatus.DISARMED
        },
        serviceMode = mode("service"),
        programMode = mode("prog"),
        isAlarm = alarm,
    )
    val dateTime = LocalDateTime.parse(time)
    val event = DeviceEvent.Empty.copy(
        deviceId = deviceId,
        time = dateTime,
        event = eventType,
        eventTitle = title,
        eventSubtitle = subtitle,
        latitude = lat,
        longitude = lon,
        engineTemperature = engineTemp,
        cabinTemperature = cabinTemp,
        outsideTemperature = outsideTemp,
        fuelLevel = fuel,
    )
    return DeviceState.Empty.copy(
        deviceId = deviceId,
        isValid = true,
        carState = carState,
        alarmDeviceState = alarmDeviceState,
        deviceTime = dateTime,
        serverTime = dateTime,
        lastEvent = event,
    )
}
