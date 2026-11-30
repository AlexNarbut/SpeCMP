package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.core.files.ImageSource

/**
 * Фото формы: ключ — [FormPhoto.key]; [onEditorStep] — 1 вперёд, −1 назад; [onMove] — сдвиг на ±1 место (меню),
 * [onMoveTo] — на место с номером (перетаскивание).
 */
@Immutable
internal class RequestPhotoActions(
    val onAdd: () -> Unit,
    val onSource: (ImageSource) -> Unit,
    val onOpenSettings: () -> Unit,
    val onSheetDismiss: () -> Unit,
    val onMenu: (String) -> Unit,
    val onEdit: (String) -> Unit,
    val onSign: () -> Unit,
    val onEditorStep: (Int) -> Unit,
    val onCaptionChange: (String, String) -> Unit,
    val onMove: (String, Int) -> Unit,
    val onMoveTo: (String, Int) -> Unit,
    val onReplace: (String) -> Unit,
    val onRetry: (String) -> Unit,
    val onDelete: (String) -> Unit,
    val onDeleteConfirm: () -> Unit,
    val onView: (String) -> Unit,
    val onDropHover: (Boolean) -> Unit,
    val onDrop: (List<String>) -> Unit,
)
