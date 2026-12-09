package ru.alarmtrade.specmp.feature.device.state.ui.presentation.model

import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.HandsFreeMode
import ru.alarmtrade.specmp.feature.device.state.domain.model.SirenMode
import ru.alarmtrade.specmp.feature.device.state.domain.model.TirePressure
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState

internal enum class VehicleOverlay {
    HEATER,
    ENGINE_RUNNING,
    SIREN_SIGNALS,
    SIREN_WARNINGS,
    HANDS_FREE_ARMING,
    HANDS_FREE_DISARMING,
    HANDS_FREE_BOTH,
}

internal fun VehicleState.overlays(): List<VehicleOverlay> = listOfNotNull(
    VehicleOverlay.HEATER.takeIf { heater?.on == true },
    VehicleOverlay.ENGINE_RUNNING.takeIf { engine.status == EngineStatus.RUNNING },
    when (siren) {
        SirenMode.SIGNALS -> VehicleOverlay.SIREN_SIGNALS
        SirenMode.WARNINGS -> VehicleOverlay.SIREN_WARNINGS
        SirenMode.OFF -> null
    },
    when (handsFree) {
        HandsFreeMode.ARMING -> VehicleOverlay.HANDS_FREE_ARMING
        HandsFreeMode.DISARMING -> VehicleOverlay.HANDS_FREE_DISARMING
        HandsFreeMode.BOTH -> VehicleOverlay.HANDS_FREE_BOTH
        HandsFreeMode.OFF -> null
    },
)

internal val VehicleState.wheelPressure: TirePressure? get() = can?.tires
