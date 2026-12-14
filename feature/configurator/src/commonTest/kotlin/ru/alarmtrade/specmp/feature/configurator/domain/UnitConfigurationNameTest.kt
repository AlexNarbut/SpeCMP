package ru.alarmtrade.specmp.feature.configurator.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDate
import ru.alarmtrade.specmp.feature.configurator.domain.model.LocalConfiguration
import ru.alarmtrade.specmp.feature.configurator.domain.model.unitConfigurationName

class UnitConfigurationNameTest {
    @Test
    fun `name is the model and the padded date`() {
        assertEquals("DX-9X · 04.02.2026", unitConfigurationName("DX-9X", LocalDate(2026, 2, 4)))
    }

    @Test
    fun `long model is cut to the name limit`() {
        val name = unitConfigurationName("X".repeat(60), LocalDate(2026, 12, 14))

        assertEquals(LocalConfiguration.NAME_MAX_LENGTH, name.length)
    }
}
