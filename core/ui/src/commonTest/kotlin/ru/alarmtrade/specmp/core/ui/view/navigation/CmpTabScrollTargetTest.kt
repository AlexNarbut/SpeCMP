package ru.alarmtrade.specmp.core.ui.view.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class CmpTabScrollTargetTest {

    @Test
    fun `first tab stays at start`() {
        assertEquals(0, cmpTabScrollTarget(tabStart = 0, tabWidth = 100, viewport = 300, maxScroll = 400))
    }

    @Test
    fun `middle tab is centered`() {
        assertEquals(200, cmpTabScrollTarget(tabStart = 300, tabWidth = 100, viewport = 300, maxScroll = 400))
    }

    @Test
    fun `last tab is pinned to end`() {
        assertEquals(400, cmpTabScrollTarget(tabStart = 600, tabWidth = 100, viewport = 300, maxScroll = 400))
    }

    @Test
    fun `everything fits - no scroll`() {
        assertEquals(0, cmpTabScrollTarget(tabStart = 200, tabWidth = 100, viewport = 300, maxScroll = 0))
    }

    @Test
    fun `tab wider than viewport aligns to its start`() {
        assertEquals(150, cmpTabScrollTarget(tabStart = 150, tabWidth = 400, viewport = 300, maxScroll = 500))
    }

    @Test
    fun `negative max scroll is treated as zero`() {
        assertEquals(0, cmpTabScrollTarget(tabStart = 50, tabWidth = 100, viewport = 300, maxScroll = -1))
    }
}
