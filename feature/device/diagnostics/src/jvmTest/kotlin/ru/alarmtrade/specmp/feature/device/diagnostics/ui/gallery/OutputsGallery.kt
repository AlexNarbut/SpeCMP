package ru.alarmtrade.specmp.feature.device.diagnostics.ui.gallery

import java.io.File
import kotlin.test.Test
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentList
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsHeader
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputItem
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputRowState
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputRun
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputWireItem
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputsActions
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputsBody
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputsContent
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputsScreen
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputsState
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.TimeInput

/** Состояния O1–O5 (O1 — с функциями выходов и без них) и O8 (таймерные каналы) «Диагностики выходов» (ТЗ, п. 7.3); PNG — `build/state-gallery/diagnostics/outputs_*`. O6 — общий экран. */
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
            output(0, "CH1", wire("Оранжево-чёрный", 5, ORANGE, BLACK), functions = listOf("Сирена", "Выход Бипер")),
            output(1, "CH2", wire("Оранжево-серый", 6, ORANGE, GREY), functions = emptyList()),
            output(2, "CH3", wire("Жёлто-чёрный", 7, YELLOW, BLACK), functions = listOf("Команда 1")),
            output(
                3,
                "CH4",
                wire("Жёлто-красный", 8, YELLOW, RED),
                functions = listOf("Указатели поворота", "Подсветка салона при снятии с охраны", "Вежливая подсветка"),
            ),
            output(4, "R1", wire("Синий", 1, BLUE), wire("Сине-белый", 2, BLUE, WHITE)),
            output(5, "R3", wire("Зелёно-чёрно-белый", null, GREEN, BLACK, WHITE)),
            output(6, "VKEY", wire("Бело-зелёный", 12, WHITE, GREEN), functions = listOf("Обходчик иммобилайзера")),
            output(7, "PS", wire("Фиолетовый", 3, VIOLET), functions = emptyList()),
            output(
                8,
                "Блокировка двигателя",
                wire("Розово-чёрный", 14, PINK, BLACK),
                functions = listOf("Блокировка двигателя"),
            ),
            output(9, "Замок капота", wire("Коричнево-белый", 15, BROWN, WHITE), functions = listOf("Замок капота")),
            OutputItem(10, "R5", technical = true, isWireless = true),
        ),
    )

    private val loadedWithoutFunctions = OutputsContent.Loaded(
        loaded.outputs.map { it.copy(functions = null) }.toPersistentList(),
    )

    private val timers = OutputsContent.Loaded(
        persistentListOf(
            output(
                0,
                "Бипер",
                wire("Сине-чёрный", 13, BLUE, BLACK),
                functions = listOf("Выход Бипер"),
                timers = listOf(2),
            ),
            output(
                1,
                "CH2",
                wire("Жёлто-чёрный", 12, YELLOW, BLACK),
                functions = emptyList(),
                timers = listOf(1, 2, 3, 5),
            ),
            output(
                2,
                "Канал ACC",
                wire("RMD разъём, Оранжевый", 2, ORANGE),
                functions = listOf("Канал ACC", "Указатели поворота", "Открытие багажника", "Обходчик иммобилайзера"),
                timers = listOf(1, 3, 5, 7, 9),
            ),
            output(3, "CH4", wire("Жёлто-белый", 4, YELLOW, WHITE), functions = emptyList(), timers = (1..10).toList()),
            output(4, "CH5", wire("Зелёный", 6, GREEN), functions = listOf("Сирена"), timers = emptyList()),
            output(5, "CH6", wire("Серый", 7, GREY), functions = emptyList(), timers = emptyList()),
            OutputItem(
                10,
                "RF1",
                technical = true,
                isWireless = true,
                functions = persistentListOf(),
                timerChannels = persistentListOf(),
            ),
            OutputItem(
                11,
                "RF2",
                technical = true,
                isWireless = true,
                functions = persistentListOf(),
                timerChannels = persistentListOf(4),
            ),
        ),
    )

    private fun render(
        name: String,
        state: OutputsState,
        windows: List<Pair<Int, Int>> = StateGallery.WithNarrowPhone,
    ) = StateGallery.render(outDir, "outputs_$name", windows) {
        OutputsScreen(state.copy(device = DiagnosticsDevice("Pandora DX-4GS", 107131)), actions)
    }

    private fun renderPanel(name: String, state: OutputsState) {
        val withDevice = state.copy(device = DiagnosticsDevice("Pandora DX-4GS", 107131))
        StateGallery.render(outDir, "outputs_panel_$name", StateGallery.Panel) {
            StateGallery.PanelFrame { OutputsBody(withDevice, DiagnosticsHeader.Panel, actions, it) }
        }
        StateGallery.render(outDir, "outputs_panel_${name}_compact_header", StateGallery.PanelCompactHeader) {
            StateGallery.PanelFrame { OutputsBody(withDevice, DiagnosticsHeader.Compact, actions, it) }
        }
    }

    @Test
    fun panelLoaded() = renderPanel("loaded", OutputsState(content = loaded))

    @Test
    fun panelLoading() = renderPanel("loading", OutputsState())

    @Test
    fun panelFailed() = renderPanel("failed", OutputsState(content = OutputsContent.Failed))

    @Test
    fun loading() = render("o00_loading", OutputsState())

    @Test
    fun failed() = render("o00_failed", OutputsState(content = OutputsContent.Failed))

    @Test
    fun o1Normal() = render("o01_normal", OutputsState(content = loaded))

    @Test
    fun o1NoFunctions() = render("o01_no_functions", OutputsState(content = loadedWithoutFunctions))

    @Test
    fun o1LongNames() = render(
        "o01_long_names",
        OutputsState(content = OutputsContent.Loaded(loaded.outputs.sortedBy { it.technical }.toPersistentList())),
    )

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

    @Test
    fun o8TimerChannels() = render("o08_timer_channels", OutputsState(content = timers), TimerWindows)

    @Test
    fun o8TimerChannelsRunning() = render(
        "o08_timer_channels_running",
        OutputsState(
            content = timers,
            rows = persistentMapOf(
                2 to OutputRowState(run = OutputRun.Timed(5, 8)),
                3 to OutputRowState(run = OutputRun.Unlimited),
            ),
        ),
        TimerWindows,
    )

    private fun output(
        position: Int,
        name: String,
        vararg wires: OutputWireItem,
        functions: List<String>? = null,
        timers: List<Int>? = null,
    ) = OutputItem(
        position = position,
        name = name,
        technical = name.all { it.isUpperCase() || it.isDigit() },
        isWireless = false,
        wires = persistentListOf(*wires),
        functions = functions?.toPersistentList(),
        timerChannels = timers?.toPersistentList(),
    )

    private fun wire(name: String, pin: Int?, vararg colors: Int) =
        OutputWireItem(name, persistentListOf(*colors.toTypedArray()), pin)

    private companion object {
        val TimerWindows = listOf(360 to 2100, 412 to 1900, 800 to 1700)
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
