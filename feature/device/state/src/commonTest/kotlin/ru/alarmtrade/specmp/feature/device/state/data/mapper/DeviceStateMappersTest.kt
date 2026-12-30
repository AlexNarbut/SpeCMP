package ru.alarmtrade.specmp.feature.device.state.data.mapper

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import ru.alarmtrade.common.core.types.Coordinates
import ru.alarmtrade.devices.domain.alarmDevice.event.DeviceMainEventType
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.AlarmZoneStatus
import ru.alarmtrade.devices.domain.alarmDevice.state.status.CanState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.CarState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.DeviceSimInfo
import ru.alarmtrade.devices.domain.alarmDevice.state.status.EngineStatus as SdkEngineStatus
import ru.alarmtrade.devices.domain.alarmDevice.state.status.EvState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.GsmSim
import ru.alarmtrade.devices.domain.alarmDevice.state.status.HandsFreeStatus
import ru.alarmtrade.devices.domain.alarmDevice.state.status.HeaterState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.HeaterType
import ru.alarmtrade.devices.domain.alarmDevice.state.status.SensorStatus
import ru.alarmtrade.devices.domain.alarmDevice.state.status.ServiceZoneStatus
import ru.alarmtrade.devices.domain.alarmDevice.state.status.SirenSignalStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.Autostart
import ru.alarmtrade.specmp.feature.device.state.domain.model.DeviceEventKind
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.EvCharging
import ru.alarmtrade.specmp.feature.device.state.domain.model.EvInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.HandsFreeMode
import ru.alarmtrade.specmp.feature.device.state.domain.model.SirenMode
import ru.alarmtrade.specmp.feature.device.state.domain.model.TirePressure
import ru.alarmtrade.specmp.feature.device.state.domain.model.ZoneValue

class DeviceStateMappersTest {

    @Test
    fun `empty sdk snapshot is skipped`() {
        assertNull(DeviceState.Empty.toVehicleState())
        assertNull(DeviceState.getDefault(77).toVehicleState())
    }

    @Test
    fun `valid snapshot is mapped`() {
        val state = DeviceState.getDefault(77).copy(isValid = true).toVehicleState()
        assertNotNull(state)
        assertEquals(ZoneValue.OFF, state.zones.values.distinct().single())
    }

    @Test
    fun `gsm sims map to the link`() {
        val base = DeviceState.getDefault(77).copy(isValid = true)
        val gsm = base.alarmDeviceState.gsm.copy(
            gsmStatus = ServiceZoneStatus.ON,
            gsmLevel = 2,
            simInfo = DeviceSimInfo(List(2) { GsmSim("", "", "") }, currentSim = 1),
        )
        val link = assertNotNull(
            base.copy(alarmDeviceState = base.alarmDeviceState.copy(gsm = gsm)).toVehicleState(),
        ).link

        assertEquals(2, link.simCount)
        assertEquals(1, link.activeSim)
        assertEquals(true, link.gsmOn)

        val off = base.copy(
            alarmDeviceState = base.alarmDeviceState.copy(gsm = gsm.copy(gsmStatus = ServiceZoneStatus.OFF)),
        )
        assertEquals(false, assertNotNull(off.toVehicleState()).link.gsmOn)
    }

    @Test
    fun `alarm zone statuses map to zone values`() {
        assertEquals(ZoneValue.ON, AlarmZoneStatus.OPEN.toZone())
        assertEquals(ZoneValue.OFF, AlarmZoneStatus.CLOSE.toZone())
        assertEquals(ZoneValue.ALARM, AlarmZoneStatus.ALARM.toZone())
    }

    @Test
    fun `shock sensor maps five states, disabled is normal`() {
        assertEquals(ZoneValue.OFF, SensorStatus.DISABLED.toZone())
        assertEquals(ZoneValue.MAIN, SensorStatus.ALARM_TRIGGERED.toZone())
        assertEquals(ZoneValue.MAIN_OFF, SensorStatus.ALARM_ZONE_OFF.toZone())
        assertEquals(ZoneValue.WARNING, SensorStatus.WARNING_TRIGGERED.toZone())
        assertEquals(ZoneValue.WARNING_OFF, SensorStatus.WARNING_ZONE_OFF.toZone())
    }

    @Test
    fun `groups without data are hidden`() {
        val car = CarState.Empty
        assertNull(car.canState.toCan())
        assertNull(HeaterState.Undef.toHeater())
    }

    @Test
    fun `can group appears with mileage`() {
        val can = CarState.Empty.canState.copy(totalMileage = 84_210, isFrontLeftWindowOpen = true).toCan()
        assertNotNull(can)
        assertEquals(84_210L, can.mileageKm)
        assertEquals(1, can.windowsOpen.size)
        assertNull(can.tires)
    }

    @Test
    fun `undefined can state is hidden`() {
        assertNull(CanState.Undef.toCan())
    }

    @Test
    fun `ev group is shown even when the block sent nothing`() {
        val ev = assertNotNull(DeviceState.getDefault(77).copy(isValid = true).toVehicleState()).ev
        assertEquals(EvInfo(EvCharging.NONE, false, 0f, 0f, 0, 0), ev)
    }

    @Test
    fun `ev values are mapped with tenths`() {
        val ev = EvState(EvState.ChargingState.SLOW_CHARGING, 96.5f, 78.4f, -7, 312).toEv(SdkEngineStatus.READY)
        assertEquals(EvInfo(EvCharging.SLOW, true, 78.4f, 96.5f, -7, 312), ev)
    }

    @Test
    fun `ready is kept while the engine is running`() {
        assertEquals(true, EvState.Undef.toEv(SdkEngineStatus.READY_AND_START).ready)
        assertEquals(false, EvState.Undef.toEv(SdkEngineStatus.START).ready)
    }

    @Test
    fun `heater appears when it reports anything`() {
        val heater = HeaterState.Undef.copy(
            heaterType = HeaterType.WEBASTO,
            heaterStatus = ServiceZoneStatus.OPEN,
        ).toHeater()
        assertNotNull(heater)
        assertEquals(true, heater.on)
    }

    @Test
    fun `main events map, the rest are hidden`() {
        assertEquals(DeviceEventKind.ARMING, DeviceMainEventType.ARMING.toEventKind())
        assertEquals(DeviceEventKind.TRUNK_OPEN, DeviceMainEventType.TRUNK_OPENING.toEventKind())
        assertNull(DeviceMainEventType.POTHOLE_ON_ROAD.toEventKind())
    }

    private val valid = DeviceState.getDefault(77).copy(isValid = true)

    @Test
    fun `engine started by key is running without autostart`() {
        listOf(SdkEngineStatus.START, SdkEngineStatus.READY_AND_START).forEach { status ->
            val car = valid.carState.copy(engineState = valid.carState.engineState.copy(engineStatus = status))
            val engine = assertNotNull(valid.copy(carState = car).toVehicleState()).engine
            assertEquals(EngineStatus.RUNNING, engine.status)
            assertEquals(Autostart.Disabled, engine.autostart)
        }
    }

    @Test
    fun `siren and hands-free statuses map`() {
        val device = valid.alarmDeviceState.copy(
            sirenSignalStatus = SirenSignalStatus.ONLY_WARNING_SIGNALS,
            handsFreeStatus = HandsFreeStatus.ONLY_DISARMING,
        )
        val state = assertNotNull(valid.copy(alarmDeviceState = device).toVehicleState())
        assertEquals(SirenMode.WARNINGS, state.siren)
        assertEquals(HandsFreeMode.DISARMING, state.handsFree)
    }

    @Test
    fun `speed is shown without gps fix`() {
        val gps = valid.alarmDeviceState.gps.copy(coordinates = Coordinates(0f, 0f), speed = 57f)
        val state =
            assertNotNull(valid.copy(alarmDeviceState = valid.alarmDeviceState.copy(gps = gps)).toVehicleState())
        assertEquals(57, state.speedKmh)
        assertEquals(false, state.link.gpsFix)
    }

    @Test
    fun `speed does not depend on gps fix`() {
        val gps = valid.alarmDeviceState.gps.copy(coordinates = Coordinates(55.7f, 37.6f), speed = 12f)
        val state =
            assertNotNull(valid.copy(alarmDeviceState = valid.alarmDeviceState.copy(gps = gps)).toVehicleState())
        assertEquals(12, state.speedKmh)
        assertEquals(true, state.link.gpsFix)
    }

    @Test
    fun `standing car reports zero speed`() {
        assertEquals(0, assertNotNull(valid.toVehicleState()).speedKmh)
    }

    @Test
    fun `tire pressure appears when any wheel reports it`() {
        val can = CanState.Undef.copy(
            frontLeftTpms = 2.3f,
            frontRightTpms = 2.2f,
            rearLeftTpms = 0f,
            rearRightTpms = 2.4f,
        )
            .toCan()
        assertEquals(TirePressure(2.3f, 2.2f, 0f, 2.4f, null), assertNotNull(can).tires)
    }
}
