package ru.alarmtrade.specmp.feature.device.diagnostics.ui.gallery

import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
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
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.TimeInput

/** Состояния O1–O5 «Диагностики выходов» (ТЗ, п. 7.3); PNG — `build/state-gallery/diagnostics/outputs_*`. O6 — общий экран. */
class OutputsGallery {

    private val outDir = File("build/state-gallery/diagnostics")

    private val actions = OutputsActions(
        onBack = {},
        onOpenFirmware = {},
        onRetry = {},
        onPulseStep = {},
        onPulsePreset = {},
        onUnlimitedChange = {},
        onTimeEdit = {},
        onTimeTextChange = {},
        onTimeConfirm = {},
        onTimeDismiss = {},
        onOutput = {},
    )

    private val loaded = OutputsContent.Loaded(
        persistentListOf(
            output(0, "CH1", wire("Оранжево-чёрный", 5, ORANGE, BLACK)),
            output(1, "CH2", wire("Оранжево-серый", 6, ORANGE, GREY)),
            output(2, "CH3", wire("Жёлто-чёрный", 7, YELLOW, BLACK)),
            output(3, "CH4", wire("Жёлто-красный", 8, YELLOW, RED)),
            output(4, "R1", wire("Синий", 1, BLUE), wire("Сине-белый", 2, BLUE, WHITE)),
            output(5, "R3", wire("Зелёно-чёрно-белый", null, GREEN, BLACK, WHITE)),
            output(6, "VKEY", wire("Бело-зелёный", 12, WHITE, GREEN)),
            output(7, "PS", wire("Фиолетовый", 3, VIOLET)),
            output(8, "Блокировка двигателя", wire("Розово-чёрный", 14, PINK, BLACK)),
            output(9, "Замок капота", wire("Коричнево-белый", 15, BROWN, WHITE)),
            OutputItem(10, "R5", technical = true, isWireless = true),
        ),
    )

    private fun render(name: String, state: OutputsState) = StateGallery.render(outDir, "outputs_$name") {
        OutputsScreen(state.copy(device = DiagnosticsDevice("Pandora DX-4GS", 107131)), actions)
    }

    @Test
    fun loading() = render("o00_loading", OutputsState())

    @Test
    fun failed() = render("o00_failed", OutputsState(content = OutputsContent.Failed))

    @Test
    fun o1Normal() = render("o01_normal", OutputsState(content = loaded))

    @Test
    fun o2Running() = render(
        "o02_running",
        OutputsState(
            content = loaded,
            rows = persistentMapOf(0 to OutputRowState(run = OutputRun.Timed(5, 8))),
        ),
    )

    @Test
    fun o2RunningUnlimited() = render(
        "o02_running_unlimited",
        OutputsState(
            content = loaded,
            unlimited = true,
            rows = persistentMapOf(0 to OutputRowState(run = OutputRun.Unlimited)),
        ),
    )

    @Test
    fun o2Sending() = render(
        "o02_sending",
        OutputsState(content = loaded, rows = persistentMapOf(0 to OutputRowState(DiagnosticsCommandStatus.SENDING))),
    )

    @Test
    fun o3Unsupported() = render(
        "o03_unsupported",
        OutputsState(
            content = loaded,
            rows = persistentMapOf(1 to OutputRowState(DiagnosticsCommandStatus.UNSUPPORTED)),
        ),
    )

    @Test
    fun o3Failed() = render(
        "o03_failed",
        OutputsState(content = loaded, rows = persistentMapOf(1 to OutputRowState(DiagnosticsCommandStatus.FAILED))),
    )

    @Test
    fun o4Empty() = render("o04_empty", OutputsState(content = OutputsContent.Empty("DX-4GS")))

    @Test
    fun o5Time() = render("o05_time", OutputsState(content = loaded, timeInput = TimeInput("0,8")))

    @Test
    fun o5TimeError() =
        render("o05_time_error", OutputsState(content = loaded, timeInput = TimeInput("25", error = true)))

    @Test
    fun unlimitedOn() = render("o07_unlimited_on", OutputsState(content = loaded, unlimited = true))

    private fun output(position: Int, name: String, vararg wires: OutputWireItem) = OutputItem(
        position = position,
        name = name,
        technical = name.all { it.isUpperCase() || it.isDigit() },
        isWireless = false,
        wires = persistentListOf(*wires),
    )

    private fun wire(name: String, pin: Int?, vararg colors: Int) =
        OutputWireItem(name, persistentListOf(*colors.toTypedArray()), pin)

    private companion object {
        const val ORANGE = 0xFFF28C28.toInt()
        const val BLACK = 0xFF1C1C1E.toInt()
        const val WHITE = 0xFFF7F7F5.toInt()
        const val RED = 0xFFD7322C.toInt()
        const val BLUE = 0xFF1F5FD1.toInt()
        const val GREEN = 0xFF2E8B3A.toInt()
        const val YELLOW = 0xFFF3C613.toInt()
        const val GREY = 0xFF8C9196.toInt()
        const val VIOLET = 0xFF7A3FA6.toInt()
        const val PINK = 0xFFEC8DB4.toInt()
        const val BROWN = 0xFF7A4A28.toInt()
    }
}
