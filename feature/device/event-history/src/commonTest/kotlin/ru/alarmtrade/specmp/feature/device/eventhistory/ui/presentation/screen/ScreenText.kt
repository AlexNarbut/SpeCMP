package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen

import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.device.eventhistory.fixtures.JournalRecord

/** Экран целиком, как его увидит монтажник: строки списка, хвост, связь, выбор. */
internal data class ScreenText(
    val initial: String,
    val rows: List<String>,
    val tail: HistoryTail,
    val connection: HistoryConnection,
    val selected: String? = null,
)

internal fun EventHistoryState.screen(): ScreenText = ScreenText(
    initial = when (val lce = initial) {
        LCEState.None -> "none"

        LCEState.Loading -> "loading"

        is LCEState.Error -> "error ${lce.error}"

        is LCEState.Content -> buildString {
            append("content")
            if (lce.isUpdating) append(" updating")
            lce.updateError?.let { append(" updateError $it") }
        }
    },
    rows = items.map { item ->
        when (item) {
            is HistoryListItem.DayHeader -> "## ${item.date}"

            is HistoryListItem.Event -> "${item.id} ${item.event.time.clock()} ${item.event.title}" +
                item.event.subtitle?.let { " · $it" }.orEmpty()
        }
    },
    tail = tail,
    connection = connection,
    selected = selectedEvent?.let { "$selectedId ${it.title}" },
)

/** Ожидаемые строки для записей журнала подряд: заголовок дня — перед первым событием новой даты. */
internal fun expectedRows(records: List<JournalRecord>): List<String> {
    var lastDate: String? = null
    return records.flatMapIndexed { id, record ->
        val date = record.time.substringBefore('T')
        val time = record.time.substringAfter('T')
        buildList {
            if (date != lastDate) add("## $date")
            add("$id $time ${record.title}" + record.subtitle?.let { " · $it" }.orEmpty())
            lastDate = date
        }
    }
}

private fun kotlinx.datetime.LocalDateTime.clock(): String =
    listOf(hour, minute, second).joinToString(":") { it.toString().padStart(2, '0') }
