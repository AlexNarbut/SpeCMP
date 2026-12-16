package ru.alarmtrade.specmp.feature.device.state.ui.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.ButtonSetup
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateActions
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateContent
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateState
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.PultButton
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.commandsFor
import ru.alarmtrade.specmp.feature.device.state.ui.vehicle

@OptIn(ExperimentalTestApi::class)
class ButtonSetupScreenTest {

    private val fired = mutableListOf<StateCommand>()
    private val picked = mutableListOf<PultButton>()
    private var state by mutableStateOf(
        vehicle().let { CheckStateState(vehicle = it, commands = commandsFor(it, fastMount = false)) },
    )

    private fun ComposeUiTest.open() {
        setContent {
            AppTheme(onThemeChange = {}) {
                Box(Modifier.size(412.dp, 860.dp)) {
                    CheckStateContent(
                        state = state,
                        actions = CheckStateActions(
                            onCommand = { fired += it },
                            onSetupPick = { picked += it },
                            onSetupClose = { state = state.copy(setup = null) },
                        ),
                    )
                }
            }
        }
        waitForIdle()
    }

    private fun tag(button: PultButton) = SETUP_BUTTON_TAG_PREFIX + button.name.lowercase()

    @Test
    fun `buttons are picked and no command leaves the screen`() = runComposeUiTest {
        state = state.copy(setup = ButtonSetup())
        open()

        onNodeWithTag(tag(PultButton.ARM)).performClick()
        onNodeWithTag(tag(PultButton.PANIC)).performClick()

        assertEquals(listOf(PultButton.ARM, PultButton.PANIC), picked)
        assertEquals(emptyList(), fired)

        onNodeWithTag(SETUP_DONE_TAG).performClick()
        waitForIdle()
        onNodeWithTag(SETUP_DONE_TAG).assertDoesNotExist()
    }

    @Test
    fun `current buttons stay on the left and do not jump while the hint changes`() = runComposeUiTest {
        state = state.copy(setup = ButtonSetup())
        open()
        val slot = onNodeWithTag(tag(PultButton.ARM)).getBoundsInRoot()
        val command = onNodeWithTag(tag(PultButton.PANIC)).getBoundsInRoot()
        assertTrue(slot.right <= command.left)

        for (setup in listOf(
            ButtonSetup(PultButton.ARM),
            ButtonSetup(PultButton.PANIC),
            ButtonSetup(placed = PultButton.ARM),
        )) {
            state = state.copy(setup = setup)
            waitForIdle()
            assertEquals(slot, onNodeWithTag(tag(PultButton.ARM)).getBoundsInRoot())
            assertEquals(command.top, onNodeWithTag(tag(PultButton.PANIC)).getBoundsInRoot().top)
        }
    }

    @Test
    fun `a blocked button on the pult answers a plain tap`() = runComposeUiTest {
        state = state.copy(
            customButtons = listOf(
                PultButton.SIM_BALANCE,
                PultButton.ARM,
                PultButton.DISARM,
                PultButton.ENGINE,
                PultButton.TRUNK,
            ),
        )
        open()

        onNodeWithTag(COMMAND_TAG_PREFIX + "request_sim_balance").performClick()
        onNodeWithTag(COMMAND_TAG_PREFIX + "open_trunk").performClick()

        assertEquals(listOf(StateCommand.REQUEST_SIM_BALANCE), fired)
    }
}
