package ru.alarmtrade.specmp.feature.device.state.ui.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.devicestate_commands_a11y_close
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_msg_engine_off
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_msg_stale
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.feature.device.state.domain.model.Autostart
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineInfo
import ru.alarmtrade.specmp.feature.device.state.domain.model.EngineStatus
import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand
import ru.alarmtrade.specmp.feature.device.state.domain.model.VehicleState
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateActions
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateContent
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateState
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.PultButton
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.ReplacingToast
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.commandsFor
import ru.alarmtrade.specmp.feature.device.state.ui.vehicle

@OptIn(ExperimentalTestApi::class)
class AllCommandsSheetTest {

    private val fired = mutableListOf<StateCommand>()
    private var setups = 0
    private val snackbar = CmpSnackbarHostState()
    private val close = text(Strings.string.devicestate_commands_a11y_close)
    private val running =
        vehicle(engine = EngineInfo(EngineStatus.RUNNING, temperature = 80, rpm = 820, autostart = Autostart.Enabled))
    private val stopped = vehicle().let { it.copy(link = it.link.copy(simCount = 2)) }

    private fun text(resource: StringResource) = runBlocking { getString(resource) }

    private fun ComposeUiTest.open(vehicle: VehicleState) {
        setContent {
            AppTheme(onThemeChange = {}) {
                Box(Modifier.size(412.dp, 760.dp)) {
                    CheckStateContent(
                        state = CheckStateState(
                            vehicle = vehicle,
                            commands = commandsFor(vehicle, fastMount = false),
                            customButtons = SheetWithDangerCommands,
                        ),
                        actions = CheckStateActions(onCommand = { fired += it }, onSetupOpen = { setups++ }),
                        snackbar = snackbar,
                        initialAllCommands = true,
                    )
                }
            }
        }
        waitForIdle()
        onNodeWithContentDescription(close).assertExists()
    }

    private fun ComposeUiTest.tap(command: StateCommand) {
        onNode(hasTestTag(COMMAND_TAG_PREFIX + command.name.lowercase()) and hasAnyAncestor(isDialog()))
            .performScrollTo()
            .performClick()
    }

    private fun opensAfterHiding(command: StateCommand, vehicle: VehicleState) = runComposeUiTest {
        open(vehicle)
        mainClock.autoAdvance = false

        tap(command)
        repeat(FRAMES_WHILE_HIDING) { mainClock.advanceTimeByFrame() }
        assertEquals(emptyList(), fired)
        onNodeWithContentDescription(close).assertExists()

        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(listOf(command), fired)
        onNodeWithContentDescription(close).assertDoesNotExist()
    }

    @Test
    fun `engine start hides the sheet first`() = opensAfterHiding(StateCommand.START_ENGINE, stopped)

    @Test
    fun `panic hides the sheet first`() = opensAfterHiding(StateCommand.PANIC, stopped)

    @Test
    fun `sim selection hides the sheet first`() = opensAfterHiding(StateCommand.SELECT_SIM, stopped)

    @Test
    fun `idle speed hides the sheet first`() = opensAfterHiding(StateCommand.SAVE_IDLE_SPEED, running)

    @Test
    fun `the sheet has only commands outside the pult`() = runComposeUiTest {
        open(stopped)
        for (command in listOf(StateCommand.ARM, StateCommand.OPEN_TRUNK)) {
            onNode(hasTestTag(COMMAND_TAG_PREFIX + command.name.lowercase()) and hasAnyAncestor(isDialog()))
                .assertDoesNotExist()
        }
    }

    @Test
    fun `setup opens after the sheet hides`() = runComposeUiTest {
        open(stopped)
        onNodeWithTag(SETUP_OPEN_TAG).performClick()
        waitForIdle()
        assertEquals(1, setups)
        onNodeWithContentDescription(close).assertDoesNotExist()
    }

    @Test
    fun `second tap while the sheet is hiding is ignored`() = runComposeUiTest {
        open(stopped)
        mainClock.autoAdvance = false
        tap(StateCommand.PANIC)
        mainClock.advanceTimeByFrame()
        tap(StateCommand.SELECT_SIM)
        mainClock.autoAdvance = true
        waitForIdle()
        assertEquals(listOf(StateCommand.PANIC), fired)
    }

    @Test
    fun `balance request keeps the sheet`() = runComposeUiTest {
        open(stopped)
        tap(StateCommand.REQUEST_SIM_BALANCE)
        waitForIdle()
        assertEquals(listOf(StateCommand.REQUEST_SIM_BALANCE), fired)
        onNodeWithContentDescription(close).assertExists()
    }

    @Test
    fun `blocked idle speed keeps the sheet and toasts replace each other`() = runComposeUiTest {
        open(stopped)
        tap(StateCommand.SAVE_IDLE_SPEED)
        waitForIdle()
        assertEquals(listOf(StateCommand.SAVE_IDLE_SPEED), fired)
        onNodeWithContentDescription(close).assertExists()

        val engineOff = text(Strings.string.devicestate_idlespeed_msg_engine_off)
        val stale = text(Strings.string.devicestate_idlespeed_msg_stale)
        mainClock.autoAdvance = false
        val toast = ReplacingToast(CoroutineScope(Dispatchers.Unconfined), snackbar)
        runOnIdle {
            repeat(REPEATED_TAPS) { toast.show(Strings.string.devicestate_idlespeed_msg_engine_off) }
            toast.show(Strings.string.devicestate_idlespeed_msg_stale)
        }
        mainClock.advanceTimeBy(TOAST_SHOWN_MILLIS)
        onNodeWithText(stale).assertExists()
        onNodeWithText(engineOff).assertDoesNotExist()

        mainClock.advanceTimeBy(TOAST_GONE_MILLIS)
        onNodeWithText(stale).assertDoesNotExist()
        onNodeWithText(engineOff).assertDoesNotExist()
    }

    private companion object {
        val SheetWithDangerCommands = listOf(
            PultButton.ARM,
            PultButton.DISARM,
            PultButton.SERVICE_MODE,
            PultButton.LIGHT_WAY,
            PultButton.TRUNK,
        )
        const val FRAMES_WHILE_HIDING = 3
        const val REPEATED_TAPS = 3
        const val TOAST_SHOWN_MILLIS = 1_000L
        const val TOAST_GONE_MILLIS = 5_000L
    }
}
