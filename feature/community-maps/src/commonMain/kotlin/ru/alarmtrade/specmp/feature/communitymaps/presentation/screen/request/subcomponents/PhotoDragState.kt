package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * Перетаскивание фото в сетке формы: [key] — какое фото тянут, [offset] — на сколько сдвинуто от места; место плиток
 * запоминается при раскладке. Порядок меняется только при отпускании — в VM уходит итог ([onDrop] у [photoDrag]).
 */
@Stable
internal class PhotoDragState(key: String? = null, offset: Offset = Offset.Zero) {
    var key: String? by mutableStateOf(key)
        private set
    var offset: Offset by mutableStateOf(offset)
        private set
    private val bounds = mutableStateMapOf<String, Rect>()

    fun place(key: String, rect: Rect) {
        bounds[key] = rect
    }

    fun start(key: String) {
        this.key = key
        offset = Offset.Zero
    }

    fun moveTo(offset: Offset) {
        this.offset = offset
    }

    /** Место, куда встанет фото при отпускании сейчас: плитка под центром перетаскиваемой. */
    fun target(order: List<String>): Int? = key?.let { dropTarget(order, bounds, it, offset) }

    fun finish(order: List<String>): Pair<String, Int>? {
        val dragged = key ?: return null
        val to = target(order)
        cancel()
        return to?.let { dragged to it }
    }

    fun cancel() {
        key = null
        offset = Offset.Zero
    }
}

@Composable
internal fun rememberPhotoDragState(): PhotoDragState = remember { PhotoDragState() }

/** Номер плитки из [order], над которой центр плитки [key], сдвинутой на [offset]; вне плиток — `null`. */
internal fun dropTarget(order: List<String>, bounds: Map<String, Rect>, key: String, offset: Offset): Int? {
    val center = bounds[key]?.center?.plus(offset) ?: return null
    return order.indexOfFirst { bounds[it]?.contains(center) == true }.takeIf { it >= 0 }
}

/**
 * Плитка [key] — место для перетаскивания; [draggable] — её можно тянуть: на телефоне — после долгого нажатия, мышью —
 * сразу. Нажатия во время перетаскивания поглощаются: тап по плитке не сработает.
 */
@Composable
internal fun Modifier.photoDrag(
    state: PhotoDragState,
    key: String,
    order: List<String>,
    draggable: Boolean,
    onDrop: (key: String, to: Int) -> Unit,
): Modifier {
    val currentOrder by rememberUpdatedState(order)
    val currentOnDrop by rememberUpdatedState(onDrop)
    val placed = onGloballyPositioned { state.place(key, it.boundsInRoot()) }
    if (!draggable) return placed
    return placed.pointerInput(state, key) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val lifted = if (down.type == PointerType.Mouse) {
                awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
            } else {
                awaitLongPressOrCancellation(down.id)
            } ?: return@awaitEachGesture
            state.start(key)
            lifted.consume()
            try {
                var change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                while (change != null && change.pressed) {
                    change.consume()
                    state.moveTo(change.position - down.position)
                    change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                }
                change?.consume()
                state.finish(currentOrder)?.let { (dragged, to) -> currentOnDrop(dragged, to) }
            } finally {
                state.cancel()
            }
        }
    }
}
