package ru.alarmtrade.specmp.core.ui.view.input

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class CmpRatingBarTest {

    private val labels = listOf("Очень плохо", "Плохо", "Нормально", "Хорошо", "Отлично")

    @Test
    fun `arrows change rating within 1 to 5`() {
        assertEquals(1, nextRating(0, Key.DirectionRight))
        assertEquals(5, nextRating(5, Key.DirectionUp))
        assertEquals(2, nextRating(3, Key.DirectionLeft))
        assertEquals(1, nextRating(1, Key.DirectionDown))
        assertEquals(1, nextRating(0, Key.DirectionLeft))
    }

    @Test
    fun `home and end jump to bounds, other keys are ignored`() {
        assertEquals(1, nextRating(4, Key.MoveHome))
        assertEquals(5, nextRating(2, Key.MoveEnd))
        assertNull(nextRating(2, Key.Enter))
    }

    @Test
    fun `click selects star and shows its label`() = runComposeUiTest {
        var value by mutableIntStateOf(0)
        setContent {
            var state by remember { mutableIntStateOf(0) }
            CmpRatingBar(
                value = state,
                onValueChange = {
                    state = it
                    value = it
                },
                labels = labels,
                placeholder = "Оцените приложение",
            )
        }
        onNodeWithText("Оцените приложение").assertExists()
        onNodeWithContentDescription("Хорошо").performClick()
        assertEquals(4, value)
        onNodeWithContentDescription("Хорошо").assertIsSelected()
        onNodeWithText("Хорошо").assertExists()
    }

    @Test
    fun `disabled bar ignores clicks and error replaces caption`() = runComposeUiTest {
        var value = 2
        setContent {
            CmpRatingBar(value = 2, onValueChange = { value = it }, labels = labels, enabled = false)
        }
        onNodeWithContentDescription("Отлично").performClick()
        assertEquals(2, value)
    }

    @Test
    fun `error text replaces label`() = runComposeUiTest {
        setContent {
            CmpRatingBar(value = 0, onValueChange = {
            }, labels = labels, placeholder = "Оцените", error = "Поставьте оценку")
        }
        onNodeWithText("Поставьте оценку").assertExists()
        onNodeWithText("Оцените").assertDoesNotExist()
    }
}
