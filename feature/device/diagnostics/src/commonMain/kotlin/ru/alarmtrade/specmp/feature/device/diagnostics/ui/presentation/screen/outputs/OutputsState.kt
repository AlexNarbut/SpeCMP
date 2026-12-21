package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputPulse
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice

/**
 * [rows] — по позиции выхода; [timeInput] — открыт ввод точного времени; [loadedForConnection] — выходы прочитаны
 * при текущем подключении, при следующей подписке перечитывать не нужно.
 */
@Immutable
data class OutputsState(
    val content: OutputsContent = OutputsContent.Loading,
    val pulseTenths: Int = OutputPulse.DEFAULT,
    val unlimited: Boolean = false,
    val rows: ImmutableMap<Int, OutputRowState> = persistentMapOf(),
    val timeInput: TimeInput? = null,
    val device: DiagnosticsDevice? = null,
    val loadedForConnection: Boolean = false,
) {
    fun row(position: Int): OutputRowState = rows[position] ?: OutputRowState()
}

@Immutable
sealed interface OutputsContent {
    data object Loading : OutputsContent

    data object Failed : OutputsContent

    /** У модели блока нет описания выходов. */
    data class Empty(val deviceName: String?) : OutputsContent

    data class Loaded(val outputs: ImmutableList<OutputItem>) : OutputsContent
}

/**
 * [technical] — короткое латинское имя («CH1», «VKEY»); [functions] — null: строки функций нет;
 * [timerChannels] — блоки таймерных каналов, [timerChannelsText] — они же диапазонами («1–3, 5»), null — строки нет.
 */
@Immutable
data class OutputItem(
    val position: Int,
    val name: String,
    val technical: Boolean,
    val isWireless: Boolean,
    val wires: ImmutableList<OutputWireItem> = persistentListOf(),
    val functions: ImmutableList<String>? = null,
    val timerChannels: ImmutableList<Int>? = null,
) {
    val timerChannelsText: String? = timerChannels?.takeIf { it.isNotEmpty() }?.let(::timerChannelRanges)

    val notAssigned: Boolean get() = functions?.isEmpty() == true && timerChannels.isNullOrEmpty()
}

/** Номера по возрастанию, подряд идущие — диапазоном через «–», остальные через «, »: 1, 2, 3, 5 → «1–3, 5». */
internal fun timerChannelRanges(numbers: List<Int>): String {
    val sorted = numbers.distinct().sorted()
    val ranges = mutableListOf<IntRange>()
    sorted.forEach { n ->
        val last = ranges.lastOrNull()
        if (last != null && n == last.last + 1) ranges[ranges.lastIndex] = last.first..n else ranges += n..n
    }
    return ranges.joinToString(", ") { if (it.first == it.last) "${it.first}" else "${it.first}–${it.last}" }
}

@Immutable
data class OutputWireItem(val name: String, val colors: ImmutableList<Int>, val pin: Int?)

@Immutable
data class OutputRowState(
    val status: DiagnosticsCommandStatus = DiagnosticsCommandStatus.IDLE,
    val run: OutputRun? = null,
)

/** Выход работает после подтверждённой команды: ограниченно — с обратным отсчётом, без ограничения — до «Выключить». */
@Immutable
sealed interface OutputRun {
    data class Timed(val remainingTenths: Int, val totalTenths: Int) : OutputRun {
        val progress: Float get() = remainingTenths.toFloat() / totalTenths
    }

    data object Unlimited : OutputRun
}

@Immutable
data class TimeInput(val text: String, val error: Boolean = false)
