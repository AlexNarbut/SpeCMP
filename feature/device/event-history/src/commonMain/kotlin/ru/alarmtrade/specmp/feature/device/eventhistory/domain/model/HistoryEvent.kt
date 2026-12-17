package ru.alarmtrade.specmp.feature.device.eventhistory.domain.model

import kotlinx.datetime.LocalDateTime

/**
 * Событие журнала блока. [time] — по часам блока как есть; [title]/[subtitle] — готовые локализованные строки SDK;
 * [alarmCause] — зона-причина у тревоги (0x03), `null` — причина без своей зоны или не тревога.
 */
data class HistoryEvent(
    val time: LocalDateTime,
    val kind: HistoryEventKind,
    val title: String,
    val subtitle: String?,
    val alarmCause: HistoryAlarmCause?,
    val location: GeoPoint?,
    val metrics: HistoryMetrics,
    val car: HistoryCarState,
) {
    val category: HistoryEventCategory get() = kind.category
}

data class GeoPoint(val latitude: Float, val longitude: Float)

/** `null` — блок не записал показатель (напряжение и топливо 0); температуры — как есть, 0 °C — настоящее значение. */
data class HistoryMetrics(
    val voltage: Float?,
    val engineTemp: Int?,
    val cabinTemp: Int?,
    val outsideTemp: Int?,
    val fuelPercent: Int?,
) {
    /** `false` — «Блок не записал показатели»: нет напряжения и топлива и все температуры нулевые. */
    val isRecorded: Boolean
        get() = voltage != null || fuelPercent != null ||
            listOf(engineTemp, cabinTemp, outsideTemp).any { (it ?: 0) != 0 }
}

/** Снимок машины из пакета события: только то, что блок пишет в журнал (`design/features/event-history`). */
data class HistoryCarState(
    val security: HistorySecurity,
    val alarm: Boolean,
    val doorFrontLeftOpen: Boolean,
    val doorFrontRightOpen: Boolean,
    val doorRearLeftOpen: Boolean,
    val doorRearRightOpen: Boolean,
    val hoodOpen: Boolean,
    val trunkOpen: Boolean,
    val ignitionOn: Boolean,
    val engineRunning: Boolean,
    val brakePressed: Boolean,
    val neutral: Boolean,
    val lightsOn: Boolean,
    val heaterOn: Boolean,
    val serviceMode: Boolean,
    val programmingMode: Boolean,
)

enum class HistorySecurity { DISARMED, ARMED, ACTIVE_ARMED }

enum class HistoryAlarmCause {
    VOLTAGE,
    EXTRA_SENSOR_WARNING,
    EXTRA_SENSOR,
    SHOCK_WARNING,
    SHOCK,
    BRAKE,
    HANDBRAKE,
    TILT,
    MOTION,
    IGNITION,
    TRUNK,
    DOOR_FRONT_LEFT,
    DOOR_FRONT_RIGHT,
    DOOR_REAR_LEFT,
    DOOR_REAR_RIGHT,
    HOOD,
}

data class HistoryPage(val events: List<HistoryEvent>, val end: HistoryPageEnd)

/** Шаг чтения порции: события по одному по мере ответа блока, последним — [End]. */
sealed interface HistoryPageItem {
    data class Event(val event: HistoryEvent) : HistoryPageItem

    data class End(val end: HistoryPageEnd) : HistoryPageItem
}

/** [MORE] — порция полная; [JOURNAL_END] — журнал кончился; [INTERRUPTED] — блок не ответил посреди порции. */
enum class HistoryPageEnd { MORE, JOURNAL_END, INTERRUPTED }
