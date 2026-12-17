package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDate
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEvent
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.EventHistoryError

/**
 * [items] — новые сверху, как пришли от блока; перед первым событием новой даты — [HistoryListItem.DayHeader].
 * [initial] — первая порция: `Content` с пустым [items] — журнал пуст; `Content.isUpdating` — «Обновить» или
 * перечитывание после переподключения поверх старого списка, `Content.updateError` — оно не удалось.
 * [selectedEvent] — открытое событие (экран события / панель); [selectedId] — его строка в [items], `null` — ничего
 * не выбрано или события нет в перечитанном списке (экран события при этом остаётся открытым).
 */
@Immutable
data class EventHistoryState(
    val deviceName: String? = null,
    val systemId: Long? = null,
    val initial: LCEState<Unit, EventHistoryError> = LCEState.Loading,
    val items: ImmutableList<HistoryListItem> = persistentListOf(),
    val tail: HistoryTail = HistoryTail.Idle,
    val selectedId: Int? = null,
    val connection: HistoryConnection = HistoryConnection.CONNECTED,
    val selectedEvent: HistoryEvent? = null,
) {
    val refreshing: Boolean get() = (initial as? LCEState.Content)?.isUpdating == true

    val canRefresh: Boolean
        get() = connection == HistoryConnection.CONNECTED && initial !is LCEState.Loading && !refreshing

    fun eventById(id: Int): HistoryEvent? =
        items.firstNotNullOfOrNull { item -> (item as? HistoryListItem.Event)?.takeIf { it.id == id }?.event }
}

@Immutable
sealed interface HistoryListItem {
    /** [firstEventId] — ключ строки: у часов блока дата может повториться ниже. */
    data class DayHeader(val date: LocalDate, val firstEventId: Int) : HistoryListItem

    /** [id] — порядковый номер в загрузке, 0 — самое новое (своего id у события нет). */
    data class Event(val id: Int, val event: HistoryEvent) : HistoryListItem
}

/**
 * Конец списка. [Loading.loaded] — сколько событий текущей порции уже пришло (и уже в списке): события приходят по
 * одному. Первая загрузка без списка (`initial = Loading`) — тоже `Loading(0, total)`, с первым событием список
 * показывается; перечитывание поверх старого списка счётчика не даёт — список заменяется по окончании порции.
 */
@Immutable
sealed interface HistoryTail {
    data object Idle : HistoryTail

    data class Loading(val loaded: Int, val total: Int) : HistoryTail

    data object Error : HistoryTail

    data object End : HistoryTail
}

enum class HistoryConnection { CONNECTED, DISCONNECTED }
