package ru.alarmtrade.specmp.feature.communitymaps.presentation

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.PhotoDragState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents.dropTarget

class PhotoDragTest {

    private val order = listOf("a", "b", "c", "d")

    /** Сетка 2×2, плитка 100×80, промежуток 10. */
    private val bounds = mapOf(
        "a" to Rect(0f, 0f, 100f, 80f),
        "b" to Rect(110f, 0f, 210f, 80f),
        "c" to Rect(0f, 90f, 100f, 170f),
        "d" to Rect(110f, 90f, 210f, 170f),
    )

    @Test
    fun `target is the tile under the center of the dragged one`() {
        assertEquals(0, dropTarget(order, bounds, "a", Offset.Zero))
        assertEquals(1, dropTarget(order, bounds, "a", Offset(110f, 0f)))
        assertEquals(3, dropTarget(order, bounds, "a", Offset(100f, 85f)))
        assertEquals(0, dropTarget(order, bounds, "d", Offset(-150f, -120f)))
    }

    @Test
    fun `outside the tiles, in a gap or for an unknown tile there is no target`() {
        assertNull(dropTarget(order, bounds, "a", Offset(0f, 400f)))
        assertNull(dropTarget(order, bounds, "a", Offset(55f, 0f)))
        assertNull(dropTarget(order, bounds, "x", Offset.Zero))
        assertNull(dropTarget(order - "b", bounds, "a", Offset(110f, 0f)))
    }

    @Test
    fun `release reports the move once and resets the drag`() {
        val drag = PhotoDragState()
        bounds.forEach { (key, rect) -> drag.place(key, rect) }

        drag.start("b")
        drag.moveTo(Offset(-100f, 95f))
        assertEquals(2, drag.target(order))

        assertEquals("b" to 2, drag.finish(order))
        assertNull(drag.key)
        assertNull(drag.finish(order))
    }

    @Test
    fun `release outside the grid moves nothing`() {
        val drag = PhotoDragState()
        bounds.forEach { (key, rect) -> drag.place(key, rect) }

        drag.start("a")
        drag.moveTo(Offset(500f, 500f))

        assertNull(drag.finish(order))
        assertEquals(Offset.Zero, drag.offset)
    }
}
