package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.GeoPoint
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryAlarmCause
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryCarState
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEvent
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEventKind
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryMetrics
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistorySecurity
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleDoor
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleLock
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehiclePart
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleTone

class EventPresentationTest {

    private val closedCar = HistoryCarState(
        security = HistorySecurity.ARMED,
        alarm = false,
        doorFrontLeftOpen = false,
        doorFrontRightOpen = false,
        doorRearLeftOpen = false,
        doorRearRightOpen = false,
        hoodOpen = false,
        trunkOpen = false,
        ignitionOn = false,
        engineRunning = false,
        brakePressed = false,
        neutral = false,
        lightsOn = false,
        heaterOn = false,
        serviceMode = false,
        programmingMode = false,
    )

    private fun event(
        kind: HistoryEventKind = HistoryEventKind.ALARM,
        subtitle: String? = "Открыта левая передняя дверь",
        cause: HistoryAlarmCause? = null,
        car: HistoryCarState = closedCar,
    ) = HistoryEvent(
        time = LocalDateTime(2026, 12, 17, 3, 47, 31),
        kind = kind,
        title = "Тревога",
        subtitle = subtitle,
        alarmCause = cause,
        location = null,
        metrics = HistoryMetrics(null, null, null, null, null),
        car = car,
    )

    @Test
    fun `alarm cause door is red, other open door is accent`() {
        val scheme = event(
            cause = HistoryAlarmCause.DOOR_FRONT_LEFT,
            car = closedCar.copy(alarm = true, doorFrontLeftOpen = true, doorRearRightOpen = true),
        ).vehicleScheme()

        assertEquals(VehicleTone.ALARM, scheme.doors[VehicleDoor.FRONT_LEFT])
        assertEquals(VehicleTone.ACTIVE, scheme.doors[VehicleDoor.REAR_RIGHT])
        assertEquals(VehicleLock.ALARM, scheme.lock)
    }

    @Test
    fun `warning zone alarm is drawn red`() {
        val scheme = event(cause = HistoryAlarmCause.SHOCK_WARNING).vehicleScheme()

        assertEquals(VehicleTone.ALARM, scheme.parts[VehiclePart.SHOCK_WARNING])
    }

    @Test
    fun `service and programming modes override the lock`() {
        assertEquals(VehicleLock.SERVICE, event(car = closedCar.copy(serviceMode = true)).vehicleScheme().lock)
        assertEquals(
            VehicleLock.PROGRAM,
            event(car = closedCar.copy(serviceMode = true, programmingMode = true)).vehicleScheme().lock,
        )
        assertEquals(
            VehicleLock.DISARMED,
            event(kind = HistoryEventKind.DISARMING, car = closedCar.copy(security = HistorySecurity.DISARMED))
                .vehicleScheme().lock,
        )
    }

    @Test
    fun `alarm facts name the reason and do not repeat the cause opening`() {
        val facts = event(
            cause = HistoryAlarmCause.DOOR_FRONT_LEFT,
            car = closedCar.copy(alarm = true, doorFrontLeftOpen = true),
        ).carFacts()

        assertEquals(
            listOf(CarFact.Alarm("Открыта левая передняя дверь"), CarFact.Security(HistorySecurity.ARMED)),
            facts,
        )
    }

    @Test
    fun `closed car without alarm says all closed and lists modes`() {
        val facts = event(
            kind = HistoryEventKind.REMOTE_ENGINE_START,
            car = closedCar.copy(ignitionOn = true, engineRunning = true),
        ).carFacts()

        assertEquals(
            listOf(
                CarFact.Security(HistorySecurity.ARMED),
                CarFact.AllClosed,
                CarFact.Mode(CarMode.ENGINE_RUNNING),
                CarFact.Mode(CarMode.IGNITION_ON),
            ),
            facts,
        )
    }

    @Test
    fun `alarm without subtitle falls back to the title`() {
        val facts = event(kind = HistoryEventKind.ACTIVE_SECURITY_ALARM, subtitle = null).carFacts()

        assertEquals(CarFact.Alarm("Тревога"), facts.first())
    }

    @Test
    fun `icons follow the cause and unknown code`() {
        assertEquals(CmpIcons.HelpOutline, event(kind = HistoryEventKind.UNKNOWN).icon)
        assertTrue(event(cause = HistoryAlarmCause.DOOR_FRONT_LEFT).icon != event(cause = null).icon)
    }

    @Test
    fun `formats keep the unit values as sent`() {
        assertEquals("03:47:31", timeText(LocalDateTime(2026, 12, 17, 3, 47, 31)))
        assertEquals("55.751244, 37.618423", coordinatesText(GeoPoint(55.751244f, 37.618423f)))
        assertEquals("12.4", voltageText(12.4f))
        assertEquals("+18", temperatureText(18))
        assertEquals("\u22123", temperatureText(-3))
        assertEquals("0", temperatureText(0))
        assertEquals(
            "https://yandex.ru/maps/?pt=37.618423,55.751244&z=17&l=map",
            yandexMapsUrl(GeoPoint(55.751244f, 37.618423f)),
        )
    }

    @Test
    fun `metrics are not recorded when unit wrote only zeros`() {
        assertFalse(HistoryMetrics(null, 0, 0, 0, null).isRecorded)
        assertTrue(HistoryMetrics(null, 0, -1, 0, null).isRecorded)
    }
}
