package ru.alarmtrade.specmp.core.ui.view.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

@OptIn(ExperimentalTestApi::class)
class CmpStateContentLceTest {

    private var state by mutableStateOf<LCEState<List<String>, String>>(LCEState.None)
    private val progressLine = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

    private fun ComposeUiTest.show(showUpdating: Boolean = true) {
        mainClock.autoAdvance = false
        setContent {
            CmpStateContent(
                state = state,
                isEmpty = { it.isEmpty() },
                showUpdating = showUpdating,
                loading = { CmpText(LOADING, style = CmpTextStyle.Paragraph2) },
                error = { error, retrying ->
                    CmpText(if (retrying) "$error retrying" else error, style = CmpTextStyle.Paragraph2)
                },
                empty = { CmpText(EMPTY, style = CmpTextStyle.Paragraph2) },
            ) { items -> CmpText(items.joinToString(), style = CmpTextStyle.Paragraph2) }
        }
    }

    @Test
    fun `none and loading show delayed loading`() = runComposeUiTest {
        show()
        mainClock.advanceTimeBy(DELAY - STEP)
        onNodeWithText(LOADING).assertDoesNotExist()
        state = LCEState.Loading
        mainClock.advanceTimeBy(DELAY + STEP)
        onNodeWithText(LOADING).assertExists()
    }

    @Test
    fun `content shows data and empty list shows empty slot`() = runComposeUiTest {
        state = LCEState.Content(listOf("a", "b"))
        show()
        onNodeWithText("a, b").assertExists()
        state = LCEState.Content(emptyList())
        mainClock.advanceTimeBy(SETTLE)
        onNodeWithText(EMPTY).assertExists()
        onNodeWithText("a, b").assertDoesNotExist()
    }

    @Test
    fun `updating content shows progress line over data`() = runComposeUiTest {
        state = LCEState.Content(listOf("a"), isUpdating = true)
        show()
        onNodeWithText("a").assertExists()
        onNode(progressLine).assertExists()
        state = LCEState.Content(listOf("a", "b"))
        mainClock.advanceTimeBy(STEP)
        onNodeWithText("a, b").assertExists()
        onNode(progressLine).assertDoesNotExist()
    }

    @Test
    fun `updating content without progress line when screen shows update itself`() = runComposeUiTest {
        state = LCEState.Content(listOf("a"), isUpdating = true)
        show(showUpdating = false)
        onNodeWithText("a").assertExists()
        onNode(progressLine).assertDoesNotExist()
    }

    @Test
    fun `retry from error keeps feature error with retrying flag`() = runComposeUiTest {
        state = LCEState.Error("offline")
        show()
        onNodeWithText("offline").assertExists()
        state = LCEState.Loading
        mainClock.advanceTimeBy(DELAY + HOLD)
        onNodeWithText("offline retrying").assertExists()
        onNodeWithText(LOADING).assertDoesNotExist()
        state = LCEState.Content(listOf("a"))
        mainClock.advanceTimeBy(SETTLE)
        onNodeWithText("a").assertExists()
    }

    private companion object {
        const val LOADING = "loading"
        const val EMPTY = "empty"
        const val STEP = 50L
        val DELAY = CmpMotion.STATE_DELAY_MS.toLong()
        val HOLD = CmpMotion.STATE_HOLD_MS.toLong()
        val SETTLE = CmpMotion.STATE_SWAP_MS.toLong() * 2
    }
}
