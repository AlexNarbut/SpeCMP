package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.subcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_empty_msg
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_empty_title
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_link_msg_empty
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_link_msg_list
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_link_title
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_list_btn_refresh
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_list_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_load_error
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_load_title
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_wait_msg
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_wait_title
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpSkeleton
import ru.alarmtrade.specmp.core.ui.view.scroll.CmpPullToRefreshBox
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateArea
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateContent
import ru.alarmtrade.specmp.core.ui.view.state.CmpStatePlaque
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateScene
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventDetailsMode
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryActions
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryLayout
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryState
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.HistoryConnection
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.HistoryTail

internal const val EVENT_HISTORY_RETRY_TAG = "eventhistory_retry"

private const val SKELETON_SUBTITLE_SHARE = 0.6f
private val InlineMaxWidth = 720.dp
private val SkeletonRowWidths = listOf(0.7f, 0.55f, 0.8f, 0.6f, 0.75f, 0.5f)
private val SkeletonTitleHeight = 16.dp
private val SkeletonSubtitleHeight = 12.dp
private val SkeletonTimeWidth = 56.dp
private val SkeletonHeaderWidth = 72.dp

/** Плашка связи и состояние первой загрузки; список — [EventHistoryFeed]. Высокое окно — колонка до 720 dp. */
@Composable
internal fun EventHistoryBody(
    state: EventHistoryState,
    actions: EventHistoryActions,
    layout: EventHistoryLayout,
    listState: LazyListState,
    modifier: Modifier = Modifier,
) {
    val connected = state.connection == HistoryConnection.CONNECTED
    CmpBox(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        val width = if (layout.mode == EventDetailsMode.INLINE) Modifier.widthIn(max = InlineMaxWidth) else Modifier
        CmpColumn(modifier = width.fillMaxSize()) {
            StatusBanners(state = state, onRetry = actions.onRetry)
            CmpStateContent(
                state = state.initial,
                isEmpty = { state.items.isEmpty() },
                showUpdating = false,
                loading = { if (connected) FeedSkeleton(state.tail) else WaitPlaque() },
                error = { _, retrying ->
                    LoadErrorPlaque(onRetry = actions.onRetry.takeIf { connected }, retrying = retrying)
                },
                empty = {
                    EmptyPlaque(
                        onRefresh = actions.onRefresh.takeIf { connected },
                        refreshing = state.refreshing,
                    )
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                FeedWithRefresh(state = state, actions = actions, layout = layout, listState = listState)
            }
        }
    }
}

@Composable
private fun FeedWithRefresh(
    state: EventHistoryState,
    actions: EventHistoryActions,
    layout: EventHistoryLayout,
    listState: LazyListState,
) {
    if (layout.compact) {
        CmpPullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = actions.onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            EventHistoryFeed(state = state, actions = actions, layout = layout, listState = listState)
        }
    } else {
        EventHistoryFeed(state = state, actions = actions, layout = layout, listState = listState)
    }
}

@Composable
private fun StatusBanners(state: EventHistoryState, onRetry: () -> Unit) {
    val updateFailed = (state.initial as? LCEState.Content)?.updateError != null
    val offline = state.connection == HistoryConnection.DISCONNECTED
    if (!offline && !updateFailed) return
    CmpColumn(
        modifier = Modifier.fillMaxWidth().padding(CmpSpacing.space16),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        if (offline) {
            CmpBanner(
                title = stringResource(Strings.string.eventhistory_link_title),
                text = stringResource(
                    if (state.items.isEmpty()) {
                        Strings.string.eventhistory_link_msg_empty
                    } else {
                        Strings.string.eventhistory_link_msg_list
                    },
                ),
                tone = CmpBannerTone.Warning,
                busy = true,
            )
        } else {
            CmpBanner(
                title = stringResource(Strings.string.eventhistory_load_title),
                text = stringResource(Strings.string.eventhistory_load_error),
                tone = CmpBannerTone.Neutral,
                icon = CmpIcons.SyncProblem,
                actionLabel = stringResource(Strings.string.eventhistory_list_btn_retry),
                onAction = onRetry,
            )
        }
    }
}

@Composable
private fun FeedSkeleton(tail: HistoryTail) {
    CmpColumn(modifier = Modifier.fillMaxWidth().padding(vertical = CmpSpacing.space8)) {
        if (tail is HistoryTail.Loading) LoadingFooter(loaded = tail.loaded, total = tail.total)
        CmpSkeleton(
            modifier = Modifier
                .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space8)
                .width(SkeletonHeaderWidth)
                .height(SkeletonSubtitleHeight),
        )
        SkeletonRowWidths.forEach { fraction ->
            CmpRow(
                modifier = Modifier.fillMaxWidth().padding(
                    horizontal = CmpSpacing.space16,
                    vertical = CmpSpacing.space8,
                ),
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CmpSkeleton(
                    modifier = Modifier.size(CmpSize.touchMin),
                    shape = RoundedCornerShape(CmpRadius.cardSmall),
                )
                CmpColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
                ) {
                    CmpSkeleton(modifier = Modifier.fillMaxWidth(fraction).height(SkeletonTitleHeight))
                    CmpSkeleton(
                        modifier = Modifier.fillMaxWidth(
                            fraction * SKELETON_SUBTITLE_SHARE,
                        ).height(SkeletonSubtitleHeight),
                    )
                }
                CmpSkeleton(modifier = Modifier.width(SkeletonTimeWidth).height(SkeletonSubtitleHeight))
            }
        }
    }
}

@Composable
private fun WaitPlaque() {
    CmpStateArea {
        CmpStatePlaque(
            scene = CmpStateScene.ErrorRemote,
            onAction = null,
            title = stringResource(Strings.string.eventhistory_wait_title),
            text = stringResource(Strings.string.eventhistory_wait_msg),
        )
    }
}

@Composable
private fun LoadErrorPlaque(onRetry: (() -> Unit)?, retrying: Boolean) {
    CmpStateArea {
        CmpStatePlaque(
            scene = CmpStateScene.ErrorRemote,
            onAction = onRetry,
            title = stringResource(Strings.string.eventhistory_load_title),
            text = stringResource(Strings.string.eventhistory_load_error),
            actionText = stringResource(Strings.string.eventhistory_list_btn_retry),
            actionLoading = retrying,
            actionModifier = Modifier.testTag(EVENT_HISTORY_RETRY_TAG),
        )
    }
}

@Composable
private fun EmptyPlaque(onRefresh: (() -> Unit)?, refreshing: Boolean) {
    CmpStateArea {
        CmpStatePlaque(
            scene = CmpStateScene.Empty,
            onAction = onRefresh,
            title = stringResource(Strings.string.eventhistory_empty_title),
            text = stringResource(Strings.string.eventhistory_empty_msg),
            actionText = stringResource(Strings.string.eventhistory_list_btn_refresh),
            actionLoading = refreshing,
        )
    }
}
