package ru.alarmtrade.specmp.feature.device.diagnostics.ui.gallery

import androidx.compose.runtime.Composable
import java.io.File
import kotlin.test.Test
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed.IdleSpeedResult
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed.IdleSpeedScreen
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed.IdleSpeedState

/** Состояния I1–I5 «Обучения холостому ходу» (ТЗ, п. 7.2); PNG — `build/state-gallery/diagnostics/idlespeed_*`. */
class IdleSpeedGallery {

    private val outDir = File("build/state-gallery/diagnostics")

    private fun render(name: String, state: IdleSpeedState) = StateGallery.render(outDir, "idlespeed_$name") {
        Screen(state.copy(device = DEVICE))
    }

    @Composable
    private fun Screen(state: IdleSpeedState) {
        IdleSpeedScreen(state = state, onBack = {}, onSave = {}, onConfirm = {}, onDismissConfirm = {})
    }

    @Test
    fun i1Loading() = render("i1_loading", IdleSpeedState())

    @Test
    fun i2Zero() = render("i2_zero", IdleSpeedState(rpm = 0))

    @Test
    fun i3Running() = render("i3_running", IdleSpeedState(rpm = 781))

    @Test
    fun i4Confirm() = render("i4_confirm", IdleSpeedState(rpm = 784, confirmRpm = 780))

    @Test
    fun i5Saving() = render("i5_saving", IdleSpeedState(rpm = 782, saving = true))

    @Test
    fun i5Saved() = render(
        "i5_saved",
        IdleSpeedState(rpm = 784, savedRpm = 780, result = IdleSpeedResult.Saved(780)),
    )

    @Test
    fun i5Failed() = render("i5_failed", IdleSpeedState(rpm = 784, result = IdleSpeedResult.Failed))

    @Test
    fun i5SavedEngineStopped() = render(
        "i5_saved_engine_stopped",
        IdleSpeedState(rpm = 0, savedRpm = 780, result = IdleSpeedResult.Saved(780)),
    )

    private companion object {
        val DEVICE = DiagnosticsDevice("Pandora DX-4GS", 107_131)
    }
}
