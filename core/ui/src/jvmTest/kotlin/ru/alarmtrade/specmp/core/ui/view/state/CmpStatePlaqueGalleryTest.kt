package ru.alarmtrade.specmp.core.ui.view.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPageBackground
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons

/**
 * Плашки состояния и сцены — PNG в `core/ui/build/kit-gallery/` светлой и тёмной темы, обычный и крупный текст:
 * `./gradlew :core:ui:jvmTest --tests '*CmpStatePlaqueGallery*'`.
 */
class CmpStatePlaqueGalleryTest {

    @Test
    fun `render state plaques`() = render("kit-state-plaque", PLAQUES_HEIGHT, fontScale = 1f) { Plaques() }

    @Test
    fun `render state plaques with large text`() =
        render("kit-state-plaque-xxl", XXL_HEIGHT, fontScale = XXL_SCALE) { Plaques() }

    @Test
    fun `render state scenes`() = render("kit-state-art", SCENES_HEIGHT, fontScale = 1f) {
        CmpStateScene.entries.forEach { scene ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                CmpStateArt(scene, Modifier.size(112.dp, 84.dp), still = true)
                CmpStateArt(scene, Modifier.size(168.dp, 126.dp), still = true)
                CmpStateArt(scene, Modifier.size(224.dp, 168.dp))
            }
        }
    }

    @Composable
    private fun Plaques() {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.width(PHONE.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                CmpStatePlaque(CmpStateScene.ErrorRemote, onAction = {})
                CmpStatePlaque(CmpStateScene.ErrorLocal, onAction = {}, actionLoading = true)
                CmpStatePlaque(CmpStateScene.NotFound, onAction = {})
                CmpStatePlaque(CmpStateScene.Empty, onAction = {})
            }
            Column(Modifier.width(PHONE.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                CmpStatePlaqueLoading()
                CmpStatePlaqueRow(CmpStateScene.ErrorRemote, CmpIcons.AlertCircle, onAction = {})
                CmpStatePlaqueRow(CmpStateScene.ErrorRemote, CmpIcons.AlertCircle, onAction = null)
                CmpStatePlaque(
                    CmpStateScene.ErrorRemote,
                    onAction = {},
                    visual = CmpStateVisual.Icon(CmpIcons.CloudOff),
                )
                CmpStatePlaque(CmpStateScene.NotFound, onAction = null, visual = CmpStateVisual.None)
            }
            Column(Modifier.width(WIDE.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                CmpStatePlaqueRow(CmpStateScene.ErrorRemote, CmpIcons.AlertCircle, onAction = {})
                CmpStateContent(
                    state = CmpStateKind.Content,
                    error = {},
                    refreshing = true,
                ) {
                    CmpStatePlaque(CmpStateScene.Empty, onAction = {}, still = true)
                }
            }
        }
    }

    private fun render(name: String, height: Int, fontScale: Float, content: @Composable () -> Unit) {
        val out = File("build/kit-gallery").apply { mkdirs() }
        listOf(false, true).forEach { dark ->
            val scene = ImageComposeScene(WIDTH, height, Density(1f, fontScale)) {
                AppTheme(onThemeChange = {}) {
                    val isDark = LocalThemeIsDark.current
                    SideEffect { isDark.value = dark }
                    Column(
                        modifier = Modifier.fillMaxSize().cmpPageBackground().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) { content() }
                }
            }
            try {
                var image = scene.render(0)
                for (frame in 1..FRAMES) image = scene.render(frame * FRAME_NANOS)
                val bytes = image.encodeToData(EncodedImageFormat.PNG)?.bytes ?: error("PNG encode failed")
                File(out, if (dark) "$name-dark.png" else "$name-light.png").writeBytes(bytes)
            } finally {
                scene.close()
            }
        }
    }

    private companion object {
        const val PHONE = 364
        const val WIDE = 552
        const val WIDTH = 1400
        const val PLAQUES_HEIGHT = 1700
        const val XXL_HEIGHT = 2400
        const val SCENES_HEIGHT = 800
        const val XXL_SCALE = 1.5f
        const val FRAMES = 10
        const val FRAME_NANOS = 100_000_000L
    }
}
