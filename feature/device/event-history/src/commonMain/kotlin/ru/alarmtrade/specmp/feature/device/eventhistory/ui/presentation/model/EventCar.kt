package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryAlarmCause
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryCarState
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEvent
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEventKind
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistorySecurity
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleDoor
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleLock
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehiclePart
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleScheme
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleTone

internal enum class CarOpening { DOOR_FRONT_LEFT, DOOR_FRONT_RIGHT, DOOR_REAR_LEFT, DOOR_REAR_RIGHT, HOOD, TRUNK }

internal enum class CarMode {
    ENGINE_RUNNING,
    IGNITION_ON,
    HEATER_ON,
    LIGHTS_ON,
    BRAKE_PRESSED,
    NEUTRAL,
    SERVICE,
    PROGRAMMING,
}

/** Строка «Машина на момент события» словами: то же, что на силуэте, — состояние не только цветом. */
@Immutable
internal sealed interface CarFact {
    val tone: VehicleTone

    /** [reason] — подсобытие SDK («открыта левая передняя дверь»), без него — название события. */
    data class Alarm(val reason: String) : CarFact {
        override val tone: VehicleTone get() = VehicleTone.ALARM
    }

    data class Security(val security: HistorySecurity) : CarFact {
        override val tone: VehicleTone
            get() = if (security == HistorySecurity.DISARMED) VehicleTone.REST else VehicleTone.ACTIVE
    }

    data class Open(val openings: List<CarOpening>) : CarFact {
        override val tone: VehicleTone get() = VehicleTone.ACTIVE
    }

    data object AllClosed : CarFact {
        override val tone: VehicleTone get() = VehicleTone.REST
    }

    data class Mode(val mode: CarMode) : CarFact {
        override val tone: VehicleTone get() = VehicleTone.ACTIVE
    }
}

internal val HistoryEvent.isAlarm: Boolean
    get() = car.alarm || kind == HistoryEventKind.ALARM || kind == HistoryEventKind.ACTIVE_SECURITY_ALARM

/** Силуэт события: открытое — акцентом, зона-причина тревоги (и предупредительная) — красным. */
internal fun HistoryEvent.vehicleScheme(): VehicleScheme {
    val cause = alarmCause
    val opened = car.openings()
    val doors = DoorOpenings.mapNotNull { (opening, door) ->
        toneOf(opening, opened, cause)?.let { door to it }
    }.toMap()
    val parts = buildMap {
        toneOf(CarOpening.HOOD, opened, cause)?.let { put(VehiclePart.HOOD, it) }
        toneOf(CarOpening.TRUNK, opened, cause)?.let { put(VehiclePart.TRUNK, it) }
        flagTone(car.ignitionOn, cause == HistoryAlarmCause.IGNITION)?.let { put(VehiclePart.IGNITION, it) }
        flagTone(car.brakePressed, cause == HistoryAlarmCause.BRAKE)?.let { put(VehiclePart.BRAKE, it) }
        if (car.neutral) put(VehiclePart.NEUTRAL, VehicleTone.ACTIVE)
        if (car.lightsOn) put(VehiclePart.LIGHTS, VehicleTone.ACTIVE)
        CausePart[cause]?.let { put(it, VehicleTone.ALARM) }
        if (car.heaterOn) put(VehiclePart.HEATER, VehicleTone.ACTIVE)
        if (car.engineRunning) put(VehiclePart.ENGINE_RUNNING, VehicleTone.ACTIVE)
    }
    return VehicleScheme(lock = lock(), doors = doors, parts = parts)
}

internal fun HistoryEvent.carFacts(): List<CarFact> = buildList {
    if (isAlarm) add(CarFact.Alarm(subtitle ?: title))
    add(CarFact.Security(car.security))
    val causeOpening = CauseOpening[alarmCause]
    val opened = car.openings()
    val shown = opened - setOfNotNull(causeOpening)
    when {
        shown.isNotEmpty() -> add(CarFact.Open(CarOpening.entries.filter { it in shown }))
        causeOpening == null -> add(CarFact.AllClosed)
    }
    car.modes().forEach { add(CarFact.Mode(it)) }
}

private fun HistoryEvent.lock(): VehicleLock = when {
    car.programmingMode -> VehicleLock.PROGRAM
    car.serviceMode -> VehicleLock.SERVICE
    car.security == HistorySecurity.DISARMED -> VehicleLock.DISARMED
    isAlarm -> VehicleLock.ALARM
    else -> VehicleLock.ARMED
}

private fun HistoryCarState.openings(): Set<CarOpening> = buildSet {
    if (doorFrontLeftOpen) add(CarOpening.DOOR_FRONT_LEFT)
    if (doorFrontRightOpen) add(CarOpening.DOOR_FRONT_RIGHT)
    if (doorRearLeftOpen) add(CarOpening.DOOR_REAR_LEFT)
    if (doorRearRightOpen) add(CarOpening.DOOR_REAR_RIGHT)
    if (hoodOpen) add(CarOpening.HOOD)
    if (trunkOpen) add(CarOpening.TRUNK)
}

private fun HistoryCarState.modes(): List<CarMode> = listOfNotNull(
    CarMode.ENGINE_RUNNING.takeIf { engineRunning },
    CarMode.IGNITION_ON.takeIf { ignitionOn },
    CarMode.HEATER_ON.takeIf { heaterOn },
    CarMode.LIGHTS_ON.takeIf { lightsOn },
    CarMode.BRAKE_PRESSED.takeIf { brakePressed },
    CarMode.NEUTRAL.takeIf { neutral },
    CarMode.SERVICE.takeIf { serviceMode },
    CarMode.PROGRAMMING.takeIf { programmingMode },
)

private fun toneOf(opening: CarOpening, opened: Set<CarOpening>, cause: HistoryAlarmCause?): VehicleTone? =
    flagTone(opening in opened, CauseOpening[cause] == opening)

private fun flagTone(on: Boolean, cause: Boolean): VehicleTone? = when {
    cause -> VehicleTone.ALARM
    on -> VehicleTone.ACTIVE
    else -> null
}

private val DoorOpenings = listOf(
    CarOpening.DOOR_FRONT_LEFT to VehicleDoor.FRONT_LEFT,
    CarOpening.DOOR_FRONT_RIGHT to VehicleDoor.FRONT_RIGHT,
    CarOpening.DOOR_REAR_LEFT to VehicleDoor.REAR_LEFT,
    CarOpening.DOOR_REAR_RIGHT to VehicleDoor.REAR_RIGHT,
)

private val CauseOpening = mapOf(
    HistoryAlarmCause.DOOR_FRONT_LEFT to CarOpening.DOOR_FRONT_LEFT,
    HistoryAlarmCause.DOOR_FRONT_RIGHT to CarOpening.DOOR_FRONT_RIGHT,
    HistoryAlarmCause.DOOR_REAR_LEFT to CarOpening.DOOR_REAR_LEFT,
    HistoryAlarmCause.DOOR_REAR_RIGHT to CarOpening.DOOR_REAR_RIGHT,
    HistoryAlarmCause.HOOD to CarOpening.HOOD,
    HistoryAlarmCause.TRUNK to CarOpening.TRUNK,
)

private val CausePart = mapOf(
    HistoryAlarmCause.MOTION to VehiclePart.MOTION,
    HistoryAlarmCause.TILT to VehiclePart.TILT,
    HistoryAlarmCause.SHOCK to VehiclePart.SHOCK_MAIN,
    HistoryAlarmCause.SHOCK_WARNING to VehiclePart.SHOCK_WARNING,
    HistoryAlarmCause.EXTRA_SENSOR to VehiclePart.EXTRA_SENSOR_MAIN,
    HistoryAlarmCause.EXTRA_SENSOR_WARNING to VehiclePart.EXTRA_SENSOR_WARNING,
)
