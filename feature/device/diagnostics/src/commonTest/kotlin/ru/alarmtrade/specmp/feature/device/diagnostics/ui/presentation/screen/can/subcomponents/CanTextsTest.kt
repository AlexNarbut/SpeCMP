package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.subcomponents

import kotlin.test.Test
import kotlin.test.assertEquals
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand

class CanTextsTest {

    @Test
    fun `every command has a button label and a full name`() {
        CanCommand.entries.forEach { command ->
            command.label()
            command.fullName()
        }
    }

    @Test
    fun `full names are unique`() {
        assertEquals(CanCommand.entries.size, CanCommand.entries.map { it.fullName() }.toSet().size)
    }
}
