package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen

import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEvent
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPage
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageEnd
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.EventHistoryError

// После неудачного «Обновить» курсор блока уже сброшен: догрузка к старому списку дала бы чужие события.
internal fun EventHistoryState.canLoadMore(): Boolean = connection == HistoryConnection.CONNECTED &&
    initial is LCEState.Content && !initial.isUpdating && initial.updateError == null && tail == HistoryTail.Idle

/**
 * Перечитанная первая порция («Обновить», переподключение) заменяет список целиком. Выбранное событие ищется по
 * равенству (новые события сверху сдвигают id); не нашлось — остаётся открытым без строки в списке.
 */
internal fun EventHistoryState.withFirstPage(page: HistoryPage): EventHistoryState {
    val items = appendEvents(emptyList(), page.events)
    return copy(
        initial = LCEState.Content(Unit),
        items = items,
        tail = page.end.tailAfter(loaded = page.events.size),
        selectedId = selectedEvent?.let { items.idOf(it) },
    )
}

/** Первая порция не прочитана: без списка — экран ошибки, со старым списком — он остаётся с ошибкой обновления. */
internal fun EventHistoryState.withFirstPageFailed(): EventHistoryState = when (initial) {
    is LCEState.Content -> copy(initial = LCEState.Content(Unit, updateError = EventHistoryError.LOAD_FAILED))
    else -> copy(initial = LCEState.Error(EventHistoryError.LOAD_FAILED), tail = HistoryTail.Idle)
}

/**
 * Событие порции — сразу в конец списка (первая загрузка без списка с ним становится `Content`); [loaded] — сколько
 * событий порции пришло, считая это.
 */
internal fun EventHistoryState.withPortionEvent(event: HistoryEvent, loaded: Int, total: Int): EventHistoryState {
    val items = appendEvents(items, listOf(event))
    val relinked = selectedId ?: selectedEvent?.takeIf { it == event }?.let { items.idOf(it) }
    return copy(
        initial = LCEState.Content(Unit),
        items = items,
        tail = HistoryTail.Loading(loaded, total),
        selectedId = relinked,
    )
}

internal fun EventHistoryState.withPortionEnd(end: HistoryPageEnd, loaded: Int): EventHistoryState =
    copy(tail = end.tailAfter(loaded))

/** Первая порция оборвалась, не дав ни одного события, — это ошибка чтения, а не пустой журнал. */
internal fun HistoryPage.isEmptyInterrupted(): Boolean = end == HistoryPageEnd.INTERRUPTED && events.isEmpty()

// Пустая порция с MORE — дочитывать нечего: иначе UI будет просить порции бесконечно.
private fun HistoryPageEnd.tailAfter(loaded: Int): HistoryTail = when (this) {
    HistoryPageEnd.MORE -> if (loaded == 0) HistoryTail.End else HistoryTail.Idle
    HistoryPageEnd.JOURNAL_END -> HistoryTail.End
    HistoryPageEnd.INTERRUPTED -> HistoryTail.Error
}

internal fun appendEvents(items: List<HistoryListItem>, events: List<HistoryEvent>): ImmutableList<HistoryListItem> {
    val last = items.lastOrNull() as? HistoryListItem.Event
    var nextId = last?.id?.plus(1) ?: 0
    var lastDate = last?.event?.time?.date
    val result = items.toMutableList()
    events.forEach { event ->
        val date = event.time.date
        if (date != lastDate) result += HistoryListItem.DayHeader(date, firstEventId = nextId)
        result += HistoryListItem.Event(nextId, event)
        lastDate = date
        nextId++
    }
    return result.toImmutableList()
}

private fun List<HistoryListItem>.idOf(event: HistoryEvent): Int? =
    firstNotNullOfOrNull { item -> (item as? HistoryListItem.Event)?.takeIf { it.event == event }?.id }
