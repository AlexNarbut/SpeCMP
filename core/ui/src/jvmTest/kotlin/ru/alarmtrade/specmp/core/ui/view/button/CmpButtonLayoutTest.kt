package ru.alarmtrade.specmp.core.ui.view.button

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons

@OptIn(ExperimentalTestApi::class)
class CmpButtonLayoutTest {

    @Test
    fun `content that fits keeps full padding`() {
        assertEquals(24, adaptivePadding(available = 200, content = 100, min = 12, full = 24))
    }

    @Test
    fun `tight content shrinks padding to what is left`() {
        assertEquals(17, adaptivePadding(available = 134, content = 100, min = 12, full = 24))
    }

    @Test
    fun `padding never goes below minimum`() {
        assertEquals(12, adaptivePadding(available = 100, content = 300, min = 12, full = 24))
    }

    @Test
    fun `unbounded width keeps full padding`() {
        assertEquals(24, adaptivePadding(available = Int.MAX_VALUE, content = 300, min = 12, full = 24))
    }

    @Test
    fun `minimum above full padding falls back to full`() {
        assertEquals(8, adaptivePadding(available = 50, content = 300, min = 12, full = 8))
    }

    @Test
    fun `wide button keeps full padding and icon`() {
        val (button, label) = bounds(width = null, text = SHORT)
        assertEquals(FULL_PADDING + ICON_AND_GAP, label.left - button.left)
    }

    @Test
    fun `narrow button with long label hides icon and uses minimal padding`() {
        val (button, label) = bounds(width = NARROW, text = LONG)
        assertEquals(MIN_PADDING, label.left - button.left)
        assertEquals(NARROW - MIN_PADDING * 2, label.width)
    }

    @Test
    fun `narrow button with short label keeps icon`() {
        val (button, label) = bounds(width = NARROW, text = SHORT)
        assertTrue(label.left - button.left >= MIN_PADDING + ICON_AND_GAP)
    }

    @Test
    fun `compact padding is always eight`() {
        assertEquals(8.dp to 8.dp, buttonPaddingRange(sizePadding = 20.dp, compact = true))
        assertEquals(20.dp to 12.dp, buttonPaddingRange(sizePadding = 20.dp, compact = false))
    }

    @Test
    fun `compact button keeps eight on the sides`() {
        val (button, label) = bounds(width = null, text = LONG, compact = true, icon = null)
        assertEquals(COMPACT_PADDING, label.left - button.left)
    }

    @Test
    fun `compact two-line label wraps at style size and is not cut`() {
        val layouts = mutableListOf<TextLayoutResult>()
        runComposeUiTest {
            setContent {
                CmpButton(
                    text = TWO_WORDS,
                    onClick = {},
                    type = CmpButtonType.Tertiary,
                    size = CmpButtonSize.S,
                    fullWidth = true,
                    maxLines = 2,
                    uppercase = false,
                    compactPadding = true,
                    modifier = Modifier.width(COLUMN),
                )
            }
            val node = onNodeWithText(TWO_WORDS, useUnmergedTree = true).fetchSemanticsNode()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        }
        val layout = layouts.single()
        assertEquals(2, layout.lineCount)
        assertFalse(layout.isLineEllipsized(layout.lineCount - 1))
        assertEquals(HEADLINE3_SIZE, layout.layoutInput.style.fontSize)
    }

    @Test
    fun `icon button is a square of the size height`() {
        val sides = CmpButtonSize.entries.associateWith { size ->
            lateinit var bounds: DpRect
            runComposeUiTest {
                setContent { IconButton(size = size) }
                bounds = onNodeWithContentDescription(ICON_LABEL).getUnclippedBoundsInRoot()
            }
            bounds.width to bounds.height
        }
        assertEquals(
            mapOf(
                CmpButtonSize.S to (48.dp to 48.dp),
                CmpButtonSize.M to (52.dp to 52.dp),
                CmpButtonSize.L to (52.dp to 52.dp),
                CmpButtonSize.XL to (56.dp to 56.dp),
            ),
            sides,
        )
    }

    @Test
    fun `icon button is a labelled button that clicks`() {
        var clicks = 0
        runComposeUiTest {
            setContent { IconButton(onClick = { clicks++ }) }
            onNodeWithContentDescription(ICON_LABEL)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assertIsEnabled()
                .performClick()
        }
        assertEquals(1, clicks)
    }

    @Test
    fun `disabled or loading icon button does not click`() {
        var clicks = 0
        runComposeUiTest {
            var loading by mutableStateOf(false)
            var enabled by mutableStateOf(false)
            setContent { IconButton(enabled = enabled, loading = loading, onClick = { clicks++ }) }
            onNodeWithContentDescription(ICON_LABEL).assertIsNotEnabled().performClick()
            enabled = true
            loading = true
            onNodeWithContentDescription(ICON_LABEL).assertIsNotEnabled().performClick()
        }
        assertEquals(0, clicks)
    }

    @Test
    fun `long press shows the label as a tooltip and does not click`() {
        var clicks = 0
        runComposeUiTest {
            setContent { IconButton(onClick = { clicks++ }) }
            onNodeWithContentDescription(ICON_LABEL).performTouchInput { longClick() }
            waitForIdle()
            onNodeWithText(ICON_LABEL).assertExists()
        }
        assertEquals(0, clicks)
    }

    @Composable
    private fun IconButton(
        size: CmpButtonSize = CmpButtonSize.M,
        enabled: Boolean = true,
        loading: Boolean = false,
        onClick: () -> Unit = {},
    ) {
        CmpButton(
            icon = CmpIcons.Upload,
            contentDescription = ICON_LABEL,
            onClick = onClick,
            type = CmpButtonType.Secondary,
            size = size,
            enabled = enabled,
            loading = loading,
        )
    }

    private fun bounds(
        width: Dp?,
        text: String,
        compact: Boolean = false,
        icon: CmpIcons? = CmpIcons.Download,
    ): Pair<DpRect, DpRect> {
        lateinit var result: Pair<DpRect, DpRect>
        runComposeUiTest {
            setContent {
                CmpButton(
                    text = text,
                    onClick = {},
                    type = CmpButtonType.Secondary,
                    icon = icon,
                    compactPadding = compact,
                    modifier = Modifier.testTag(BUTTON).then(width?.let { Modifier.width(it) } ?: Modifier),
                )
            }
            result = onNodeWithTag(BUTTON).getUnclippedBoundsInRoot() to
                onNodeWithText(text.uppercase(), useUnmergedTree = true).getUnclippedBoundsInRoot()
        }
        return result
    }

    private companion object {
        const val BUTTON = "button"
        const val SHORT = "Ок"
        const val LONG = "Экспортировать"
        val NARROW = 125.dp
        val FULL_PADDING = 24.dp
        val MIN_PADDING = 12.dp
        val ICON_AND_GAP = 32.dp
        val COMPACT_PADDING = 8.dp
        val COLUMN = 96.dp
        const val TWO_WORDS = "Все команды"
        val HEADLINE3_SIZE = 16.sp
        const val ICON_LABEL = "Записать в блок"
    }
}
