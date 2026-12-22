package ru.alarmtrade.specmp.feature.device.diagnostics.ui.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.core.ui.view.input.signedNumberKeyboard
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateControl
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunctionStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateSnapshot
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsInputContent
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.AwaitingStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.ClimateActions
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.ClimateContent
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.ClimateScreen
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.ClimateState
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.TemperatureInput
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.subcomponents.temperatureInputTexts

/**
 * Состояния C1–C6 «Управления климатом» (C7 — общий экран потери связи); PNG — `build/state-gallery/diagnostics`.
 * Кадры прототипа в `…/diagnostics/proto/climate_<сценарий>_<тема>_<окно>.png` — пары «макет | экран» в `compare/`.
 */
class ClimateGallery {

    private val outDir = File("build/state-gallery/diagnostics")

    private fun render(name: String, scenario: String, state: ClimateState) {
        StateGallery.render(outDir, "climate_$name") { Screen(state) }
        ClimateCompare.pairs(outDir, "climate_$name", scenario)
    }

    @Test
    fun panel() {
        StateGallery.render(outDir, "climate_panel", StateGallery.Panel) { Panel(base) }
        StateGallery.render(outDir, "climate_panel_compact", StateGallery.PanelCompactHeader) { Panel(base) }
    }

    @Composable
    private fun Panel(state: ClimateState) {
        StateGallery.PanelFrame { modifier ->
            ClimateContent(state = state, actions = ClimateActions(), modifier = modifier, statusStrip = false)
        }
    }

    @Composable
    private fun Screen(state: ClimateState) {
        ClimateScreen(state = state, actions = ClimateActions())
        state.temperatureInput?.let { input ->
            // Лист — ModalBottomSheet: в headless-сцене окна нет, поэтому рисуем его содержимое поверх экрана.
            CmpBox(
                modifier = Modifier.fillMaxSize().background(CmpTheme.colors.backgroundOverlay),
                contentAlignment = Alignment.BottomCenter,
            ) {
                DiagnosticsInputContent(
                    value = input.text,
                    isError = input.error,
                    texts = temperatureInputTexts(state.temperatureRange),
                    keyboardType = signedNumberKeyboard(),
                    onChange = {},
                    onConfirm = {},
                    onDismiss = {},
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .background(
                            CmpTheme.colors.backgroundPagePrimary,
                            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        ),
                )
            }
        }
    }

    @Test
    fun c1Loading() = render("c01_loading", "loading", base.copy(snapshot = null))

    @Test
    fun c2Normal() = render("c02_normal", "normal", base)

    @Test
    fun c3Sending() = render("c03_sending", "sending", base.withCommand(WHEEL_ON, DiagnosticsCommandStatus.SENDING))

    @Test
    fun c3SentWaiting() = render(
        "c03b_sent_waiting",
        "sent",
        base.withCommand(WHEEL_ON, DiagnosticsCommandStatus.SENT).copy(
            awaiting = persistentMapOf(
                ClimateFunction.STEERING_HEATING to AwaitingStatus(ClimateFunctionStatus.Switch(false), 1),
            ),
        ),
    )

    @Test
    fun c3Changed() = render(
        "c03c_changed",
        "changed",
        base.withCommand(WHEEL_ON, DiagnosticsCommandStatus.SENT).copy(
            snapshot = snapshot(steering = true),
            highlighted = persistentSetOf(ClimateFunction.STEERING_HEATING),
        ),
    )

    @Test
    fun c4Unsupported() = render(
        "c04_unsupported",
        "unsupported",
        base.withCommand(VENT_ON, DiagnosticsCommandStatus.UNSUPPORTED),
    )

    @Test
    fun c4Failed() = render("c04b_failed", "unsupported", base.withCommand(VENT_ON, DiagnosticsCommandStatus.FAILED))

    @Test
    fun c5Temperature() = render("c05_temperature", "temp", base.copy(temperatureInput = TemperatureInput("22")))

    @Test
    fun c5TemperatureError() = render(
        "c05b_temperature_error",
        "temp-err",
        base.copy(temperatureInput = TemperatureInput("145", error = true)),
    )

    @Test
    fun c6Stale() = render("c06_stale", "stale", base.copy(receivedSecondsAgo = 14))

    @Test
    fun t1RowError() = ClimateTransitionFrames.render(
        outDir,
        "climate_t1_row_error",
        base,
        base.withCommand(VENT_ON, DiagnosticsCommandStatus.UNSUPPORTED),
    ) { Screen(it) }

    @Test
    fun t2StatusChanged() = ClimateTransitionFrames.render(
        outDir,
        "climate_t2_status_changed",
        base.withCommand(WHEEL_ON, DiagnosticsCommandStatus.SENT).copy(
            awaiting = persistentMapOf(
                ClimateFunction.STEERING_HEATING to AwaitingStatus(ClimateFunctionStatus.Switch(false), 1),
            ),
        ),
        base.withCommand(WHEEL_ON, DiagnosticsCommandStatus.SENT).copy(
            snapshot = snapshot(steering = true),
            highlighted = persistentSetOf(ClimateFunction.STEERING_HEATING),
        ),
    ) { Screen(it) }

    @Test
    fun t3Stale() = ClimateTransitionFrames.render(
        outDir,
        "climate_t3_stale",
        base.copy(receivedSecondsAgo = 9),
        base.copy(receivedSecondsAgo = 10),
    ) { Screen(it) }

    @Test
    fun t4FirstSnapshot() = ClimateTransitionFrames.render(
        outDir,
        "climate_t4_first_snapshot",
        base.copy(snapshot = null),
        base,
    ) { Screen(it) }

    private companion object {
        val WHEEL_ON = ClimateControl(ClimateFunction.STEERING_HEATING, ClimateAction.ON)
        val VENT_ON = ClimateControl(ClimateFunction.SEAT_AERATION, ClimateAction.ON)

        val base = ClimateState(
            temperatureRange = -128..127,
            device = DiagnosticsDevice("Pandora DX-4GS", 107131),
            snapshot = snapshot(),
        )

        fun snapshot(steering: Boolean = false) = ClimateSnapshot(
            persistentMapOf(
                ClimateFunction.SEAT_HEATING to ClimateFunctionStatus.Level(2),
                ClimateFunction.SEAT_AERATION to ClimateFunctionStatus.Level(0),
                ClimateFunction.STEERING_HEATING to ClimateFunctionStatus.Switch(steering),
                ClimateFunction.GLASS_HEATING to ClimateFunctionStatus.Switch(false),
                ClimateFunction.DEFROSTER to ClimateFunctionStatus.Switch(false),
                ClimateFunction.CLIMATE to ClimateFunctionStatus.Climate(on = true, temperature = 22),
                ClimateFunction.AIR_CONDITIONER to ClimateFunctionStatus.Switch(true),
                ClimateFunction.HV_BAT_HEATING to ClimateFunctionStatus.Switch(false),
            ),
        )

        fun ClimateState.withCommand(control: ClimateControl, status: DiagnosticsCommandStatus) =
            copy(commands = persistentMapOf(control to status))
    }
}

/** Пары «прототип | наш экран» из листа галереи: телефон 412, планшет 800 и 1280, светлая и тёмная. */
private object ClimateCompare {
    private const val GAP = 24
    private val sheetX = mapOf("compact" to 24, "medium" to 2113, "expanded" to 2937)
    private val frames = mapOf("compact" to (412 to 915), "medium" to (800 to 1280), "expanded" to (1280 to 800))
    private val rows = mapOf("light" to 24, "dark" to 1328)

    fun pairs(outDir: File, name: String, scenario: String) {
        val protoDir = File(outDir, "proto")
        val sheet = File(outDir, "$name.png").takeIf { it.exists() } ?: return
        val ours = Image.makeFromEncoded(sheet.readBytes())
        for ((theme, y) in rows) {
            for ((frame, size) in frames) {
                val proto = File(protoDir, "climate_${scenario}_${theme}_$frame.png").takeIf { it.exists() } ?: continue
                val protoImage = Image.makeFromEncoded(proto.readBytes())
                val (w, h) = size
                val surface = Surface.makeRasterN32Premul(w * 2 + GAP * 3, h + GAP * 2)
                surface.canvas.clear(Color.makeRGB(120, 120, 120))
                surface.canvas.drawImageRect(
                    protoImage,
                    Rect.makeWH(w.toFloat(), h.toFloat()),
                    Rect.makeXYWH(GAP.toFloat(), GAP.toFloat(), w.toFloat(), h.toFloat()),
                    Paint(),
                )
                surface.canvas.drawImageRect(
                    ours,
                    Rect.makeXYWH(sheetX.getValue(frame).toFloat(), y.toFloat(), w.toFloat(), h.toFloat()),
                    Rect.makeXYWH((w + GAP * 2).toFloat(), GAP.toFloat(), w.toFloat(), h.toFloat()),
                    Paint(),
                )
                val dir = File(outDir, "compare").apply { mkdirs() }
                File(dir, "${name}_${theme}_$frame.png")
                    .writeBytes(surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes)
            }
        }
    }
}

/** Кадры перехода между двумя состояниями (0, 80, 160, 240 мс и конец), телефон 412, светлая и тёмная. */
private object ClimateTransitionFrames {
    private const val GAP = 24
    private const val WIDTH = 412
    private const val HEIGHT = 915
    private const val FRAME_NS = 16_000_000L
    private val steps = listOf(0, 5, 10, 15, 60)

    fun render(
        outDir: File,
        name: String,
        from: ClimateState,
        to: ClimateState,
        content: @Composable (ClimateState) -> Unit,
    ) {
        val rows = listOf(false, true).map { dark -> frames(dark, from, to, content) }
        val surface = Surface.makeRasterN32Premul(
            (WIDTH + GAP) * steps.size + GAP,
            (HEIGHT + GAP) * rows.size + GAP,
        )
        surface.canvas.clear(Color.makeRGB(120, 120, 120))
        rows.forEachIndexed { row, images ->
            images.forEachIndexed { column, image ->
                surface.canvas.drawImage(
                    image,
                    (GAP + column * (WIDTH + GAP)).toFloat(),
                    (GAP + row * (HEIGHT + GAP)).toFloat(),
                )
            }
        }
        val dir = File(outDir, "compare").apply { mkdirs() }
        File(dir, "$name.png").writeBytes(surface.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes)
    }

    private fun frames(
        dark: Boolean,
        from: ClimateState,
        to: ClimateState,
        content: @Composable (ClimateState) -> Unit,
    ): List<Image> {
        val state = mutableStateOf(from)
        val scene = ImageComposeScene(WIDTH, HEIGHT, Density(1f)) {
            AppTheme(onThemeChange = {}) {
                val isDark = LocalThemeIsDark.current
                SideEffect { isDark.value = dark }
                content(state.value)
            }
        }
        return try {
            var time = 0L
            repeat(SETTLE_FRAMES) { scene.render(time).also { time += FRAME_NS * 6 } }
            state.value = to
            var frame = 0
            steps.map { step ->
                var image = scene.render(time)
                while (frame < step) {
                    frame++
                    time += FRAME_NS
                    image = scene.render(time)
                }
                image
            }
        } finally {
            scene.close()
        }
    }

    private const val SETTLE_FRAMES = 30
}
