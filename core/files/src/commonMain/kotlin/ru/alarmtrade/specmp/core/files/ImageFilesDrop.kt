package ru.alarmtrade.specmp.core.files

import androidx.compose.ui.Modifier

/**
 * Приём файлов, перетащенных в окно (desktop): [onHover] — файлы над областью или ушли, [onDrop] — пути отпущенных
 * файлов для [ImagePicker.read]. На Android и iOS — без эффекта.
 */
expect fun Modifier.imageFilesDropTarget(onHover: (Boolean) -> Unit, onDrop: (List<String>) -> Unit): Modifier

/** Принимает ли окно перетаскиваемые файлы ([imageFilesDropTarget]): только desktop. */
expect val imageFilesDropSupported: Boolean
