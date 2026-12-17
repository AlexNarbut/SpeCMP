package ru.alarmtrade.specmp.feature.device.presentation.core.vehicle

import androidx.compose.runtime.Immutable

enum class VehicleTone { REST, ACTIVE, ALARM, MUTED }

enum class VehicleLock { DISARMED, ARMED, ALARM, SERVICE, PROGRAM }

enum class VehicleDoor { FRONT_LEFT, FRONT_RIGHT, REAR_LEFT, REAR_RIGHT }

/** Слои силуэта поверх кузова в порядке рисования; [overLock] — поверх замка на крыше. */
enum class VehiclePart(val overLock: Boolean = false) {
    HOOD,
    TRUNK,
    IGNITION,
    BRAKE,
    NEUTRAL,
    LIGHTS,
    MOTION,
    TILT,
    SHOCK_WARNING,
    SHOCK_MAIN,
    SHOCK_WARNING_OFF,
    SHOCK_MAIN_OFF,
    EXTRA_SENSOR_WARNING,
    EXTRA_SENSOR_MAIN,
    EXTRA_SENSOR_WARNING_OFF,
    EXTRA_SENSOR_MAIN_OFF,
    HEATER(overLock = true),
    ENGINE_RUNNING(overLock = true),
    SIREN_SIGNALS(overLock = true),
    SIREN_WARNINGS(overLock = true),
    HANDS_FREE_ARMING(overLock = true),
    HANDS_FREE_DISARMING(overLock = true),
    HANDS_FREE_BOTH(overLock = true),
}

/**
 * Что подсвечено на силуэте машины сверху. Дверь не из [doors] — закрыта, из [doors] — открытая створка в своём тоне;
 * слой не из [parts] не рисуется. По умолчанию — нейтральная машина: всё серое, двери закрыты, снято с охраны.
 */
@Immutable
data class VehicleScheme(
    val lock: VehicleLock = VehicleLock.DISARMED,
    val doors: Map<VehicleDoor, VehicleTone> = emptyMap(),
    val parts: Map<VehiclePart, VehicleTone> = emptyMap(),
) {
    /** Капот открыт или в тревоге — залит цветом: рисунок и надпись поверх него — контрастным цветом. */
    val hoodFilled: Boolean get() = (parts[VehiclePart.HOOD] ?: VehicleTone.REST) != VehicleTone.REST
}
