package ru.alarmtrade.specmp.feature.device.presentation.core.programmode

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlocker
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDisarmRepository

class ProgramModeUnblockTest {
    private val disarm = FakeDisarmRepository()
    private val shown = mutableListOf<ProgramModeBlockState?>()
    private val armed = ProgramModeBlockState(setOf(ProgramModeBlocker.ARMED, ProgramModeBlocker.IGNITION_ON))

    @Test
    fun `only an armed unit can be disarmed from the dialog`() {
        assertTrue(armed.canDisarm)
        val others = ProgramModeBlocker.entries.toSet() - ProgramModeBlocker.ARMED
        assertFalse(ProgramModeBlockState(others).canDisarm)
    }

    @Test
    fun `a successful disarm shows progress and closes the dialog`() = runTest {
        val disarmed = disarm.disarmFrom(armed, testDispatchers(StandardTestDispatcher(testScheduler))) { shown += it }

        assertTrue(disarmed)
        assertEquals(listOf(armed.copy(disarming = true), null), shown)
        assertEquals(1, disarm.calls)
    }

    @Test
    fun `a failed disarm keeps the dialog with an error and a retry clears it`() = runTest {
        val dispatchers = testDispatchers(StandardTestDispatcher(testScheduler))
        disarm.results = listOf(Response.Error(IllegalStateException("no answer")), Response.Success(Unit))

        assertFalse(disarm.disarmFrom(armed, dispatchers) { shown += it })
        val failed = armed.copy(disarmFailed = true)
        assertEquals(listOf<ProgramModeBlockState?>(armed.copy(disarming = true), failed), shown)

        assertTrue(disarm.disarmFrom(failed, dispatchers) { shown += it })
        assertEquals(listOf(armed.copy(disarming = true), failed, armed.copy(disarming = true), null), shown)
    }

    @Test
    fun `nothing is sent without a dialog, without the armed reason or while disarming`() = runTest {
        val dispatchers = testDispatchers(StandardTestDispatcher(testScheduler))
        val notArmed = ProgramModeBlockState(setOf(ProgramModeBlocker.ENGINE_RUNNING))

        assertFalse(disarm.disarmFrom(null, dispatchers) { shown += it })
        assertFalse(disarm.disarmFrom(notArmed, dispatchers) { shown += it })
        assertFalse(disarm.disarmFrom(armed.copy(disarming = true), dispatchers) { shown += it })

        assertEquals(0, disarm.calls)
        assertTrue(shown.isEmpty())
    }
}
