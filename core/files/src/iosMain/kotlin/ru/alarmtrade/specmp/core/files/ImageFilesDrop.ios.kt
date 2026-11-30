package ru.alarmtrade.specmp.core.files

import androidx.compose.ui.Modifier

actual fun Modifier.imageFilesDropTarget(onHover: (Boolean) -> Unit, onDrop: (List<String>) -> Unit): Modifier = this

actual val imageFilesDropSupported: Boolean = false
