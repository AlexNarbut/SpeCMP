package ru.alarmtrade.specmp.core.files

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.awtTransferable
import co.touchlab.kermit.Logger
import java.awt.datatransfer.DataFlavor
import java.io.File

private val logger = Logger.withTag("ImageFilesDrop")

actual val imageFilesDropSupported: Boolean = true

@OptIn(ExperimentalFoundationApi::class)
actual fun Modifier.imageFilesDropTarget(onHover: (Boolean) -> Unit, onDrop: (List<String>) -> Unit): Modifier =
    dragAndDropTarget(
        shouldStartDragAndDrop = { event -> event.hasFiles() },
        target = object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) = onHover(true)

            override fun onExited(event: DragAndDropEvent) = onHover(false)

            override fun onEnded(event: DragAndDropEvent) = onHover(false)

            override fun onDrop(event: DragAndDropEvent): Boolean {
                onHover(false)
                val paths = event.filePaths()
                if (paths.isNotEmpty()) onDrop(paths)
                return paths.isNotEmpty()
            }
        },
    )

@OptIn(ExperimentalComposeUiApi::class)
private fun DragAndDropEvent.hasFiles(): Boolean = awtTransferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)

// Граница AWT: источник перетаскивания может отказать в данных (UnsupportedFlavorException, IOException).
@OptIn(ExperimentalComposeUiApi::class)
@Suppress("TooGenericExceptionCaught")
private fun DragAndDropEvent.filePaths(): List<String> = try {
    (awtTransferable.getTransferData(DataFlavor.javaFileListFlavor) as? List<*>)
        .orEmpty()
        .filterIsInstance<File>()
        .map { it.absolutePath }
} catch (e: Exception) {
    logger.w(e) { "Dropped files are unavailable" }
    emptyList()
}
