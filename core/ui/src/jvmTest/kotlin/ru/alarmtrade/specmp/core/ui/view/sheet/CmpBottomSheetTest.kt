package ru.alarmtrade.specmp.core.ui.view.sheet

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox

@OptIn(ExperimentalTestApi::class)
class CmpBottomSheetTest {

    private var visible by mutableStateOf(true)
    private var shown by mutableStateOf(true)
    private var hidden = 0
    private var dismissed = 0

    private fun ComposeUiTest.show() {
        setContent {
            AppTheme(onThemeChange = {}) {
                if (shown) {
                    CmpBottomSheet(
                        onDismissRequest = { dismissed++ },
                        visible = visible,
                        onHide = {
                            hidden++
                            shown = false
                        },
                    ) { CmpBox(Modifier.size(200.dp).testTag(CONTENT)) {} }
                }
            }
        }
        waitForIdle()
    }

    @Test
    fun `hiding from code slides the sheet down and then reports`() = runComposeUiTest {
        show()
        val top = onNodeWithTag(CONTENT).getUnclippedBoundsInRoot().top
        mainClock.autoAdvance = false

        visible = false
        repeat(FRAMES) { mainClock.advanceTimeByFrame() }
        assertEquals(0, hidden)
        assertTrue(onNodeWithTag(CONTENT).getUnclippedBoundsInRoot().top > top)

        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(1, hidden)
        assertEquals(0, dismissed)
        onNodeWithTag(CONTENT).assertDoesNotExist()
    }

    @Test
    fun `a visible sheet reports nothing`() = runComposeUiTest {
        show()
        onNodeWithTag(CONTENT).assertExists()
        assertEquals(0, hidden)
        assertEquals(0, dismissed)
    }

    private companion object {
        const val CONTENT = "content"
        const val FRAMES = 4
    }
}
