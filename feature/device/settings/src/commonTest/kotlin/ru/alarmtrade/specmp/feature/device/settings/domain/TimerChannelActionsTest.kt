package ru.alarmtrade.specmp.feature.device.settings.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import ru.alarmtrade.specmp.feature.device.settings.domain.model.OptionSetting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingNode
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingValue
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSection
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SwitchSetting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.timerChannelActionsCount

class TimerChannelActionsTest {

    @Test
    fun emptyBlockHasNoActions() {
        assertEquals(0, block(401, action(4010200, 0), action(4010201, 0)).timerChannelActionsCount())
    }

    @Test
    fun countsOneSelectedAction() {
        assertEquals(1, block(401, action(4010200, 5), action(4010201, 0)).timerChannelActionsCount())
    }

    @Test
    fun countsBothSelectedActions() {
        assertEquals(2, block(409, action(4090200, 3), action(4090201, 12)).timerChannelActionsCount())
    }

    @Test
    fun noActionIsNotCounted() {
        assertEquals(1, block(400, action(4000200, 0), action(4000201, 1)).timerChannelActionsCount())
    }

    @Test
    fun otherSubmenusOfBlockAreIgnored() {
        val conditions = section(40103, action(4010300, 4))
        val channels = section(40101, SwitchSetting(4010100, "", "CH1", null, SettingValue.Switch(true), null, null))
        val block = section(401, channels, section(40102, action(4010200, 0)), conditions)
        assertEquals(0, block.timerChannelActionsCount())
    }

    @Test
    fun sectionOutsideTimerBlocksIsNotCounted() {
        assertEquals(0, block(410, action(4100200, 2)).timerChannelActionsCount())
        assertEquals(0, section(320, section(32002, action(3200200, 2))).timerChannelActionsCount())
    }

    private fun block(id: Int, vararg actions: SettingNode) = section(id, section(id * 100 + 2, *actions))

    private fun section(id: Int, vararg children: SettingNode) =
        SettingsSection(id, "4.1", "Блок таймерных каналов", null, children.toList())

    private fun action(id: Int, index: Int) =
        OptionSetting(id, "", "Действие", null, SettingValue.Option(index), listOf("Нет", "Открыть", "Закрыть"))
}
