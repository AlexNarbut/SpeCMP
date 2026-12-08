package ru.alarmtrade.specmp.feature.mountassistant.presentation.navigation

/** Возврат на экран ленты и диалог PIN: события записи графа, не раскладки. */
internal class AssistantPinActions(
    val onScreenResumed: () -> Unit,
    val onDismiss: () -> Unit,
    val onSubmit: (String) -> Unit,
)
