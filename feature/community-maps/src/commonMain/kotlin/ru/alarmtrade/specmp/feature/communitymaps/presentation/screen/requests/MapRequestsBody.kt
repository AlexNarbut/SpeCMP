package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_btn_new
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_error_load
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_label_all
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_label_needs_action
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_label_others
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_msg_empty
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_msg_offline
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_title_empty
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.scroll.CmpPullToRefreshBox
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateBox
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateTone
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.reason
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.subcomponents.MapRequestCard
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.subcomponents.MapRequestCardSkeleton

/**
 * Содержимое вкладки «Мои заявки». [wide] — «Новая заявка» кнопкой над списком; на телефоне она — FAB хоста,
 * под который у списка оставлен отступ.
 */
@Composable
internal fun MapRequestsBody(
    state: MapRequestsState,
    actions: MapRequestsActions,
    wide: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    selectedId: Int? = null,
) {
    val itemModifier = Modifier.widthIn(max = ListMaxWidth).fillMaxWidth()
    val padding = PaddingValues(
        start = CmpSpacing.space16,
        end = CmpSpacing.space16,
        top = contentPadding.calculateTopPadding() + CmpSpacing.space12,
        bottom = contentPadding.calculateBottomPadding() + if (wide) CmpSpacing.space24 else FabClearance,
    )
    when (val requests = state.requests) {
        LCEState.None, LCEState.Loading -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            horizontalAlignment = Alignment.CenterHorizontally,
            userScrollEnabled = false,
        ) {
            items(SKELETONS) { MapRequestCardSkeleton(itemModifier) }
        }

        is LCEState.Error -> CmpColumn(modifier = modifier.fillMaxSize().padding(padding)) {
            LoadError(requests.error, actions.onRetry)
        }

        is LCEState.Content -> CmpPullToRefreshBox(
            isRefreshing = requests.isUpdating,
            onRefresh = actions.onRefresh,
            modifier = modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = padding,
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val onCreate = actions.onCreate
                if (wide && onCreate != null && !requests.content.isEmpty) {
                    item(key = NEW_KEY) { NewRequestButton(onCreate, itemModifier) }
                }
                if (state.offline) {
                    item(key = OFFLINE_KEY) { OfflineBanner(actions.onRetry, itemModifier) }
                }
                if (requests.content.isEmpty) {
                    item(key = EMPTY_KEY) { Empty(actions.onCreate, itemModifier) }
                } else {
                    groups(requests.content, actions.onOpen, selectedId, itemModifier)
                }
            }
        }
    }
}

private fun LazyListScope.groups(
    groups: MapRequestGroups,
    onOpen: ((Int) -> Unit)?,
    selectedId: Int?,
    modifier: Modifier,
) {
    val needsAction = groups.needsAction
    if (needsAction.isNotEmpty()) {
        item(key = NEEDS_ACTION_KEY) {
            GroupTitle(
                stringResource(Strings.string.communitymaps_requests_label_needs_action, needsAction.size),
                modifier,
            )
        }
        cards(needsAction, onOpen, selectedId, modifier)
    }
    if (groups.others.isNotEmpty()) {
        item(key = OTHERS_KEY) {
            GroupTitle(
                stringResource(
                    if (needsAction.isEmpty()) {
                        Strings.string.communitymaps_requests_label_all
                    } else {
                        Strings.string.communitymaps_requests_label_others
                    },
                ),
                modifier,
            )
        }
        cards(groups.others, onOpen, selectedId, modifier)
    }
}

private fun LazyListScope.cards(
    requests: List<MapRequest>,
    onOpen: ((Int) -> Unit)?,
    selectedId: Int?,
    modifier: Modifier,
) {
    items(requests, key = { it.id }) { request ->
        MapRequestCard(
            request = request,
            onClick = onOpen?.let { open -> { open(request.id) } },
            selected = request.id == selectedId,
            modifier = modifier,
        )
    }
}

@Composable
private fun GroupTitle(text: String, modifier: Modifier) {
    CmpText(
        text = text,
        style = CmpTextStyle.Headline3,
        color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
        modifier = modifier.padding(top = CmpSpacing.space8),
    )
}

@Composable
private fun NewRequestButton(onCreate: () -> Unit, modifier: Modifier) {
    CmpButton(
        text = stringResource(Strings.string.communitymaps_requests_btn_new),
        onClick = onCreate,
        type = CmpButtonType.Accent,
        icon = CmpIcons.Add,
        fullWidth = true,
        modifier = modifier.testTag(CommunityMapsTags.NEW_REQUEST),
    )
}

@Composable
private fun OfflineBanner(onRetry: () -> Unit, modifier: Modifier) {
    CmpBanner(
        text = stringResource(Strings.string.communitymaps_requests_msg_offline),
        tone = CmpBannerTone.Warning,
        icon = CmpIcons.CloudOff,
        actionLabel = stringResource(Strings.string.communitymaps_common_btn_retry),
        onAction = onRetry,
        compact = true,
        modifier = modifier,
    )
}

@Composable
private fun Empty(onCreate: (() -> Unit)?, modifier: Modifier) {
    CmpStateBox(
        icon = CmpIcons.AddLocationAlt,
        title = stringResource(Strings.string.communitymaps_requests_title_empty),
        text = stringResource(Strings.string.communitymaps_requests_msg_empty),
        modifier = modifier.padding(top = CmpSpacing.space32),
    ) {
        if (onCreate != null) {
            CmpButton(
                text = stringResource(Strings.string.communitymaps_requests_btn_new),
                onClick = onCreate,
                type = CmpButtonType.Accent,
                icon = CmpIcons.Add,
                modifier = Modifier.testTag(CommunityMapsTags.NEW_REQUEST),
            )
        }
    }
}

@Composable
private fun LoadError(error: CommunityMapsError, onRetry: () -> Unit) {
    CmpStateBox(
        icon = CmpIcons.CloudOff,
        title = stringResource(Strings.string.communitymaps_requests_error_load),
        text = error.reason(),
        tone = CmpStateTone.Error,
        modifier = Modifier.padding(top = CmpSpacing.space32),
    ) {
        CmpButton(
            text = stringResource(Strings.string.communitymaps_common_btn_retry),
            onClick = onRetry,
            type = CmpButtonType.Secondary,
            icon = CmpIcons.Refresh,
            modifier = Modifier.testTag(CommunityMapsTags.REQUESTS_RETRY),
        )
    }
}

private val ListMaxWidth = 720.dp
private val FabClearance = 104.dp
private const val SKELETONS = 4
private const val NEW_KEY = "new"
private const val OFFLINE_KEY = "offline"
private const val EMPTY_KEY = "empty"
private const val NEEDS_ACTION_KEY = "needs_action"
private const val OTHERS_KEY = "others"
