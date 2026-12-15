package ru.alarmtrade.specmp.core.ui.view.image

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale

private const val MAX_ZOOM = 5f
private const val DOUBLE_TAP_ZOOM = 2.5f

/** Масштаб картинки [CmpZoomableImage]; снаружи — чтобы переключать зум кнопкой. */
@Stable
class CmpZoomState {
    var scale by mutableFloatStateOf(1f)
        private set
    var offset by mutableStateOf(Offset.Zero)
        private set

    val isZoomed: Boolean get() = scale > 1f

    /** Как двойной тап: увеличить или вернуть к исходному. */
    fun toggle() {
        scale = if (isZoomed) 1f else DOUBLE_TAP_ZOOM
        offset = Offset.Zero
    }

    internal fun transform(pan: Offset, zoom: Float) {
        scale = (scale * zoom).coerceIn(1f, MAX_ZOOM)
        offset = if (scale == 1f) Offset.Zero else offset + pan
    }
}

@Composable
fun rememberCmpZoomState(key: Any?): CmpZoomState = remember(key) { CmpZoomState() }

@Composable
fun CmpZoomableImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    state: CmpZoomState = rememberCmpZoomState(model),
) {
    Box(
        modifier = modifier
            .pointerInput(state) { detectTapGestures(onDoubleTap = { state.toggle() }) }
            .pointerInput(state) { detectTransformGestures { _, pan, zoom, _ -> state.transform(pan, zoom) } },
    ) {
        CmpAsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier.matchParentSize().graphicsLayer {
                scaleX = state.scale
                scaleY = state.scale
                translationX = state.offset.x
                translationY = state.offset.y
            },
        )
    }
}
