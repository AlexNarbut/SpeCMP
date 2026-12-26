package ru.alarmtrade.specmp.feature.configurator.ui.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.jetbrains.skia.EncodedImageFormat
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark

/**
 * PNG экрана в светлой и тёмной теме: [state] → через 1 с [then] (если есть) → [scroll] — прокрутка колесом
 * в центре окна (пиксели, плюс — вниз) → снимок через 3 с.
 */
@OptIn(ExperimentalCoroutinesApi::class, ExperimentalComposeUiApi::class)
internal fun <S> renderGalleryFrame(
    out: File,
    name: String,
    state: S,
    size: Pair<Int, Int>,
    then: S? = null,
    scroll: Float = 0f,
    screen: @Composable (S) -> Unit,
) {
    out.mkdirs()
    val (width, height) = size
    listOf(false, true).forEach { dark ->
        var current by mutableStateOf(state)
        val dispatcher = UnconfinedTestDispatcher()
        val scene = ImageComposeScene(width, height, Density(1f), dispatcher) {
            AppTheme(onThemeChange = {}) {
                val isDark = LocalThemeIsDark.current
                SideEffect { isDark.value = dark }
                screen(current)
            }
        }
        try {
            var image = scene.render(0)
            for (frame in 1..FRAMES) {
                if (frame == SWITCH_FRAME && then != null) current = then
                if (frame == SCROLL_FRAME && scroll != 0f) {
                    scene.sendPointerEvent(
                        PointerEventType.Scroll,
                        Offset(width / 2f, height / 2f),
                        scrollDelta = Offset(0f, scroll),
                    )
                }
                dispatcher.scheduler.advanceTimeBy(FRAME_MS)
                dispatcher.scheduler.runCurrent()
                image = scene.render(frame * FRAME_MS * NANOS_IN_MS)
            }
            val bytes = image.encodeToData(EncodedImageFormat.PNG)?.bytes ?: error("PNG encode failed")
            File(out, "$name-${if (dark) "dark" else "light"}.png").writeBytes(bytes)
        } finally {
            scene.close()
        }
    }
}

internal val GalleryPhone = 412 to 915
internal val GalleryWide = 840 to 915
internal val GalleryLand = 800 to 360
internal val GalleryDesk = 1280 to 800

private const val FRAMES = 30
private const val SWITCH_FRAME = 10
private const val SCROLL_FRAME = 15
private const val FRAME_MS = 100L
private const val NANOS_IN_MS = 1_000_000L
