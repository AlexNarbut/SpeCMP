package ru.alarmtrade.specmp.core.ui.view.state

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox

@OptIn(ExperimentalTestApi::class)
class CmpStatePlaqueActionTest {

    @Test
    fun `plaque action modifier tags the button`() = runComposeUiTest {
        var clicks = 0
        setContent {
            AppTheme(onThemeChange = {}) {
                CmpStatePlaque(
                    scene = CmpStateScene.ErrorRemote,
                    onAction = { clicks++ },
                    modifier = Modifier.testTag(PLAQUE),
                    actionModifier = Modifier.testTag(ACTION),
                )
            }
        }
        onNodeWithTag(ACTION).assertHasClickAction().performClick()
        assertEquals(1, clicks)
        assertFalse(SemanticsActions.OnClick in onNodeWithTag(PLAQUE).fetchSemanticsNode().config)
    }

    @Test
    fun `row action modifier tags the button`() = runComposeUiTest {
        var clicks = 0
        setContent {
            AppTheme(onThemeChange = {}) {
                CmpStatePlaqueRow(
                    scene = CmpStateScene.ErrorRemote,
                    icon = CmpIcons.AlertCircle,
                    onAction = { clicks++ },
                    actionModifier = Modifier.testTag(ACTION),
                )
            }
        }
        onNodeWithTag(ACTION).assertHasClickAction().performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `no action means no tagged button`() = runComposeUiTest {
        setContent {
            AppTheme(onThemeChange = {}) {
                CmpStatePlaque(
                    scene = CmpStateScene.Empty,
                    onAction = null,
                    actionModifier = Modifier.testTag(ACTION),
                )
            }
        }
        onNodeWithTag(ACTION).assertDoesNotExist()
    }

    @Test
    fun `state area centers short content vertically`() = runComposeUiTest {
        setContent {
            AppTheme(onThemeChange = {}) {
                CmpBox(Modifier.width(AREA_WIDTH.dp).height(AREA_HEIGHT.dp)) {
                    CmpStateArea {
                        CmpBox(Modifier.testTag(PLAQUE).width(BLOCK.dp).height(BLOCK.dp))
                    }
                }
            }
        }
        val bounds = onNodeWithTag(PLAQUE).getBoundsInRoot()
        assertEquals(((AREA_HEIGHT - BLOCK) / 2).toFloat(), bounds.top.value, TOLERANCE)
        assertEquals(((AREA_WIDTH - BLOCK) / 2).toFloat(), bounds.left.value, TOLERANCE)
    }

    @Test
    fun `state area scrolls tall content from the top`() = runComposeUiTest {
        setContent {
            AppTheme(onThemeChange = {}) {
                CmpBox(Modifier.width(AREA_WIDTH.dp).height(AREA_HEIGHT.dp)) {
                    CmpStateArea {
                        CmpBox(Modifier.testTag(PLAQUE).width(BLOCK.dp).height((AREA_HEIGHT * 2).dp))
                    }
                }
            }
        }
        val bounds = onNodeWithTag(PLAQUE).getBoundsInRoot()
        assertEquals(PADDING, bounds.top.value, TOLERANCE)
    }

    @Test
    fun `plaque drops the picture when the area is short`() = runComposeUiTest {
        setContent { AreaPlaque(SHORT_AREA_HEIGHT) }
        val plaque = onNodeWithTag(PLAQUE).getBoundsInRoot()
        val action = onNodeWithTag(ACTION).getBoundsInRoot()
        assertTrue(
            (plaque.bottom - plaque.top).value < SHORT_AREA_HEIGHT,
            "plaque ${plaque.bottom - plaque.top} must fit $SHORT_AREA_HEIGHT",
        )
        assertTrue(action.bottom.value <= SHORT_AREA_HEIGHT, "action ${action.bottom} below the fold")
    }

    @Test
    fun `plaque keeps the picture when the area is tall`() = runComposeUiTest {
        var height by mutableIntStateOf(SHORT_AREA_HEIGHT)
        setContent { AreaPlaque(height) }
        val short = onNodeWithTag(PLAQUE).getBoundsInRoot().let { (it.bottom - it.top).value }
        height = AREA_HEIGHT
        waitForIdle()
        val tall = onNodeWithTag(PLAQUE).getBoundsInRoot().let { (it.bottom - it.top).value }
        assertTrue(tall - short >= ART_HEIGHT, "tall $tall vs short $short: picture missing")
    }

    @Test
    fun `plaque placed directly drops the picture in a short box`() = runComposeUiTest {
        setContent {
            AppTheme(onThemeChange = {}) {
                CmpBox(Modifier.width(AREA_WIDTH.dp).height(SHORT_AREA_HEIGHT.dp)) {
                    CmpStatePlaque(
                        scene = CmpStateScene.ErrorRemote,
                        onAction = {},
                        modifier = Modifier.testTag(PLAQUE),
                        actionModifier = Modifier.testTag(ACTION),
                    )
                }
            }
        }
        assertTrue(onNodeWithTag(ACTION).getBoundsInRoot().bottom.value <= SHORT_AREA_HEIGHT)
    }

    @Composable
    private fun AreaPlaque(height: Int) {
        AppTheme(onThemeChange = {}) {
            CmpBox(Modifier.width(AREA_WIDTH.dp).height(height.dp)) {
                CmpStateArea {
                    CmpStatePlaque(
                        scene = CmpStateScene.ErrorRemote,
                        onAction = {},
                        modifier = Modifier.testTag(PLAQUE),
                        actionModifier = Modifier.testTag(ACTION),
                    )
                }
            }
        }
    }

    private companion object {
        const val SHORT_AREA_HEIGHT = 330
        const val ART_HEIGHT = 126f
        const val PLAQUE = "plaque"
        const val ACTION = "action"
        const val AREA_WIDTH = 360
        const val AREA_HEIGHT = 600
        const val BLOCK = 100
        const val PADDING = 16f
        const val TOLERANCE = 1f
    }
}
