package ru.alarmtrade.specmp.feature.device.state.ui.presentation.model

import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleDoor
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleLock
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehiclePart
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleScheme
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleTone
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState
import ru.alarmtrade.specmp.feature.device.state.domain.model.Zone
import ru.alarmtrade.specmp.feature.device.state.domain.model.ZoneTone
import ru.alarmtrade.specmp.feature.device.state.domain.model.ZoneValue

/** Силуэт живой телеметрии; `null` — данных ещё нет: нейтральная машина. */
internal fun VehicleState?.scheme(): VehicleScheme {
    if (this == null) return VehicleScheme()
    val doors = DoorZones.mapNotNull { (zone, door) -> zone(zone).tone.activeTone()?.let { door to it } }.toMap()
    val parts = buildMap {
        PartZones.forEach { (zone, part) -> zone(zone).tone.activeTone()?.let { put(part, it) } }
        sensorPart(zone(Zone.SHOCK), extra = false)?.let { put(it, zone(Zone.SHOCK).tone.vehicleTone) }
        sensorPart(zone(Zone.EXTRA_SENSOR), extra = true)?.let { put(it, zone(Zone.EXTRA_SENSOR).tone.vehicleTone) }
        overlays().forEach { put(it.part, VehicleTone.ACTIVE) }
    }
    return VehicleScheme(lock = mainState().lock, doors = doors, parts = parts)
}

private fun ZoneTone.activeTone(): VehicleTone? = vehicleTone.takeIf { it != VehicleTone.REST }

private val ZoneTone.vehicleTone: VehicleTone
    get() = when (this) {
        ZoneTone.REST -> VehicleTone.REST
        ZoneTone.ACTIVE -> VehicleTone.ACTIVE
        ZoneTone.ALARM -> VehicleTone.ALARM
        ZoneTone.MUTED -> VehicleTone.MUTED
    }

private val VehicleMainState.lock: VehicleLock
    get() = when (this) {
        VehicleMainState.PROGRAM -> VehicleLock.PROGRAM
        VehicleMainState.SERVICE -> VehicleLock.SERVICE
        VehicleMainState.ALARM -> VehicleLock.ALARM
        VehicleMainState.ARMED -> VehicleLock.ARMED
        VehicleMainState.DISARMED -> VehicleLock.DISARMED
    }

private val VehicleOverlay.part: VehiclePart
    get() = when (this) {
        VehicleOverlay.HEATER -> VehiclePart.HEATER
        VehicleOverlay.ENGINE_RUNNING -> VehiclePart.ENGINE_RUNNING
        VehicleOverlay.SIREN_SIGNALS -> VehiclePart.SIREN_SIGNALS
        VehicleOverlay.SIREN_WARNINGS -> VehiclePart.SIREN_WARNINGS
        VehicleOverlay.HANDS_FREE_ARMING -> VehiclePart.HANDS_FREE_ARMING
        VehicleOverlay.HANDS_FREE_DISARMING -> VehiclePart.HANDS_FREE_DISARMING
        VehicleOverlay.HANDS_FREE_BOTH -> VehiclePart.HANDS_FREE_BOTH
    }

private fun sensorPart(value: ZoneValue, extra: Boolean): VehiclePart? = when (value) {
    ZoneValue.WARNING -> if (extra) VehiclePart.EXTRA_SENSOR_WARNING else VehiclePart.SHOCK_WARNING
    ZoneValue.MAIN -> if (extra) VehiclePart.EXTRA_SENSOR_MAIN else VehiclePart.SHOCK_MAIN
    ZoneValue.WARNING_OFF -> if (extra) VehiclePart.EXTRA_SENSOR_WARNING_OFF else VehiclePart.SHOCK_WARNING_OFF
    ZoneValue.MAIN_OFF -> if (extra) VehiclePart.EXTRA_SENSOR_MAIN_OFF else VehiclePart.SHOCK_MAIN_OFF
    else -> null
}

private val DoorZones = listOf(
    Zone.DOOR_FRONT_LEFT to VehicleDoor.FRONT_LEFT,
    Zone.DOOR_FRONT_RIGHT to VehicleDoor.FRONT_RIGHT,
    Zone.DOOR_REAR_LEFT to VehicleDoor.REAR_LEFT,
    Zone.DOOR_REAR_RIGHT to VehicleDoor.REAR_RIGHT,
)

private val PartZones = listOf(
    Zone.HOOD to VehiclePart.HOOD,
    Zone.TRUNK to VehiclePart.TRUNK,
    Zone.IGNITION to VehiclePart.IGNITION,
    Zone.BRAKE to VehiclePart.BRAKE,
    Zone.NEUTRAL to VehiclePart.NEUTRAL,
    Zone.LIGHTS to VehiclePart.LIGHTS,
    Zone.MOTION to VehiclePart.MOTION,
    Zone.TILT to VehiclePart.TILT,
)
