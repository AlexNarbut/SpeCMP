package ru.alarmtrade.specmp.feature.device.settings.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import ru.alarmtrade.specmp.feature.device.settings.domain.model.OptionSetting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingNode
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingValue
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSection
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SwitchSetting
import ru.alarmtrade.specmp.feature.device.settings.domain.model.findNode
import ru.alarmtrade.specmp.feature.device.settings.domain.model.replace
import ru.alarmtrade.specmp.feature.device.settings.domain.model.timerChannelActionsCount

// id и uuid — из меню, которое SDK строит из базы настроек для DX4G, DX-47M и DX-42MN.
class TimerChannelActionsTest {

    @Test
    fun emptyBlockHasNoActions() {
        assertEquals(0, dx4gBlock(action(285, 0), action(286, 0)).timerChannelActionsCount())
    }

    @Test
    fun countsOneSelectedAction() {
        assertEquals(1, dx4gBlock(action(285, 5), action(286, 0)).timerChannelActionsCount())
    }

    @Test
    fun countsBothSelectedActions() {
        assertEquals(2, dx4gBlock(action(285, 3), action(286, 12)).timerChannelActionsCount())
    }

    @Test
    fun noActionIsNotCounted() {
        assertEquals(1, dx4gBlock(action(285, 0), action(286, 1)).timerChannelActionsCount())
    }

    @Test
    fun motoBlocksAreCounted() {
        val dx47m =
            section(
                192,
                "motoTimerChannelBlockMenu_proto",
                actions(144, "motoTimerChannelBlockMenu_actions_proto", action(142, 2), action(143, 0)),
            )
        val dx42 =
            section(
                121,
                "moto42TimerChannelBlockMenu_proto",
                actions(73, "moto42TimerChannelBlockMenu_actions_proto", action(71, 1), action(72, 4)),
            )
        assertEquals(1, dx47m.timerChannelActionsCount())
        assertEquals(2, dx42.timerChannelActionsCount())
    }

    @Test
    fun blockIsFoundByUuidNotById() {
        val legacyIds = section(401, null, section(40102, null, action(4010200, 3)))
        assertEquals(0, legacyIds.timerChannelActionsCount())
    }

    @Test
    fun otherSubmenusOfBlockAreIgnored() {
        val channels =
            section(284, "channels", SwitchSetting(283, "", "CH1", null, SettingValue.Switch(true), null, null))
        val conditions = section(299, "timerChannelBlockMenu_conditionsForAction1_proto", action(288, 4))
        val block = section(335, BLOCK_UUID, channels, actions(287, ACTIONS_UUID, action(285, 0)), conditions)
        assertEquals(0, block.timerChannelActionsCount())
    }

    @Test
    fun sectionOutsideTimerBlocksIsNotCounted() {
        assertEquals(0, section(957, "timerChannelsSettingsMenu", dx4gBlock(action(285, 2))).timerChannelActionsCount())
        assertEquals(0, section(320, null, section(32002, null, action(3200200, 2))).timerChannelActionsCount())
    }

    @Test
    fun unsavedEditIsCountedAfterReplaceInMenu() {
        val root =
            section(0, null, section(957, "timerChannelsSettingsMenu", dx4gBlock(action(285, 0), action(286, 0))))
        val edited = root.replace(action(285, 1))
        assertEquals(1, (edited.findNode(335) as SettingsSection).timerChannelActionsCount())
    }

    private fun dx4gBlock(vararg actions: SettingNode) = section(335, BLOCK_UUID, actions(287, ACTIONS_UUID, *actions))

    private fun actions(id: Int, uuid: String, vararg children: SettingNode) = section(id, uuid, *children)

    private fun section(id: Int, uuid: String?, vararg children: SettingNode) =
        SettingsSection(id, "4.1", "Блок таймерных каналов", null, children.toList(), uuid)

    private fun action(id: Int, index: Int) = OptionSetting(
        id,
        "",
        "Действие",
        null,
        SettingValue.Option(index),
        listOf("Нет", "Включить канал", "Выключить канал"),
    )

    private companion object {
        const val BLOCK_UUID = "timerChannelBlockMenu_proto"
        const val ACTIONS_UUID = "timerChannelBlockMenu_actions_proto"
    }
}
