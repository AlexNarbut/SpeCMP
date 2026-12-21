package ru.alarmtrade.specmp.feature.device.diagnostics.ui.gallery

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.persistentMapOf
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.Surface
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsHeader
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanContent
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanScreen
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanState

/**
 * Состояния N1–N4 «Диагностики CAN» (N5 — общий экран потери связи); PNG — `build/state-gallery/diagnostics`.
 * Если в `build/state-gallery/diagnostics/proto` лежат кадры прототипа `can_<состояние>_<light|dark>_<compact|medium|
 * expanded>.png`, рядом собирается пара «прототип | экран» — `compare/can_<состояние>.png`.
 */
class CanGallery {

    private val outDir = File("build/state-gallery/diagnostics")

    private fun render(name: String, state: CanState) {
        StateGallery.render(outDir, "can_$name") { Screen(state) }
        CanCompare.render(outDir, name) { Screen(state) }
    }

    @Composable
    private fun Screen(state: CanState) {
        CanScreen(
            state = state,
            onBack = {},
            onCommand = {},
            onConfirm = {},
            onConfirmDismiss = {},
            onOpenFirmware = {},
        )
    }

    private val device = DiagnosticsDevice(name = "Pandora DX-4GS", id = 107131)

    @Test
    fun n01Normal() = render("n01_normal", CanState(device = device))

    @Test
    fun n02Sending() = render(
        "n02_sending",
        CanState(
            statuses = persistentMapOf(CanCommand.LOCK_DOORS to DiagnosticsCommandStatus.SENDING),
            device = device,
        ),
    )

    @Test
    fun n02aConfirmMove() = render("n02a_dialog", CanState(confirm = CanCommand.OPEN_WINDOWS, device = device))

    @Test
    fun n02aConfirmNoise() = render("n02a_dialog_noise", CanState(confirm = CanCommand.HORN_500_MS, device = device))

    @Test
    fun n03Sent() = render(
        "n03_sent",
        CanState(statuses = persistentMapOf(CanCommand.LOCK_DOORS to DiagnosticsCommandStatus.SENT), device = device),
    )

    @Test
    fun n04Unsupported() = render(
        "n04_unsupported",
        CanState(
            statuses = persistentMapOf(CanCommand.UNLOCK_DOORS to DiagnosticsCommandStatus.UNSUPPORTED),
            device = device,
        ),
    )

    @Test
    fun n04bFailed() = render(
        "n04b_failed",
        CanState(statuses = persistentMapOf(CanCommand.CAN_BLOCK to DiagnosticsCommandStatus.FAILED), device = device),
    )

    @Test
    fun panel() {
        val state = CanState(
            statuses = persistentMapOf(CanCommand.LOCK_DOORS to DiagnosticsCommandStatus.SENT),
            device = device,
        )
        StateGallery.render(outDir, "can_panel", StateGallery.Panel) { Panel(state, compactHeader = false) }
        StateGallery.render(outDir, "can_panel_compact_header", StateGallery.PanelCompactHeader) {
            Panel(state, compactHeader = true)
        }
    }

    @Composable
    private fun Panel(state: CanState, compactHeader: Boolean) {
        StateGallery.PanelFrame { modifier ->
            CanContent(
                state = state,
                header = if (compactHeader) DiagnosticsHeader.Compact else DiagnosticsHeader.Panel,
                onCommand = {},
                onConfirm = {},
                onConfirmDismiss = {},
                onOpenFirmware = {},
                modifier = modifier,
            )
        }
    }
}

/** Строки: прототип и экран в светлой теме, затем в тёмной; колонки — окна 412×915, 800×1280, 1280×800. */
private object CanCompare {
    private val frames = listOf(Triple("compact", 412, 915), Triple("medium", 800, 1280), Triple("expanded", 1280, 800))
    private const val GAP = 24

    fun render(outDir: File, name: String, content: @Composable () -> Unit) {
        val protoDir = File(outDir, "proto")
        val themes = listOf("light", "dark")
        val protos = themes.associateWith { theme ->
            frames.map { File(protoDir, "can_${name}_${theme}_${it.first}.png") }
        }
        if (protos.values.flatten().any { !it.exists() }) return
        val rows = themes.flatMap { theme ->
            listOf(
                protos.getValue(theme).map { Image.makeFromEncoded(it.readBytes()) },
                frames.map { (_, w, h) -> shot(w, h, theme == "dark", content) },
            )
        }
        val width = frames.sumOf { it.second } + GAP * (frames.size + 1)
        val rowHeight = frames.maxOf { it.third }
        val sheet = Surface.makeRasterN32Premul(width, rowHeight * rows.size + GAP * (rows.size + 1))
        sheet.canvas.clear(Color.makeRGB(120, 120, 120))
        rows.forEachIndexed { row, images ->
            var x = GAP
            images.forEach { image ->
                val y = GAP + row * (rowHeight + GAP)
                sheet.canvas.drawImageRect(
                    image,
                    Rect.makeXYWH(x.toFloat(), y.toFloat(), image.width.toFloat(), image.height.toFloat()),
                    Paint(),
                )
                x += image.width + GAP
            }
        }
        val dir = File(outDir, "compare").apply { mkdirs() }
        File(dir, "can_$name.png").writeBytes(sheet.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)!!.bytes)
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
            var image = scene.render(0)
            for (frame in 1..30) image = scene.render(frame * 100_000_000L)
            image
        } finally {
            scene.close()
        }
    }
}
