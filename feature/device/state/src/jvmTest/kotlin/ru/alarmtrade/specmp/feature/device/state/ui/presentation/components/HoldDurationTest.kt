package ru.alarmtrade.specmp.feature.device.state.ui.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateActions
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateContent
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateDialog
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateState
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.commandsFor
import ru.alarmtrade.specmp.feature.device.state.ui.vehicle

@OptIn(ExperimentalTestApi::class)
class HoldDurationTest {

    private var fired = 0

    private fun ComposeUiTest.open(duration: HoldDuration, dialog: CheckStateDialog? = null) {
        val vehicle = vehicle()
        setContent {
            AppTheme(onThemeChange = {}) {
                Box(Modifier.size(412.dp, 760.dp)) {
                    CheckStateContent(
                        state = CheckStateState(
                            vehicle = vehicle,
                            commands = commandsFor(vehicle, fastMount = false),
                            dialog = dialog,
                            holdDuration = duration,
                        ),
                        actions = CheckStateActions(onCommand = { fired++ }, onConfirm = { fired++ }),
                    )
                }
            }
        }
        waitForIdle()
    }

    /** Сработало ли удержание длиной [millis]. */
    private fun ComposeUiTest.firesAfter(tag: String, millis: Long): Boolean {
        fired = 0
        mainClock.autoAdvance = false
        onNodeWithTag(tag).performTouchInput { down(center) }
        mainClock.advanceTimeBy(millis)
        onNodeWithTag(tag).performTouchInput { up() }
        mainClock.autoAdvance = true
        waitForIdle()
        return fired > 0
    }

    private fun check(tag: String, dialog: CheckStateDialog? = null) = HoldDuration.entries.forEach { duration ->
        runComposeUiTest {
            open(duration, dialog)
            assertEquals(false, firesAfter(tag, duration.millis - MARGIN), "$duration: раньше времени")
            assertEquals(true, firesAfter(tag, duration.millis + MARGIN), "$duration: не сработало")
        }
    }

    @Test
    fun `command fires after the chosen time`() = check(COMMAND_TAG_PREFIX + StateCommand.ARM.name.lowercase())

    @Test
    fun `engine start confirms after the chosen time`() =
        check(CONFIRM_HOLD_TAG, CheckStateDialog.Confirm(StateCommand.START_ENGINE))

    @Test
    fun `panic confirms after the chosen time`() = check(CONFIRM_HOLD_TAG, CheckStateDialog.Confirm(StateCommand.PANIC))

    private companion object {
        const val MARGIN = 150L
    }
}
