package ru.alarmtrade.specmp.feature.device.settings.domain.model

// Меню блока строится SDK из базы настроек: id там порядковые и у каждого прибора свои, поэтому «Выбор действия»
// узнаём по прототипу раздела — timerChannelBlockMenu_actions_proto, у мото — moto(42)TimerChannelBlockMenu_….
private const val ACTIONS_SECTION_SUFFIX = "TimerChannelBlockMenu_actions_proto"
private const val NO_ACTION = 0

/** Сколько действий выбрано в «Выборе действия» блока таймерных каналов; не блок — 0. */
fun SettingsSection.timerChannelActionsCount(): Int {
    val actions = children.firstOrNull { it is SettingsSection && it.isTimerChannelActions } as? SettingsSection
        ?: return 0
    return actions.children.count { it is OptionSetting && it.value.index != NO_ACTION }
}

private val SettingsSection.isTimerChannelActions: Boolean
    get() = uuid?.endsWith(ACTIONS_SECTION_SUFFIX, ignoreCase = true) == true
