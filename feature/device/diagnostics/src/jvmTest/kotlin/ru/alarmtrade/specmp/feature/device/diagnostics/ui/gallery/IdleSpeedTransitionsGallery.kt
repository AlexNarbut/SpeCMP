package ru.alarmtrade.specmp.feature.device.diagnostics.ui.gallery

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed.IdleSpeedResult
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed.IdleSpeedScreen
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed.IdleSpeedState

/**
 * Кадры переходов «Обучения холостому ходу» (0…500 мс, окно 412×915, светлая тема) — начало, середина, конец анимаций
 * появления и схлопывания; PNG — `build/state-gallery/diagnostics/compare/idlespeed_transition_<переход>.png`.
 */
class IdleSpeedTransitionsGallery {

    @Test
    fun loadingToValue() = frames("loading_to_value", IdleSpeedState(), IdleSpeedState(rpm = 780))

    @Test
    fun zeroToRunning() = frames("zero_to_running", IdleSpeedState(rpm = 0), IdleSpeedState(rpm = 780))

    @Test
    fun runningToSaved() = frames(
        "running_to_saved",
        IdleSpeedState(rpm = 780, saving = true),
        IdleSpeedState(rpm = 784, savedRpm = 780, result = IdleSpeedResult.Saved(780)),
    )

    @Test
    fun runningToFailed() = frames(
        "running_to_failed",
        IdleSpeedState(rpm = 780, saving = true),
        IdleSpeedState(rpm = 784, result = IdleSpeedResult.Failed),
    )

    @Test
    fun runningToLost() = frames(
        "running_to_lost",
        IdleSpeedState(rpm = 784, savedRpm = 780, result = IdleSpeedResult.Saved(780)),
        IdleSpeedState(),
    )

    private fun frames(name: String, from: IdleSpeedState, to: IdleSpeedState) {
        val state = mutableStateOf(from.copy(device = DEVICE))
        val scene = ImageComposeScene(WIDTH, HEIGHT, Density(1f)) {
            AppTheme(onThemeChange = {}) {
                val isDark = LocalThemeIsDark.current
                SideEffect { isDark.value = false }
                IdleSpeedScreen(state = state.value, onBack = {}, onSave = {}, onConfirm = {}, onDismissConfirm = {})
            }
        }
        val sheet = Surface.makeRasterN32Premul(FRAME_TIMES.size * (WIDTH + GAP) + GAP, HEIGHT + GAP * 2)
        sheet.canvas.clear(Color.makeRGB(120, 120, 120))
        try {
            for (step in 0..SETTLE_STEPS) scene.render(step * STEP_NANOS)
            val start = (SETTLE_STEPS + 1) * STEP_NANOS
            state.value = to.copy(device = DEVICE)
            FRAME_TIMES.forEachIndexed { column, ms ->
                val image = scene.render(start + ms * NANOS_PER_MS)
                sheet.canvas.drawImage(image, (GAP + column * (WIDTH + GAP)).toFloat(), GAP.toFloat())
            }
        } finally {
            scene.close()
        }
        val dir = File("build/state-gallery/diagnostics/compare").apply { mkdirs() }
        val bytes = sheet.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)?.bytes ?: error("PNG encode failed")
        File(dir, "idlespeed_transition_$name.png").writeBytes(bytes)
    }

    private companion object {
        val DEVICE = DiagnosticsDevice("Pandora DX-4GS", 107_131)
        val FRAME_TIMES = listOf(0L, 80L, 160L, 240L, 320L, 500L)
        const val WIDTH = 412
        const val HEIGHT = 915
        const val GAP = 24
        const val SETTLE_STEPS = 10
        const val STEP_NANOS = 100_000_000L
        const val NANOS_PER_MS = 1_000_000L
    }
}
