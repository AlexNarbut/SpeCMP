package ru.alarmtrade.specmp.core.ui.view.progress

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Геометрия шкалы тахометра в поле [WIDTH]×[HEIGHT] (масштаб — снаружи): дуга [SWEEP]° от [START]° (лево-низ)
 * по часовой. Углы [angle] — математические (против часовой от оси X, ось Y вверх), [arcStart] — углы `drawArc`.
 */
internal object CmpTachometerGeometry {
    const val WIDTH = 320f
    const val HEIGHT = 262f
    const val SWEEP = 240f
    const val START = 210f
    const val RADIUS = 128f
    val center = Offset(160f, 150f)

    /** Доля шкалы 0…1: ниже нуля — ноль, выше [max] — упор в max. */
    fun fraction(value: Float, max: Float): Float = if (max <= 0f) 0f else (value / max).coerceIn(0f, 1f)

    fun angle(value: Float, max: Float): Float = START - SWEEP * fraction(value, max)

    fun point(value: Float, max: Float, radius: Float): Offset {
        val radians = angle(value, max) * PI.toFloat() / HALF_TURN
        return Offset(center.x + radius * cos(radians), center.y - radius * sin(radians))
    }

    fun arcStart(value: Float, max: Float): Float = -angle(value, max)

    fun arcSweep(from: Float, to: Float, max: Float): Float =
        (SWEEP * (fraction(to, max) - fraction(from, max))).coerceAtLeast(0f)

    /** Деления от 0 до [max] с шагом [minorStep]; крупные — кратные [majorStep], средние — [midStep]. */
    fun ticks(max: Int, majorStep: Int, midStep: Int, minorStep: Int): List<Tick> {
        if (minorStep <= 0 || max <= 0) return emptyList()
        return (0..max step minorStep).map { value ->
            val kind = when {
                majorStep > 0 && value % majorStep == 0 -> TickKind.Major
                midStep > 0 && value % midStep == 0 -> TickKind.Mid
                else -> TickKind.Minor
            }
            Tick(value, kind)
        }
    }

    fun labels(max: Int, majorStep: Int): List<Int> = if (majorStep <= 0 || max <= 0) {
        emptyList()
    } else {
        (0..max step majorStep).toList()
    }

    private const val HALF_TURN = 180f
}

internal enum class TickKind { Major, Mid, Minor }

internal data class Tick(val value: Int, val kind: TickKind)
