package ru.alarmtrade.specmp.feature.device.diagnostics.ui.gallery

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.persistentMapOf
import org.jetbrains.skia.Color
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Surface
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanScreen
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanState

/**
 * Кадры переходов «Диагностики CAN» (0…500 мс, окно 412×915, светлая тема): цвет кнопки, появление и схлопывание
 * плашки ошибки, диалог; PNG — `build/state-gallery/diagnostics/compare/can_transition_<переход>.png`.
 */
class CanTransitionsGallery {

    @Test
    fun idleToSending() = sheet("idle_to_sending", null, DiagnosticsCommandStatus.SENDING)

    @Test
    fun sendingToSent() = sheet("sending_to_sent", DiagnosticsCommandStatus.SENDING, DiagnosticsCommandStatus.SENT)

    @Test
    fun sentToIdle() = sheet("sent_to_idle", DiagnosticsCommandStatus.SENT, null)

    @Test
    fun sendingToUnsupported() =
        sheet("sending_to_unsupported", DiagnosticsCommandStatus.SENDING, DiagnosticsCommandStatus.UNSUPPORTED)

    @Test
    fun sendingToFailed() =
        sheet("sending_to_failed", DiagnosticsCommandStatus.SENDING, DiagnosticsCommandStatus.FAILED)

    @Test
    fun unsupportedToSending() =
        sheet("unsupported_to_sending", DiagnosticsCommandStatus.UNSUPPORTED, DiagnosticsCommandStatus.SENDING)

    @Test
    fun idleToDialog() = sheet("idle_to_dialog", CanState(device = Device), CanState(confirm = CanCommand.OPEN_WINDOWS))

    private fun sheet(name: String, from: DiagnosticsCommandStatus?, to: DiagnosticsCommandStatus?) =
        sheet(name, unlock(from), unlock(to))

    private fun unlock(status: DiagnosticsCommandStatus?) = CanState(
        statuses = status?.let { persistentMapOf(CanCommand.UNLOCK_DOORS to it) } ?: persistentMapOf(),
    )

    private fun sheet(name: String, from: CanState, to: CanState) {
        val current = mutableStateOf(from.copy(device = Device))
        val scene = ImageComposeScene(W, H, Density(1f)) {
            AppTheme(onThemeChange = {}) {
                val dark = LocalThemeIsDark.current
                SideEffect { dark.value = false }
                CanScreen(
                    state = current.value,
                    onBack = {},
                    onCommand = {},
                    onConfirm = {},
                    onConfirmDismiss = {},
                    onOpenFirmware = {},
                )
            }
        }
        val out = Surface.makeRasterN32Premul(Times.size * (W + PAD) + PAD, H + 2 * PAD)
        out.canvas.clear(Color.makeRGB(120, 120, 120))
        scene.use { frame ->
            var clock = 0L
            repeat(WARMUP_FRAMES) {
                clock += FRAME_NANOS
                frame.render(clock)
            }
            current.value = to.copy(device = Device)
            val switchAt = clock + FRAME_NANOS
            Times.forEachIndexed { index, ms ->
                val x = PAD + index * (W + PAD)
                out.canvas.drawImage(frame.render(switchAt + ms * MS), x.toFloat(), PAD.toFloat())
            }
        }
        val png = out.makeImageSnapshot().encodeToData(EncodedImageFormat.PNG)?.bytes ?: error("PNG")
        File("build/state-gallery/diagnostics/compare").apply { mkdirs() }
            .resolve("can_transition_$name.png").writeBytes(png)
    }

    private inline fun ImageComposeScene.use(block: (ImageComposeScene) -> Unit) = try {
        block(this)
    } finally {
        close()
    }

    private companion object {
        val Device = DiagnosticsDevice("Pandora DX-4GS", 107_131)
        val Times = listOf(0L, 80L, 160L, 240L, 320L, 500L)
        const val W = 412
        const val H = 915
        const val PAD = 24
        const val WARMUP_FRAMES = 12
        const val FRAME_NANOS = 100_000_000L
        const val MS = 1_000_000L
    }
}
