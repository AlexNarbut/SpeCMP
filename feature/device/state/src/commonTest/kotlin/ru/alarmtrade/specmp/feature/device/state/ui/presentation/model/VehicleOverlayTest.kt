package ru.alarmtrade.specmp.feature.device.state.ui.presentation.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import ru.alarmtrade.specmp.feature.device.state.domain.model.Autostart
import ru.alarmtrade.specmp.feature.device.state.domain.model.CanInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.HandsFreeMode
import ru.alarmtrade.specmp.feature.device.state.domain.model.SirenMode
import ru.alarmtrade.specmp.feature.device.state.domain.model.TirePressure
import ru.alarmtrade.specmp.feature.device.state.ui.vehicle

class VehicleOverlayTest {

    private val quiet = vehicle().copy(siren = SirenMode.OFF, handsFree = HandsFreeMode.OFF)

    private fun engine(status: EngineStatus, autostart: Autostart) = EngineInfo(status, 80, 850, autostart)

    @Test
    fun engineRunningWithoutAutostartSpins() {
        val state = quiet.copy(engine = engine(EngineStatus.RUNNING, Autostart.Disabled))
        assertEquals(listOf(VehicleOverlay.ENGINE_RUNNING), state.overlays())
    }

    @Test
    fun autostartRunningSpins() {
        val state = quiet.copy(engine = engine(EngineStatus.RUNNING, Autostart.Running(300)))
        assertEquals(listOf(VehicleOverlay.ENGINE_RUNNING), state.overlays())
    }

    @Test
    fun stoppedOrReadyEngineDoesNotSpin() {
        assertEquals(emptyList(), quiet.copy(engine = engine(EngineStatus.STOPPED, Autostart.Enabled)).overlays())
        assertEquals(emptyList(), quiet.copy(engine = engine(EngineStatus.READY, Autostart.Disabled)).overlays())
    }

    @Test
    fun sirenModesMapToLayers() {
        assertEquals(listOf(VehicleOverlay.SIREN_SIGNALS), quiet.copy(siren = SirenMode.SIGNALS).overlays())
        assertEquals(listOf(VehicleOverlay.SIREN_WARNINGS), quiet.copy(siren = SirenMode.WARNINGS).overlays())
    }

    @Test
    fun handsFreeModesMapToLayers() {
        assertEquals(
            listOf(VehicleOverlay.HANDS_FREE_ARMING),
            quiet.copy(handsFree = HandsFreeMode.ARMING).overlays(),
        )
        assertEquals(
            listOf(VehicleOverlay.HANDS_FREE_DISARMING),
            quiet.copy(handsFree = HandsFreeMode.DISARMING).overlays(),
        )
        assertEquals(listOf(VehicleOverlay.HANDS_FREE_BOTH), quiet.copy(handsFree = HandsFreeMode.BOTH).overlays())
    }

    @Test
    fun wheelPressureOnlyWithData() {
        assertNull(quiet.wheelPressure)
        val noTires = CanInfo(84_210, null, null, washerLow = false, windowsOpen = emptySet(), tires = null)
        assertNull(quiet.copy(can = noTires).wheelPressure)
        val tires = TirePressure(2.3f, 2.3f, 2.2f, 2.4f, null)
        assertEquals(tires, quiet.copy(can = noTires.copy(tires = tires)).wheelPressure)
    }
}
