package ru.alarmtrade.specmp.feature.device.eventhistory.data.mapper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.devices.domain.alarmDevice.event.DeviceEventType
import ru.alarmtrade.devices.domain.alarmDevice.event.DeviceMainEventType
import ru.alarmtrade.devices.domain.alarmDevice.event.EventsHistoryPageEnd
import ru.alarmtrade.devices.domain.alarmDevice.event.EventsHistoryPageItem
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.GeoPoint
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryAlarmCause
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryCarState
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEventCategory
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEventKind
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryMetrics
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageEnd
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageItem
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistorySecurity
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.JournalRecord
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.toDeviceState

class EventHistoryMappersTest {

    @Test
    fun `every sdk code maps to its own kind, empty and unknown to UNKNOWN`() {
        val renamed = mapOf(DeviceMainEventType.ENTER_PROGRAMING_MODE to HistoryEventKind.ENTER_PROGRAMMING_MODE)
        DeviceMainEventType.entries.forEach { type ->
            val expected = when (type) {
                DeviceMainEventType.EMPTY, DeviceMainEventType.UNKNOWN -> HistoryEventKind.UNKNOWN
                else -> renamed[type] ?: HistoryEventKind.valueOf(type.name)
            }
            assertEquals(expected, type.toHistoryKind(), type.name)
        }
        val reached = DeviceMainEventType.entries.map { it.toHistoryKind() }.toSet() +
            HistoryEventKind.GSM_CONNECTION_LOST + HistoryEventKind.GSM_INCOMING_CALL
        assertEquals(HistoryEventKind.entries.toSet(), reached, "no kind is unreachable")
    }

    @Test
    fun `gsm kind depends on sub event`() {
        val gsm = { sub: Int -> DeviceEventType(DeviceMainEventType.GSM_CONNECTION, sub).toHistoryKind() }
        assertEquals(HistoryEventKind.GSM_CONNECTION_LOST, gsm(1))
        assertEquals(HistoryEventKind.GSM_INCOMING_CALL, gsm(3))
        assertEquals(HistoryEventKind.GSM_CONNECTION, gsm(2))
        assertEquals(HistoryEventKind.GSM_CONNECTION, gsm(0))
        assertEquals(HistoryEventCategory.WARNING, HistoryEventKind.GSM_CONNECTION_LOST.category)
        assertEquals(HistoryEventCategory.LINK, HistoryEventKind.GSM_INCOMING_CALL.category)
    }

    @Test
    fun `alarm cause comes from the sub event of 0x03 only`() {
        val expected = listOf(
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
        expected.forEachIndexed { index, cause ->
            assertEquals(cause, DeviceEventType(DeviceMainEventType.ALARM, index + 1).toAlarmCause())
        }
        assertNull(DeviceEventType(DeviceMainEventType.ALARM, 0).toAlarmCause())
        assertNull(DeviceEventType(DeviceMainEventType.ALARM, 17).toAlarmCause(), "regular alarm has no zone")
        assertNull(DeviceEventType(DeviceMainEventType.ACTIVE_SECURITY_ALARM, 12).toAlarmCause())
    }

    @Test
    fun `categories follow the design table`() {
        val byCategory = HistoryEventKind.entries.groupBy { it.category }
        assertEquals(
            setOf(
                HistoryEventKind.ALARM,
                HistoryEventKind.CRASH,
                HistoryEventKind.EMERGENCY_CALL,
                HistoryEventKind.ACTIVE_SECURITY_ALARM,
            ),
            byCategory.getValue(HistoryEventCategory.ALARM).toSet(),
        )
        assertEquals(
            setOf(
                HistoryEventKind.ENGINE_BLOCKED,
                HistoryEventKind.UNSUCCESSFUL_ENGINE_START,
                HistoryEventKind.POWER_OFF,
                HistoryEventKind.LOW_VOLTAGE,
                HistoryEventKind.DTC_CODES_READ_ERROR,
                HistoryEventKind.DEFLATED_TYRE,
                HistoryEventKind.GSM_CONNECTION_LOST,
            ),
            byCategory.getValue(HistoryEventCategory.WARNING).toSet(),
        )
        assertEquals(
            setOf(
                HistoryEventKind.REMOTE_ENGINE_START,
                HistoryEventKind.ENGINE_STOP,
                HistoryEventKind.ENGINE_HEATER_ACTIVATING,
                HistoryEventKind.ENGINE_HEATER_DEACTIVATING,
                HistoryEventKind.PROLONG_ENGINE_RUNNING,
                HistoryEventKind.ECO_MODE_ACTIVATION,
                HistoryEventKind.ECO_MODE_DEACTIVATION,
            ),
            byCategory.getValue(HistoryEventCategory.ENGINE).toSet(),
        )
        assertEquals(
            setOf(HistoryEventKind.SYSTEM_MESSAGE, HistoryEventKind.CAR_STATE, HistoryEventKind.UNKNOWN),
            byCategory.getValue(HistoryEventCategory.OTHER).toSet(),
        )
        assertEquals(HistoryEventCategory.SERVICE, HistoryEventKind.DTC_CODES_DELETE_RESULT.category)
        assertEquals(HistoryEventCategory.SECURITY, HistoryEventKind.DISABLE_TAG_INQUIRY.category)
        assertEquals(HistoryEventCategory.TRIP, HistoryEventKind.STOP_CHARGING.category)
        assertEquals(HistoryEventCategory.LINK, HistoryEventKind.NAV11_STATUS.category)
    }

    @Test
    fun `event keeps sdk texts, time and metrics as is`() {
        val record = JournalRecord(
            "2026-12-17T03:47:31", 0x03, 12, "Тревога", "Открыта левая передняя дверь", 55.75f, 37.61f, 12.4f, 18, 4,
            -3, 42, car = "armed alarm door_fl",
        )

        val event = record.toDeviceState().toHistoryEvent()

        assertEquals(LocalDateTime.parse("2026-12-17T03:47:31"), event.time)
        assertEquals(HistoryEventKind.ALARM, event.kind)
        assertEquals("Тревога", event.title)
        assertEquals("Открыта левая передняя дверь", event.subtitle)
        assertEquals(HistoryAlarmCause.DOOR_FRONT_LEFT, event.alarmCause)
        assertEquals(GeoPoint(55.75f, 37.61f), event.location)
        assertEquals(HistoryMetrics(12.4f, 18, 4, -3, 42), event.metrics)
        assertEquals(HistorySecurity.ARMED, event.car.security)
        assertEquals(true, event.car.alarm)
        assertEquals(true, event.car.doorFrontLeftOpen, "alarm zone counts as open")
    }

    @Test
    fun `unknown code keeps the sdk title`() {
        val event = JournalRecord("2026-12-17T02:10:00", 0x5C, 3, "Событие 0x5C", "код 3").toDeviceState()
            .toHistoryEvent()

        assertEquals(HistoryEventKind.UNKNOWN, event.kind)
        assertEquals("Событие 0x5C", event.title)
        assertEquals("код 3", event.subtitle)
        assertEquals(HistoryEventCategory.OTHER, event.category)
    }

    @Test
    fun `zero coordinates, zero fuel and zero voltage are not recorded, zero temperatures are`() {
        val event = JournalRecord("2026-12-17T00:01:00", 0x02, 1, "Снятие с охраны", subtitle = " ").toDeviceState()
            .toHistoryEvent()

        assertNull(event.location)
        assertNull(event.subtitle, "blank sdk subtitle is no subtitle")
        assertEquals(
            HistoryMetrics(voltage = null, engineTemp = 0, cabinTemp = 0, outsideTemp = 0, fuelPercent = null),
            event.metrics,
        )
    }

    @Test
    fun `record without any metric is not recorded, any single metric makes it recorded`() {
        val none = JournalRecord("2026-12-17T00:01:00", 0x02, 1, "Снятие с охраны").toDeviceState().toHistoryEvent()
        assertFalse(none.metrics.isRecorded, "voltage 0, fuel 0 and all temperatures 0")

        val record = { voltage: Float, engine: Int, cabin: Int, outside: Int, fuel: Int ->
            JournalRecord(
                "2026-12-17T00:01:00", 0x02, 1, "Снятие с охраны", voltage = voltage, engineTemp = engine,
                cabinTemp = cabin, outsideTemp = outside, fuel = fuel,
            ).toDeviceState().toHistoryEvent().metrics
        }
        assertTrue(record(12.4f, 0, 0, 0, 0).isRecorded)
        assertTrue(record(0f, 0, 0, 0, 30).isRecorded)
        assertTrue(record(0f, 85, 0, 0, 0).isRecorded)
        assertTrue(record(0f, 0, -3, 0, 0).isRecorded)
        assertTrue(record(0f, 0, 0, -12, 0).isRecorded)
        assertEquals(HistoryMetrics(null, 0, 0, -12, null), record(0f, 0, 0, -12, 0), "0 °C stays a value")
    }

    @Test
    fun `metrics with null temperatures and nothing else are not recorded`() {
        assertFalse(HistoryMetrics(null, null, null, null, null).isRecorded)
        assertTrue(HistoryMetrics(null, null, 1, null, null).isRecorded)
    }

    @Test
    fun `page items map events and every end`() {
        val state = JournalRecord("2026-12-17T03:40:00", 0x01, 1, "Постановка под охрану").toDeviceState()

        assertEquals(
            HistoryPageItem.Event(state.toHistoryEvent()),
            EventsHistoryPageItem.Event(state).toHistoryPageItem(),
        )
        EventsHistoryPageEnd.entries.forEach { end ->
            assertEquals(
                HistoryPageItem.End(HistoryPageEnd.valueOf(end.name)),
                EventsHistoryPageItem.End(end).toHistoryPageItem(),
            )
        }
    }

    @Test
    fun `coordinate on one axis only is kept`() {
        val event = JournalRecord("2026-12-17T00:01:00", 0xFA, title = "Позиционирование", lat = 0f, lon = 37.6f)
            .toDeviceState().toHistoryEvent()

        assertEquals(GeoPoint(0f, 37.6f), event.location)
    }

    @Test
    fun `car snapshot takes every flag of the record`() {
        val all = "active alarm door_fl door_fr door_rl door_rr hood trunk ignition engine brake neutral lights " +
            "heater service prog"
        val car = JournalRecord("2026-12-17T00:01:00", 0x14, title = "", car = all).toDeviceState().toHistoryEvent().car

        assertEquals(carState(HistorySecurity.ACTIVE_ARMED, flag = true), car)

        val idle = JournalRecord("2026-12-17T00:01:00", 0x14, title = "").toDeviceState().toHistoryEvent().car
        assertEquals(carState(HistorySecurity.DISARMED, flag = false), idle)
    }

    private fun carState(security: HistorySecurity, flag: Boolean) = HistoryCarState(
        security = security,
        alarm = flag,
        doorFrontLeftOpen = flag,
        doorFrontRightOpen = flag,
        doorRearLeftOpen = flag,
        doorRearRightOpen = flag,
        hoodOpen = flag,
        trunkOpen = flag,
        ignitionOn = flag,
        engineRunning = flag,
        brakePressed = flag,
        neutral = flag,
        lightsOn = flag,
        heaterOn = flag,
        serviceMode = flag,
        programmingMode = flag,
    )
}
