package ru.alarmtrade.specmp.feature.device.settings.domain.model

// Признака блока таймерных каналов в меню SDK нет — только id: блоки 400–409, подраздел «Выбор действия» блока —
// id блока * 100 + 2 (SettingsId.TIME_CHANNEL_BLOCKS / TIME_CHANNEL_ACTION_TITLE в alarm-settings).
private val TimerChannelBlockIds = 400..409
private const val SUBMENU_ID_FACTOR = 100
private const val ACTIONS_SUBMENU = 2
private const val NO_ACTION = 0

/** Сколько действий выбрано в «Выборе действия» блока таймерных каналов; не блок — 0. */
fun SettingsSection.timerChannelActionsCount(): Int {
    if (id !in TimerChannelBlockIds) return 0
    val actionsId = id * SUBMENU_ID_FACTOR + ACTIONS_SUBMENU
    val actions = children.firstOrNull { it.id == actionsId } as? SettingsSection ?: return 0
    return actions.children.count { it is OptionSetting && it.value.index != NO_ACTION }
}
