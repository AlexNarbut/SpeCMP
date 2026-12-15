package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice

/** Действия экрана для компонентов: VM в них не протаскиваем. */
internal class VoiceAssistantActions(
    val onBack: () -> Unit,
    val onFeed: () -> Unit,
    val onMic: () -> Unit,
    val onHoldStart: () -> Unit,
    val onHoldEnd: () -> Unit,
    val onCancel: () -> Unit,
    val onText: () -> Unit,
    val onRetry: () -> Unit,
    val onAddMore: () -> Unit,
    val onEdit: () -> Unit,
    val onDraftChange: (String) -> Unit,
    val onSend: () -> Unit,
    val onExample: (String) -> Unit,
    val onSendRecognized: () -> Unit,
    val onPermissionContinue: () -> Unit,
    val onPermissionDismiss: () -> Unit,
    val onOpenSettings: () -> Unit,
)
