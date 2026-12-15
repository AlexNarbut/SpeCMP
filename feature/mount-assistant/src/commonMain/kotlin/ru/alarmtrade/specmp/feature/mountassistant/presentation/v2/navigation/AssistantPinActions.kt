package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.navigation

/** Возврат на экран ленты, диалоги PIN и «блок не готов»: события записи графа, не раскладки. */
internal class AssistantPinActions(
    val onScreenResumed: () -> Unit,
    val onDismiss: () -> Unit,
    val onSubmit: (String) -> Unit,
    val onBlockDisarm: () -> Unit,
    val onBlockDismiss: () -> Unit,
)
