package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model

import kotlin.math.abs
import kotlin.math.roundToLong
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.GeoPoint

private const val COORDINATE_DIGITS = 6
private const val VOLTAGE_DIGITS = 1
private const val MINUS = '\u2212'
private const val DECIMAL_BASE = 10L

/** Время по часам блока как есть: `HH:mm:ss`. */
internal fun timeText(time: LocalDateTime): String =
    listOf(time.hour, time.minute, time.second).joinToString(":") { it.toString().padStart(2, '0') }

internal fun coordinatesText(point: GeoPoint): String =
    "${fixed(point.latitude.toDouble(), COORDINATE_DIGITS)}, ${fixed(point.longitude.toDouble(), COORDINATE_DIGITS)}"

internal fun yandexMapsUrl(point: GeoPoint): String {
    val lat = fixed(point.latitude.toDouble(), COORDINATE_DIGITS)
    val lon = fixed(point.longitude.toDouble(), COORDINATE_DIGITS)
    return "https://yandex.ru/maps/?pt=$lon,$lat&z=17&l=map"
}

internal fun voltageText(volts: Float): String = fixed(volts.toDouble(), VOLTAGE_DIGITS)

/** Температура со знаком, минус — типографский: «+14», «−4», «0». */
internal fun temperatureText(degrees: Int): String = when {
    degrees > 0 -> "+$degrees"
    degrees < 0 -> "$MINUS${abs(degrees)}"
    else -> "0"
}

private fun fixed(value: Double, digits: Int): String {
    var scale = 1L
    repeat(digits) { scale *= DECIMAL_BASE }
    val scaled = (abs(value) * scale).roundToLong()
    val sign = if (value < 0 && scaled != 0L) "-" else ""
    val fraction = (scaled % scale).toString().padStart(digits, '0')
    return "$sign${scaled / scale}.$fraction"
}
