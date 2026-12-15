package ru.alarmtrade.specmp.feature.device.diagnostics.ui.gallery

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.skia.EncodedImageFormat
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterPhase
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterType
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.HeaterNotice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.HeaterScreen
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.HeaterState
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.HeaterView

/** Состояния H1–H6 «Предпускового подогревателя» (данные — как в сценариях прототипа); PNG — `heater_*`. */
class HeaterGallery {

    private val outDir = File("build/state-gallery/diagnostics")
    private val device = DiagnosticsDevice("Pandora DX-4GS", 107131)
    private val off = HeaterView(HeaterType.WEBASTO, HeaterPhase.OFF, 18, 12.6f, 0)
    private val ignition = off.copy(phase = HeaterPhase.IGNITION, temperature = 21, voltage = 12.1f, powerPercent = 30)
    private val flame = off.copy(phase = HeaterPhase.FLAME, temperature = 64, voltage = 12.4f, powerPercent = 60)

    private fun render(name: String, state: HeaterState) = StateGallery.render(outDir, "heater_$name") {
        HeaterScreen(state = state, onBack = {}, onToggle = {}, onClearErrors = {})
    }

    @Test
    fun h1Loading() = render("h1_loading", HeaterState(device = device))

    @Test
    fun h2Off() = render("h2_off", HeaterState(device = device, heater = off))

    @Test
    fun h3Ignition() = render("h3_ignition", HeaterState(device = device, heater = ignition))

    @Test
    fun h4Flame() = render("h4_flame", HeaterState(device = device, heater = flame))

    @Test
    fun h4FlameLowVoltage() = render("h4_flame_low_voltage", HeaterState(device, flame.copy(voltage = 11.4f)))

    @Test
    fun h5Errors() = render("h5_errors", HeaterState(device, off.copy(errors = persistentListOf(12, 34))))

    @Test
    fun h5SingleErrorClearing() = render(
        "h5_single_error_clearing",
        HeaterState(device, flame.copy(errors = persistentListOf(7)), pending = HeaterCommand.CLEAR_ERRORS),
    )

    @Test
    fun h5Cleared() = render("h5_cleared", HeaterState(device, off, notice = HeaterNotice.Cleared))

    @Test
    fun h6Sending() = render("h6_sending", HeaterState(device, off, pending = HeaterCommand.START))

    @Test
    fun h6Wait() = render("h6_wait", HeaterState(device, off, notice = HeaterNotice.Waiting(on = true)))

    @Test
    fun h6SendError() = render("h6_send_err", HeaterState(device, off, notice = HeaterNotice.Failed))

    /** Кадры анимаций (волна пламени, свечение, вентилятор, мигание розжига) — телефон, обе темы. */
    @Test
    fun animationFrames() {
        listOf("h3_ignition" to ignition, "h4_flame" to flame).forEach { (name, heater) ->
            listOf(false, true).forEach { dark ->
                val scene = ImageComposeScene(PHONE_W, PHONE_H, Density(1f)) {
                    AppTheme(onThemeChange = {}) {
                        val isDark = LocalThemeIsDark.current
                        SideEffect { isDark.value = dark }
                        HeaterScreen(HeaterState(device, heater), onBack = {}, onToggle = {}, onClearErrors = {})
                    }
                }
                try {
                    FRAMES_MS.forEach { ms ->
                        val image = scene.render(ms * NANOS_IN_MS)
                        val theme = if (dark) "dark" else "light"
                        File(outDir, "frames/heater_${name}_${theme}_$ms.png").apply { parentFile.mkdirs() }
                            .writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
                    }
                } finally {
                    scene.close()
                }
            }
        }
    }

    /** Кадры переходов (0 / 80 / 160 / 240 / 400 мс): появление ошибок, их схлопывание, смена фаз, первая загрузка. */
    @Test
    fun transitionFrames() {
        val errors = off.copy(errors = persistentListOf(12, 34))
        val transitions = listOf(
            "t1_errors_appear" to (HeaterState(device, off) to HeaterState(device, errors)),
            "t2_errors_collapse" to (HeaterState(device, errors) to HeaterState(device, off)),
            "t3_off_to_ignition" to (HeaterState(device, off) to HeaterState(device, ignition)),
            "t4_ignition_to_flame" to (HeaterState(device, ignition) to HeaterState(device, flame)),
            "t5_loading_to_off" to (HeaterState(device) to HeaterState(device, off)),
        )
        transitions.forEach { (name, change) ->
            listOf(false, true).forEach { dark ->
                val state = mutableStateOf(change.first)
                val scene = ImageComposeScene(PHONE_W, PHONE_H, Density(1f)) {
                    AppTheme(onThemeChange = {}) {
                        val isDark = LocalThemeIsDark.current
                        SideEffect { isDark.value = dark }
                        HeaterScreen(state.value, onBack = {}, onToggle = {}, onClearErrors = {})
                    }
                }
                try {
                    var time = 0L
                    repeat(SETTLE_FRAMES) {
                        time += FRAME_NS
                        scene.render(time)
                    }
                    state.value = change.second
                    val start = time
                    TRANSITION_MS.forEach { ms ->
                        val image = scene.render(start + FRAME_NS + ms * NANOS_IN_MS)
                        val theme = if (dark) "dark" else "light"
                        File(outDir, "frames/heater_${name}_${theme}_$ms.png").apply { parentFile.mkdirs() }
                            .writeBytes(image.encodeToData(EncodedImageFormat.PNG)!!.bytes)
                    }
                } finally {
                    scene.close()
                }
            }
        }
    }

    private companion object {
        const val SETTLE_FRAMES = 20
        const val FRAME_NS = 100_000_000L
        val TRANSITION_MS = listOf(0L, 80L, 160L, 240L, 400L)
        const val PHONE_W = 412
        const val PHONE_H = 915
        const val NANOS_IN_MS = 1_000_000L
        val FRAMES_MS = listOf(0L, 200L, 400L, 600L, 800L, 1000L, 1200L, 1600L, 2000L, 2400L)
    }
}
