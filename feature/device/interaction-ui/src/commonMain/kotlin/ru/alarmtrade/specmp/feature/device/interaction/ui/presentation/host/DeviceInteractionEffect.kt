package ru.alarmtrade.specmp.feature.device.interaction.ui.presentation.host

sealed interface DeviceInteractionEffect {
    data class Exit(val target: DeviceExitTarget) : DeviceInteractionEffect
}
