package ru.alarmtrade.specmp.feature.communitymaps.presentation

import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.input.key.Key
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.ScreenShortcut
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.screenShortcut
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.section.SectionDetail
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.section.SectionDetailSaver
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.section.restoreDetail

class ScreenShortcutsTest {

    @Test
    fun `escape closes with or without modifiers`() {
        assertEquals(ScreenShortcut.CLOSE, screenShortcut(Key.Escape, ctrlOrMeta = false))
        assertEquals(ScreenShortcut.CLOSE, screenShortcut(Key.Escape, ctrlOrMeta = true))
    }

    @Test
    fun `ctrl or cmd with enter submits and with s saves`() {
        assertEquals(ScreenShortcut.SUBMIT, screenShortcut(Key.Enter, ctrlOrMeta = true))
        assertEquals(ScreenShortcut.SUBMIT, screenShortcut(Key.NumPadEnter, ctrlOrMeta = true))
        assertEquals(ScreenShortcut.SAVE, screenShortcut(Key.S, ctrlOrMeta = true))
    }

    @Test
    fun `plain enter, plain s and other keys are left to the fields`() {
        assertNull(screenShortcut(Key.Enter, ctrlOrMeta = false))
        assertNull(screenShortcut(Key.S, ctrlOrMeta = false))
        assertNull(screenShortcut(Key.A, ctrlOrMeta = true))
    }

    @Test
    fun `opened detail survives saving the state`() {
        listOf(SectionDetail.Map(5), SectionDetail.Request(1287), SectionDetail.NewRequest(3), null).forEach { detail ->
            val saved = with(SectionDetailSaver) { SaverScope { true }.save(detail) }
            assertEquals(detail, restoreDetail(saved.orEmpty()))
        }
        assertNull(restoreDetail("map:x"))
        assertNull(restoreDetail("other:1"))
    }
}
