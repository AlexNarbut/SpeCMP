package ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater

enum class HeaterType { UNKNOWN, WEBASTO, EBERSPACHER }

enum class HeaterPhase { OFF, IGNITION, FLAME }

data class HeaterStatus(
    val type: HeaterType,
    val phase: HeaterPhase,
    val temperature: Int,
    val voltage: Float,
    val powerPercent: Int,
    val errors: List<Int>,
) {
    val isOn: Boolean get() = phase != HeaterPhase.OFF
}

enum class HeaterCommand { START, STOP, CLEAR_ERRORS }

enum class HeaterCommandReply { ACCEPTED, REJECTED }
