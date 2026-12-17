package ru.alarmtrade.specmp.feature.device.eventhistory.ui.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.core.ui.time.LocalClock

/** Окно галереи: размер в dp при плотности 1 — PNG в пикселях совпадает с dp. */
internal data class GalleryWindow(val id: String, val label: String, val width: Int, val height: Int)

internal val GalleryWindows = listOf(
    GalleryWindow("phone-small", "Маленький телефон 360×780 · вертикально", 360, 780),
    GalleryWindow("phone-portrait", "Телефон 412×915 · вертикально", 412, 915),
    GalleryWindow("phone-landscape", "Телефон 915×412 · горизонтально", 915, 412),
    GalleryWindow("foldable", "Раскладной 690×829", 690, 829),
    GalleryWindow("tablet-portrait", "Планшет 800×1280 · вертикально", 800, 1280),
    GalleryWindow("tablet-landscape", "Планшет 1280×800 · горизонтально", 1280, 800),
    GalleryWindow("desktop-wide", "Desktop 1440×900 · широкое окно", 1440, 900),
    GalleryWindow("desktop-narrow", "Desktop 520×860 · узкое окно", 520, 860),
)

private val FixedNow = object : Clock {
    override fun now(): Instant = Instant.parse("2026-12-17T09:30:00Z")
}

/**
 * Матрица «окно × тема × состояние»: каждый кадр — отдельный PNG `<состояние>/<окно>-<тема>.png`, плюс `index.html`
 * с сеткой превью и подписями. Часы зафиксированы на 17.12.2026 — метки «Сегодня/Вчера» стабильны.
 */
internal class ScreenMatrix(private val outDir: File) {
    private val entries = mutableListOf<Entry>()

    private class Entry(val state: String, val stateLabel: String, val window: GalleryWindow, val dark: Boolean)

    fun render(
        state: String,
        stateLabel: String,
        windows: List<GalleryWindow> = GalleryWindows,
        content: @Composable () -> Unit,
    ) {
        windows.forEach { window ->
            listOf(false, true).forEach { dark ->
                val image = shot(window.width, window.height, dark, content)
                val file = File(outDir, "$state/${window.id}-${theme(dark)}.png")
                file.parentFile.mkdirs()
                file.writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
                entries += Entry(state, stateLabel, window, dark)
            }
        }
    }

    fun writeIndex(title: String) {
        val sections = entries.groupBy { it.state }.entries.joinToString("\n") { (state, shots) ->
            val cards = shots.joinToString("\n") { shot ->
                val src = "$state/${shot.window.id}-${theme(shot.dark)}.png"
                val caption = "${shot.window.label} · ${if (shot.dark) "тёмная" else "светлая"} · ${shot.stateLabel}"
                """<figure class="${theme(
                    shot.dark,
                )}"><a href="$src" target="_blank"><img src="$src" loading="lazy"></a>""" +
                    "<figcaption>$caption</figcaption></figure>"
            }
            """<section id="$state"><h2>${shots.first().stateLabel}</h2><div class="grid">$cards</div></section>"""
        }
        val nav = entries.map { it.state to it.stateLabel }.distinct()
            .joinToString(" ") { (id, label) -> """<a href="#$id">$label</a>""" }
        File(outDir, "index.html").writeText(
            """
            <!DOCTYPE html><html lang="ru"><head><meta charset="utf-8"><title>$title</title><style>
            body{font-family:-apple-system,system-ui,sans-serif;margin:24px;background:#f2f2f2;color:#222}
            nav{position:sticky;top:0;background:#f2f2f2;padding:8px 0;display:flex;flex-wrap:wrap;gap:6px 14px;z-index:1}
            nav a{color:#2a62c9;text-decoration:none;font-size:14px}
            h2{margin:32px 0 12px;font-size:20px}
            .grid{display:flex;flex-wrap:wrap;gap:16px;align-items:flex-start}
            figure{margin:0;background:#fff;border-radius:10px;padding:8px;box-shadow:0 1px 3px #0002}
            figure.dark{background:#2b2b2b;color:#ddd}
            img{display:block;max-height:420px;max-width:520px;border-radius:6px}
            figcaption{font-size:12px;margin-top:6px;max-width:520px}
            </style></head><body><h1>$title</h1><nav>$nav</nav>
            $sections
            </body></html>
            """.trimIndent(),
        )
    }

    private fun theme(dark: Boolean) = if (dark) "dark" else "light"

    private fun shot(width: Int, height: Int, dark: Boolean, content: @Composable () -> Unit): Image {
        val scene = ImageComposeScene(width, height, Density(1f)) {
            CompositionLocalProvider(LocalClock provides FixedNow) {
                AppTheme(onThemeChange = {}) {
                    val isDark = LocalThemeIsDark.current
                    SideEffect { isDark.value = dark }
                    content()
                }
            }
        }
        return try {
            // Несколько кадров: смена темы, загрузка ресурсов, въезд экрана события (≤ 0.7 c).
            var image = scene.render(0)
            for (frame in 1..30) image = scene.render(frame * 100_000_000L)
            image
        } finally {
            scene.close()
        }
    }
}
