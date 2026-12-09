package ru.alarmtrade.specmp.core.ui.view.progress

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CmpTachometerGeometryTest {

    private val max = 6000f

    @Test
    fun `zero sits at the lower left and max at the lower right`() {
        assertEquals(210f, CmpTachometerGeometry.angle(0f, max))
        assertEquals(-30f, CmpTachometerGeometry.angle(max, max))
        assertEquals(90f, CmpTachometerGeometry.angle(max / 2, max))
    }

    @Test
    fun `value maps linearly to the angle`() {
        assertEquals(210f - 240f * 780f / 6000f, CmpTachometerGeometry.angle(780f, max), TOLERANCE)
        assertEquals(170f, CmpTachometerGeometry.angle(1000f, max), TOLERANCE)
    }

    @Test
    fun `value above max rests against max`() {
        assertEquals(-30f, CmpTachometerGeometry.angle(9000f, max))
        assertEquals(1f, CmpTachometerGeometry.fraction(7000f, max))
    }

    @Test
    fun `negative value rests against zero`() {
        assertEquals(210f, CmpTachometerGeometry.angle(-1f, max))
        assertEquals(0f, CmpTachometerGeometry.fraction(-500f, max))
    }

    @Test
    fun `zero max does not divide by zero`() {
        assertEquals(0f, CmpTachometerGeometry.fraction(100f, 0f))
    }

    @Test
    fun `points follow the screen axes`() {
        assertClose(Offset(160f, 22f), CmpTachometerGeometry.point(max / 2, max, 128f))
        val zero = CmpTachometerGeometry.point(0f, max, 128f)
        assertTrue(zero.x < 160f && zero.y > 150f, "0 — слева внизу: $zero")
        val top = CmpTachometerGeometry.point(max, max, 128f)
        assertTrue(top.x > 160f && top.y > 150f, "max — справа внизу: $top")
    }

    @Test
    fun `arc runs clockwise from the start value`() {
        assertEquals(150f, (CmpTachometerGeometry.arcStart(0f, max) + 360f) % 360f, TOLERANCE)
        assertEquals(240f, CmpTachometerGeometry.arcSweep(0f, max, max), TOLERANCE)
        assertEquals(40f, CmpTachometerGeometry.arcSweep(5000f, max, max), TOLERANCE)
        assertEquals(16f, CmpTachometerGeometry.arcSweep(600f, 1000f, max), TOLERANCE)
    }

    @Test
    fun `arc is clamped and never negative`() {
        assertEquals(240f, CmpTachometerGeometry.arcSweep(-100f, 8000f, max), TOLERANCE)
        assertEquals(0f, CmpTachometerGeometry.arcSweep(1000f, 600f, max))
    }

    @Test
    fun `ticks every minor step, mid and major by their multiples`() {
        val ticks = CmpTachometerGeometry.ticks(6000, 1000, 500, 200)
        assertEquals(31, ticks.size)
        assertEquals(7, ticks.count { it.kind == TickKind.Major })
        assertEquals(TickKind.Mid, CmpTachometerGeometry.ticks(6000, 1000, 500, 100).first { it.value == 1500 }.kind)
        assertEquals(TickKind.Minor, ticks.first { it.value == 200 }.kind)
        assertEquals(listOf(0, 1000, 2000, 3000, 4000, 5000, 6000), CmpTachometerGeometry.labels(6000, 1000))
    }

    @Test
    fun `degenerate steps give no ticks`() {
        assertTrue(CmpTachometerGeometry.ticks(6000, 1000, 500, 0).isEmpty())
        assertTrue(CmpTachometerGeometry.labels(6000, 0).isEmpty())
    }

    private fun assertClose(expected: Offset, actual: Offset) {
        assertTrue(
            abs(expected.x - actual.x) < TOLERANCE && abs(expected.y - actual.y) < TOLERANCE,
            "ожидали $expected, получили $actual",
        )
    }

    private companion object {
        const val TOLERANCE = 0.01f
    }
}
