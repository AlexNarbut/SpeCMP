package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.subcomponents

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_list_a11y_collapsed
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_list_a11y_expanded
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_list_a11y_location
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_list_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_list_loading_more
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_list_msg_journal_end
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_more_error
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_more_title
import ru.alarmtrade.specmp.core.ui.format.rememberCmpDateLabeler
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.badge.CmpIconTile
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateBox
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateTone
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListItem
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListSectionHeader
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryEvent
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.icon
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.tileTone
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.timeText
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventDetailsMode
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryActions
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryLayout
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryState
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.HistoryListItem
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.HistoryTail

internal const val EVENT_HISTORY_FEED_TAG = "eventhistory_feed"
internal const val EVENT_HISTORY_ROW_TAG = "eventhistory_event"
internal const val EVENT_HISTORY_MORE_RETRY_TAG = "eventhistory_more_retry"

private const val DAY_KEY = "day_"
private const val EVENT_KEY = "event_"
private const val TAIL_KEY = "tail"
private const val DAY_TYPE = "day"
private const val EVENT_TYPE = "event"

// Как в старом приложении (EndlessScrollListener): следующая порция просится за 5 строк до конца списка.
private const val LOAD_AHEAD = 5

private val SpinnerSize = 20.dp
private val SpinnerStroke = 2.dp

/**
 * Лента A2: липкие заголовки дня на непрозрачной подложке, разделитель во всю ширину между событиями одного дня.
 * Догрузка только автоматическая — у конца списка и сама, если список не заполняет экран.
 */
@Composable
internal fun EventHistoryFeed(
    state: EventHistoryState,
    actions: EventHistoryActions,
    layout: EventHistoryLayout,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val dateLabel = rememberCmpDateLabeler()
    val items = state.items
    AutoLoadMore(listState = listState, items = items, tail = state.tail, onLoadMore = actions.onLoadMore)
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().testTag(EVENT_HISTORY_FEED_TAG),
        contentPadding = PaddingValues(bottom = CmpSpacing.space24),
    ) {
        items.forEachIndexed { index, item ->
            when (item) {
                is HistoryListItem.DayHeader -> stickyHeader(
                    key = DAY_KEY + item.firstEventId,
                    contentType = DAY_TYPE,
                ) {
                    DayHeader(text = dateLabel(item.date))
                }

                is HistoryListItem.Event -> item(key = EVENT_KEY + item.id, contentType = EVENT_TYPE) {
                    EventItem(
                        item = item,
                        divider = items.getOrNull(index - 1) is HistoryListItem.Event,
                        selectedId = state.selectedId,
                        layout = layout,
                        actions = actions,
                    )
                }
            }
        }
        item(key = TAIL_KEY) { TailFooter(tail = state.tail, onRetry = actions.onRetry) }
    }
}

// Перезапуск на каждую порцию и смену хвоста: если пришедшее не заполнило экран, просим следующую сразу.
@Composable
private fun AutoLoadMore(
    listState: LazyListState,
    items: ImmutableList<HistoryListItem>,
    tail: HistoryTail,
    onLoadMore: () -> Unit,
) {
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState, items, tail) {
        if (tail != HistoryTail.Idle) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 1 - LOAD_AHEAD
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { currentOnLoadMore() }
    }
}

@Composable
private fun DayHeader(text: String) {
    CmpBox(
        modifier = Modifier
            .fillMaxWidth()
            .background(CmpTheme.colors.backgroundPagePrimary)
            .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space8),
    ) {
        CmpListSectionHeader(text = text)
    }
}

@Composable
private fun EventItem(
    item: HistoryListItem.Event,
    divider: Boolean,
    selectedId: Int?,
    layout: EventHistoryLayout,
    actions: EventHistoryActions,
) {
    val selected = item.id == selectedId
    CmpColumn(modifier = Modifier.fillMaxWidth()) {
        if (divider) CmpDivider()
        when {
            layout.mode == EventDetailsMode.INLINE && selected -> InlineEvent(
                event = item.event,
                onClick = { actions.onEventClick(item.id) },
                actions = actions,
            )

            else -> EventRow(
                event = item.event,
                selected = selected && layout.mode == EventDetailsMode.PANEL,
                expanded = if (layout.mode == EventDetailsMode.INLINE) false else null,
                onClick = { actions.onEventClick(item.id) },
            )
        }
    }
}

@Composable
private fun InlineEvent(event: HistoryEvent, onClick: () -> Unit, actions: EventHistoryActions) {
    CmpCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CmpSpacing.space8, vertical = CmpSpacing.space4),
    ) {
        EventRow(event = event, selected = false, expanded = true, onClick = onClick)
        EventDetailsInline(event = event, actions = actions)
    }
}

/** [expanded] — `null`: строка не раскрывается на месте (телефон, широкое окно). */
@Composable
internal fun EventRow(event: HistoryEvent, selected: Boolean, expanded: Boolean?, onClick: () -> Unit) {
    val state = when (expanded) {
        true -> stringResource(Strings.string.eventhistory_list_a11y_expanded)
        false -> stringResource(Strings.string.eventhistory_list_a11y_collapsed)
        null -> null
    }
    CmpListItem(
        title = event.title,
        subtitle = event.subtitle,
        flat = true,
        selected = selected,
        titleMaxLines = Int.MAX_VALUE,
        onClick = onClick,
        leading = {
            CmpIconTile(icon = rememberVectorPainter(event.icon.imageVector()), tone = event.category.tileTone)
        },
        trailing = { EventTime(event) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag(EVENT_HISTORY_ROW_TAG)
            .then(if (state != null) Modifier.semantics { stateDescription = state } else Modifier),
    )
}

@Composable
private fun EventTime(event: HistoryEvent) {
    val colors = CmpTheme.colors
    CmpColumn(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
    ) {
        CmpText(
            text = timeText(event.time),
            style = CmpTextStyle.Mono2,
            color = colors.foregroundOnDarkSecondaryDefault,
            maxLines = 1,
        )
        if (event.location != null) {
            CmpIcon(
                icon = CmpIcons.LocationOn,
                contentDescription = stringResource(Strings.string.eventhistory_list_a11y_location),
                tint = colors.foregroundOnDarkSecondaryDefault,
                modifier = Modifier.size(CmpSize.iconS),
            )
        }
    }
}

@Composable
private fun TailFooter(tail: HistoryTail, onRetry: () -> Unit) {
    when (tail) {
        HistoryTail.Idle -> Unit
        is HistoryTail.Loading -> LoadingFooter(loaded = tail.loaded, total = tail.total)
        HistoryTail.Error -> ErrorFooter(onRetry = onRetry)
        HistoryTail.End -> EndFooter()
    }
}

@Composable
internal fun LoadingFooter(loaded: Int, total: Int) {
    CmpRow(
        modifier = Modifier.fillMaxWidth().padding(CmpSpacing.space16),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpCircularProgressIndicator(modifier = Modifier.size(SpinnerSize), strokeWidth = SpinnerStroke)
        CmpText(
            text = stringResource(Strings.string.eventhistory_list_loading_more, loaded, total),
            style = CmpTextStyle.Paragraph3,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
        )
    }
}

@Composable
private fun ErrorFooter(onRetry: () -> Unit) {
    CmpStateBox(
        icon = CmpIcons.ErrorOutline,
        title = stringResource(Strings.string.eventhistory_more_title),
        text = stringResource(Strings.string.eventhistory_more_error),
        tone = CmpStateTone.Error,
        compact = true,
        modifier = Modifier.fillMaxWidth(),
    ) {
        CmpButton(
            text = stringResource(Strings.string.eventhistory_list_btn_retry),
            onClick = onRetry,
            type = CmpButtonType.Secondary,
            icon = CmpIcons.Replay,
            modifier = Modifier.testTag(EVENT_HISTORY_MORE_RETRY_TAG),
        )
    }
}

@Composable
private fun EndFooter() {
    CmpColumn(modifier = Modifier.fillMaxWidth()) {
        CmpDivider()
        CmpText(
            text = stringResource(Strings.string.eventhistory_list_msg_journal_end),
            style = CmpTextStyle.Paragraph3,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(CmpSpacing.space16),
        )
    }
}
