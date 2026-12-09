package ru.alarmtrade.specmp.feature.device.diagnostics.ui.gallery

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.skia.EncodedImageFormat
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelLevel
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel.FuelActions
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel.FuelContent
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel.FuelNotice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel.FuelState

/**
 * Состояния F1–F5 «Калибровки топлива» (ТЗ, п. 8.2); лист — `build/state-gallery/diagnostics/fuel_*`, отдельные
 * кадры для сверки с прототипом (412 / 800 / 1280, обе темы) — `frames/fuel_<состояние>_<тема>_<окно>.png`.
 * F6 «Потеря связи» рисует общий оверлей обёртки, не экран. Переходы (п. 17 плана) — кадры начало/середина/конец
 * на Compact: `transitions/fuel_<переход>_<тема>_<start|mid|end>.png`.
 */
class FuelGallery {

    private val outDir = File("build/state-gallery/diagnostics")
    private val levels = listOf(0, 10, 20, 25, 30, 40, 50, 60, 70, 75, 80, 90, 100)
        .mapIndexed { index, percent -> FuelLevel(index, percent) }
        .toImmutableList()
    private val idle = FuelState(levels = levels, device = DiagnosticsDevice("Pandora DX-4GS", 107131))
    private val picking = idle.copy(active = true, selected = levels[6])

    private fun render(name: String, state: FuelState) {
        StateGallery.render(outDir, "fuel_$name") { FuelContent(state, FuelActions()) }
        frames.forEach { (frame, size) ->
            listOf(false, true).forEach { dark -> frame(name, frame, size, dark, state) }
        }
    }

    private fun frame(name: String, frame: String, size: Pair<Int, Int>, dark: Boolean, state: FuelState) {
        val scene = ImageComposeScene(size.first, size.second, Density(1f)) {
            AppTheme(onThemeChange = {}) {
                val isDark = LocalThemeIsDark.current
                SideEffect { isDark.value = dark }
                FuelContent(state, FuelActions())
            }
        }
        try {
            var image = scene.render(0)
            for (step in 1..FRAMES) image = scene.render(step * FRAME_NANOS)
            val dir = File(outDir, "frames").apply { mkdirs() }
            val theme = if (dark) "dark" else "light"
            File(dir, "fuel_${name}_${theme}_$frame.png")
                .writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
        } finally {
            scene.close()
        }
    }

    private fun transition(name: String, from: FuelState, to: FuelState) {
        listOf(false, true).forEach { dark ->
            val state = mutableStateOf(from)
            val scene = ImageComposeScene(TRANSITION_WIDTH, TRANSITION_HEIGHT, Density(1f)) {
                AppTheme(onThemeChange = {}) {
                    val isDark = LocalThemeIsDark.current
                    SideEffect { isDark.value = dark }
                    FuelContent(state.value, FuelActions())
                }
            }
            try {
                var time = 0L
                repeat(FRAMES) {
                    time += FRAME_NANOS
                    scene.render(time)
                }
                state.value = to
                val start = time
                scene.render(start)
                val dir = File(outDir, "transitions").apply { mkdirs() }
                val theme = if (dark) "dark" else "light"
                TRANSITION_POINTS.forEach { (point, offset) ->
                    val image = scene.render(start + offset)
                    File(dir, "fuel_${name}_${theme}_$point.png")
                        .writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
                }
            } finally {
                scene.close()
            }
        }
    }

    @Test
    fun transitions() {
        val checking = idle.copy(checking = true)
        val chosen = picking.copy(selected = null)
        transition("t1_levels_appear", checking, chosen)
        transition("t2_level_select", chosen, picking)
        transition("t3_level_change", picking, picking.copy(selected = levels[8]))
        transition("t4_saved_appear", picking.copy(sending = FuelCalibrationAction.ADD), saved)
        transition("t5_notice_collapse", saved, picking.copy(selected = levels[8]))
        transition("t6_engine_off_appear", checking, idle.copy(notice = FuelNotice.EngineNotStarted))
        transition(
            "t7_notice_swap",
            idle.copy(notice = FuelNotice.ProgramModeExited),
            idle.copy(notice = FuelNotice.EngineNotStarted),
        )
    }

    private val saved = picking.copy(notice = FuelNotice.Saved(FuelCalibrationAction.ADD, 50))

    @Test
    fun f1Intro() = render("f1_intro", idle)

    @Test
    fun f1Checking() = render("f1_checking", idle.copy(checking = true))

    @Test
    fun f2EngineOff() = render("f2_engine_off", idle.copy(notice = FuelNotice.EngineNotStarted))

    @Test
    fun f3ProgramMode() = render("f3_program_mode", idle.copy(notice = FuelNotice.ProgramModeExited))

    @Test
    fun f4Picking() = render("f4_picking", picking)

    @Test
    fun f4NoLevel() = render("f4_no_level", picking.copy(selected = null))

    @Test
    fun f5Sending() = render("f5_sending", picking.copy(sending = FuelCalibrationAction.ADD))

    @Test
    fun f5Added() = render("f5_added", picking.copy(notice = FuelNotice.Saved(FuelCalibrationAction.ADD, 50)))

    @Test
    fun f5Removed() = render("f5_removed", picking.copy(notice = FuelNotice.Saved(FuelCalibrationAction.DELETE, 50)))

    @Test
    fun f5Failed() = render("f5_failed", picking.copy(notice = FuelNotice.Failed))

    @Test
    fun f5Unsupported() = render("f5_unsupported", picking.copy(notice = FuelNotice.Unsupported))

    private companion object {
        val frames = listOf("compact" to (412 to 915), "medium" to (800 to 1280), "expanded" to (1280 to 800))
        const val FRAMES = 30
        const val FRAME_NANOS = 100_000_000L
        const val TRANSITION_WIDTH = 412
        const val TRANSITION_HEIGHT = 915
        val TRANSITION_POINTS = listOf("start" to 16_000_000L, "mid" to 160_000_000L, "end" to 600_000_000L)
    }
}
