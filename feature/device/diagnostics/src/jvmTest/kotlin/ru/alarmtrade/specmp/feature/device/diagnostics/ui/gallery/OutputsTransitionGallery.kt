package ru.alarmtrade.specmp.feature.device.diagnostics.ui.gallery

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputItem
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputRowState
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputRun
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputWireItem
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputsActions
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputsContent
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputsScreen
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputsState

/**
 * Кадры переходов «Диагностики выходов» (телефон 412, светлая): до смены состояния и через 0, 80, 160, 240, 400 мс;
 * PNG — `build/state-gallery/diagnostics/outputs_t*`.
 */
class OutputsTransitionGallery {

    private val outDir = File("build/state-gallery/diagnostics")

    private val actions = OutputsActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})

    private val loaded = OutputsContent.Loaded(
        persistentListOf(
            OutputItem(
                0,
                "CH1",
                technical = true,
                isWireless = false,
                wires = persistentListOf(OutputWireItem("Оранжево-чёрный", persistentListOf(ORANGE, BLACK), 5)),
            ),
            OutputItem(
                1,
                "CH2",
                technical = true,
                isWireless = false,
                wires = persistentListOf(OutputWireItem("Оранжево-серый", persistentListOf(ORANGE, GREY), 6)),
            ),
        ),
    )

    private val base = OutputsState(content = loaded, device = DiagnosticsDevice("Pandora DX-4GS", 107131))

    @Test
    fun t1PulseStarts() = transition(
        "t1_pulse_starts",
        base,
        base.copy(rows = persistentMapOf(0 to OutputRowState(run = OutputRun.Timed(8, 8)))),
    )

    @Test
    fun t2PulseEnds() = transition(
        "t2_pulse_ends",
        base.copy(rows = persistentMapOf(0 to OutputRowState(run = OutputRun.Timed(1, 8)))),
        base,
    )

    @Test
    fun t3UnlimitedOnToOff() = transition(
        "t3_unlimited_off",
        base.copy(unlimited = true, rows = persistentMapOf(0 to OutputRowState(run = OutputRun.Unlimited))),
        base.copy(unlimited = true),
    )

    @Test
    fun t4Unsupported() = transition(
        "t4_unsupported",
        base.copy(rows = persistentMapOf(1 to OutputRowState(DiagnosticsCommandStatus.SENDING))),
        base.copy(rows = persistentMapOf(1 to OutputRowState(DiagnosticsCommandStatus.UNSUPPORTED))),
    )

    @Test
    fun t5UnlimitedSwitch() = transition("t5_unlimited_switch", base, base.copy(unlimited = true))

    @Test
    fun t6Loaded() = transition("t6_loaded", OutputsState(device = base.device), base)

    private fun transition(name: String, from: OutputsState, to: OutputsState) {
        val state = mutableStateOf(from)
        val scene = ImageComposeScene(WIDTH, HEIGHT, Density(1f)) {
            AppTheme(onThemeChange = {}) {
                val isDark = LocalThemeIsDark.current
                SideEffect { isDark.value = false }
                OutputsScreen(state.value, actions)
            }
        }
        val frames = try {
            var time = 0L
            repeat(SETTLE_FRAMES) {
                scene.render(time)
                time += FRAME_NS
            }
            val before = scene.render(time)
            state.value = to
            val start = time + FRAME_NS
            listOf(before) + OFFSETS_MS.map { ms -> scene.render(start + ms * 1_000_000L) }
        } finally {
            scene.close()
        }
        val sheet = Surface.makeRasterN32Premul(frames.size * (WIDTH + GAP) + GAP, HEIGHT + GAP * 2)
        sheet.canvas.clear(Color.makeRGB(120, 120, 120))
        frames.forEachIndexed { i, image ->
            sheet.canvas.drawImageRect(
                image,
                Rect.makeXYWH((GAP + i * (WIDTH + GAP)).toFloat(), GAP.toFloat(), WIDTH.toFloat(), HEIGHT.toFloat()),
                Paint(),
            )
        }
        outDir.mkdirs()
        File(
            outDir,
            "outputs_$name.png",
        ).writeBytes(sheet.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    private companion object {
        const val WIDTH = 412
        const val HEIGHT = 915
        const val GAP = 24
        const val SETTLE_FRAMES = 30
        const val FRAME_NS = 100_000_000L
        val OFFSETS_MS = listOf(0L, 80L, 160L, 240L, 400L)
        const val ORANGE = 0xFFF28C28.toInt()
        const val BLACK = 0xFF1C1C1E.toInt()
        const val GREY = 0xFF8C9196.toInt()
    }
}
