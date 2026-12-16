package ru.alarmtrade.specmp.core.ui.view.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark

/**
 * Состояния тахометра (загрузка, 0, работает, выше max, метка записи, без зон, планшетная ширина, низкое окно) — PNG в
 * `core/ui/build/kit-gallery/` светлой и тёмной темы: `./gradlew :core:ui:jvmTest --tests '*CmpTachometerGallery*'`.
 */
class CmpTachometerGalleryTest {

    @Test
    fun `render tachometer states`() {
        val out = File("build/kit-gallery").apply { mkdirs() }
        listOf(false, true).forEach { dark ->
            val scene = ImageComposeScene(WIDTH, HEIGHT, Density(1f)) {
                AppTheme(onThemeChange = {}) {
                    val isDark = LocalThemeIsDark.current
                    SideEffect { isDark.value = dark }
                    Gallery()
                }
            }
            try {
                var image = scene.render(0)
                for (frame in 1..FRAMES) image = scene.render(frame * FRAME_NANOS)
                val bytes = image.encodeToData(EncodedImageFormat.PNG)?.bytes ?: error("PNG encode failed")
                File(out, if (dark) "kit-tachometer-dark.png" else "kit-tachometer-light.png").writeBytes(bytes)
            } finally {
                scene.close()
            }
        }
    }

    /**
     * Кадры поворота стрелки 780 → 3000 (0…600 мс, перелёт около 300 мс) и прерывание: на 200 мс цель меняется на
     * 1500 — стрелка разворачивается от текущего положения. PNG — `kit-tachometer-frames.png`.
     */
    @Test
    fun `render needle frames`() {
        val target = mutableIntStateOf(780)
        val scene = ImageComposeScene(FRAME_CELL, FRAME_CELL, Density(1f)) {
            AppTheme(onThemeChange = {}) {
                CmpTachometer(
                    value = target.intValue,
                    unit = UNIT,
                    contentDescription = LABEL,
                    modifier = Modifier.width(FRAME_CELL.dp),
                )
            }
        }
        val sheet = Surface.makeRasterN32Premul(FRAME_CELL * FRAME_TIMES.size, FRAME_CELL * 2)
        try {
            listOf(3000 to null, 3000 to 1500).forEachIndexed { row, (first, second) ->
                target.intValue = 780
                var time = row * ROW_OFFSET_NANOS
                scene.render(time)
                time += SETTLE_NANOS
                scene.render(time)
                target.intValue = first
                val start = time
                FRAME_TIMES.forEachIndexed { column, ms ->
                    if (second != null && ms >= INTERRUPT_MS) target.intValue = second
                    val image = scene.render(start + ms * NANOS_PER_MS)
                    sheet.canvas.drawImage(image, (column * FRAME_CELL).toFloat(), (row * FRAME_CELL).toFloat())
                }
            }
        } finally {
            scene.close()
        }
        val bytes = sheet.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)?.bytes ?: error("PNG encode failed")
        File(File("build/kit-gallery").apply { mkdirs() }, "kit-tachometer-frames.png").writeBytes(bytes)
    }

    @Composable
    private fun Gallery() {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(CmpTheme.colors.backgroundSurfaceCard)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Cell(value = null)
                Cell(value = 0)
                Cell(value = 781)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Cell(value = 784, marker = 780)
                Cell(value = 7200)
                Cell(value = 2400, zone = null, redFrom = null)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                CmpTachometer(
                    value = 3100,
                    unit = UNIT,
                    contentDescription = LABEL,
                    marker = 900,
                    maxWidth = CmpTachometerDefaults.TabletMaxWidth,
                )
                listOf(1340, null).forEach { value ->
                    CmpTachometer(
                        value = value,
                        unit = UNIT,
                        contentDescription = LABEL,
                        maxWidth = CmpTachometerDefaults.LowHeightMaxWidth,
                    )
                }
            }
        }
    }

    @Composable
    private fun Cell(
        value: Int?,
        marker: Int? = null,
        zone: CmpTachometerZone? = CmpTachometerDefaults.IdleZone,
        redFrom: Int? = 5000,
    ) {
        CmpTachometer(
            value = value,
            unit = UNIT,
            contentDescription = LABEL,
            marker = marker,
            zone = zone,
            redFrom = redFrom,
            modifier = Modifier.width(340.dp),
        )
    }

    private companion object {
        const val WIDTH = 1140
        const val HEIGHT = 1160
        const val FRAMES = 10
        const val FRAME_NANOS = 100_000_000L
        const val UNIT = "об/мин"
        const val LABEL = "Обороты двигателя"
        const val FRAME_CELL = 240
        const val INTERRUPT_MS = 200L
        const val NANOS_PER_MS = 1_000_000L
        const val SETTLE_NANOS = 1_000_000_000L
        const val ROW_OFFSET_NANOS = 10_000_000_000L
        val FRAME_TIMES = listOf(0L, 50L, 100L, 150L, 200L, 250L, 300L, 350L, 450L, 600L)
    }
}
