package ru.alarmtrade.specmp.feature.device.diagnostics.ui.gallery

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import java.io.File
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold

/**
 * Галерея состояний: рендерит stateless-экран headless (без окна) в PNG — для визуальной проверки
 * состояний, которые не воспроизвести живым блоком. Лист на состояние: строки — светлая/тёмная тема,
 * колонки — окна Compact 412×915, телефон-ландшафт 915×412, раскладной 690×829, Medium 800×1280, Expanded 1280×800
 * (свой набор окон — [render] с `windows`, например [WithNarrowPhone]).
 */
internal object StateGallery {
    private val Default = listOf(412 to 915, 915 to 412, 690 to 829, 800 to 1280, 1280 to 800)

    /** Плюс узкий телефон 393×852 — для раскладок с порогом по ширине. */
    val WithNarrowPhone = listOf(393 to 852) + Default

    /** Вкладка «Проверки состояния»: телефон под статус-карточкой и правая панель двух колонок. */
    val Panel = listOf(412 to 600, 540 to 600)

    /** Вкладка в низком окне (телефон-ландшафт) — компактная шапка. */
    val PanelCompactHeader = listOf(402 to 280)

    /** Панель без своей шапки — на фоне страницы, как во вкладке. */
    @Composable
    fun PanelFrame(content: @Composable (Modifier) -> Unit) {
        CmpScaffold { padding -> content(Modifier.padding(padding)) }
    }
    private const val GAP = 24

    fun render(outDir: File, name: String, windows: List<Pair<Int, Int>> = Default, content: @Composable () -> Unit) {
        val shots = listOf(false, true).map { dark -> windows.map { (w, h) -> shot(w, h, dark, content) } }
        val width = windows.sumOf { it.first } + GAP * (windows.size + 1)
        val rowHeight = windows.maxOf { it.second }
        val sheet = Surface.makeRasterN32Premul(width, rowHeight * 2 + GAP * 3)
        sheet.canvas.clear(Color.makeRGB(120, 120, 120))
        shots.forEachIndexed { row, images ->
            var x = GAP
            images.forEach { image ->
                sheet.canvas.drawImageRect(
                    image,
                    Rect.makeXYWH(
                        x.toFloat(),
                        (GAP + row * (rowHeight + GAP)).toFloat(),
                        image.width.toFloat(),
                        image.height.toFloat(),
                    ),
                    Paint(),
                )
                x += image.width + GAP
            }
        }
        outDir.mkdirs()
        File(outDir, "$name.png").writeBytes(sheet.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    private fun shot(width: Int, height: Int, dark: Boolean, content: @Composable () -> Unit): Image {
        val scene = ImageComposeScene(width, height, Density(1f)) {
            AppTheme(onThemeChange = {}) {
                val isDark = LocalThemeIsDark.current
                SideEffect { isDark.value = dark }
                content()
            }
        }
        return try {
            // Несколько кадров: смена темы, загрузка ресурсов, появление плиток (≤ 0.7 c).
            var image = scene.render(0)
            for (frame in 1..30) image = scene.render(frame * 100_000_000L)
            image
        } finally {
            scene.close()
        }
    }
}
