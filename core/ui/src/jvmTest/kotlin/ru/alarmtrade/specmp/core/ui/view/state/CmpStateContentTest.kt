package ru.alarmtrade.specmp.core.ui.view.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

@OptIn(ExperimentalTestApi::class)
class CmpStateContentTest {

    private var state by mutableStateOf(CmpStateKind.Loading)
    private val progressLine = hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)

    private fun androidx.compose.ui.test.ComposeUiTest.show() {
        mainClock.autoAdvance = false
        setContent {
            CmpStateContent(
                state = state,
                loading = { CmpText(LOADING, style = CmpTextStyle.Paragraph2) },
                error = { retrying -> CmpText(if (retrying) RETRYING else ERROR, style = CmpTextStyle.Paragraph2) },
                empty = { CmpText(EMPTY, style = CmpTextStyle.Paragraph2) },
            ) { CmpText(CONTENT, style = CmpTextStyle.Paragraph2) }
        }
    }

    @Test
    fun `fast load never shows loading`() = runComposeUiTest {
        show()
        mainClock.advanceTimeBy(DELAY - STEP)
        onNodeWithText(LOADING).assertDoesNotExist()
        state = CmpStateKind.Content
        mainClock.advanceTimeBy(SETTLE)
        onNodeWithText(LOADING).assertDoesNotExist()
        onNodeWithText(CONTENT).assertExists()
    }

    @Test
    fun `shown loading is held before content`() = runComposeUiTest {
        show()
        mainClock.advanceTimeBy(DELAY + STEP)
        onNodeWithText(LOADING).assertExists()
        state = CmpStateKind.Content
        mainClock.advanceTimeBy(HOLD / 2)
        onNodeWithText(LOADING).assertExists()
        onNodeWithText(CONTENT).assertDoesNotExist()
        mainClock.advanceTimeBy(HOLD + SETTLE)
        onNodeWithText(LOADING).assertDoesNotExist()
        onNodeWithText(CONTENT).assertExists()
    }

    @Test
    fun `retry keeps error with loading action, then content`() = runComposeUiTest {
        state = CmpStateKind.Error
        show()
        onNodeWithText(ERROR).assertExists()
        state = CmpStateKind.Loading
        mainClock.advanceTimeBy(DELAY + HOLD)
        onNodeWithText(RETRYING).assertExists()
        onNodeWithText(LOADING).assertDoesNotExist()
        state = CmpStateKind.Content
        mainClock.advanceTimeBy(SETTLE)
        onNodeWithText(CONTENT).assertExists()
        onNodeWithText(RETRYING).assertDoesNotExist()
    }

    @Test
    fun `failed retry returns to plain error`() = runComposeUiTest {
        state = CmpStateKind.Error
        show()
        state = CmpStateKind.Loading
        mainClock.advanceTimeBy(STEP)
        onNodeWithText(RETRYING).assertExists()
        state = CmpStateKind.Error
        mainClock.advanceTimeBy(STEP)
        onNodeWithText(ERROR).assertExists()
    }

    @Test
    fun `loading over shown content keeps content with progress line`() = runComposeUiTest {
        state = CmpStateKind.Content
        show()
        onNode(progressLine).assertDoesNotExist()
        state = CmpStateKind.Loading
        mainClock.advanceTimeBy(DELAY + HOLD + SETTLE)
        onNodeWithText(LOADING).assertDoesNotExist()
        onNodeWithText(CONTENT).assertExists()
        onNode(progressLine).assertExists()
        state = CmpStateKind.Content
        mainClock.advanceTimeBy(STEP)
        onNode(progressLine).assertDoesNotExist()
    }

    @Test
    fun `empty replaces content`() = runComposeUiTest {
        state = CmpStateKind.Content
        show()
        state = CmpStateKind.Empty
        mainClock.advanceTimeBy(SETTLE)
        onNodeWithText(EMPTY).assertExists()
        onNodeWithText(CONTENT).assertDoesNotExist()
    }

    private companion object {
        const val LOADING = "loading"
        const val CONTENT = "content"
        const val ERROR = "error"
        const val RETRYING = "retrying"
        const val EMPTY = "empty"
        const val STEP = 50L
        val DELAY = CmpMotion.STATE_DELAY_MS.toLong()
        val HOLD = CmpMotion.STATE_HOLD_MS.toLong()
        val SETTLE = CmpMotion.STATE_SWAP_MS.toLong() * 2
    }
}
