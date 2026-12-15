package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.filter
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_btn_pick_vehicle
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_error_load
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_label_how_others
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_loading_more
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_msg_empty
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_msg_no_vehicle
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_title_empty
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_title_no_vehicle
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.scroll.CmpPullToRefreshBox
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateBox
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateTone
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.reason
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.subcomponents.MapCard
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.subcomponents.MapCardSkeleton
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.subcomponents.VehicleBlock

/** Список карт авто; [showVehicle] — блок авто над списком (вкладка «Карты»). */
@Composable
internal fun CommunityMapsBody(
    state: CommunityMapsState,
    actions: CommunityMapsActions,
    showVehicle: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    selectedMapId: Int? = null,
) {
    when (val vehicle = state.vehicle) {
        MapsVehicle.Loading -> CmpBox(modifier = modifier.fillMaxSize())

        MapsVehicle.None -> CmpColumn(modifier = modifier.fillMaxSize().padding(contentPadding)) {
            CmpStateBox(
                icon = CmpIcons.DirectionsCar,
                title = stringResource(Strings.string.communitymaps_maps_title_no_vehicle),
                text = stringResource(Strings.string.communitymaps_maps_msg_no_vehicle),
            ) {
                CmpButton(
                    text = stringResource(Strings.string.communitymaps_maps_btn_pick_vehicle),
                    onClick = actions.onChangeVehicle,
                    type = CmpButtonType.Accent,
                    icon = CmpIcons.List,
                    modifier = Modifier.testTag(CommunityMapsTags.PICK_VEHICLE),
                )
            }
        }

        is MapsVehicle.Selected -> MapsList(
            vehicle = vehicle,
            list = state.list,
            actions = actions,
            showVehicle = showVehicle,
            contentPadding = contentPadding,
            selectedMapId = selectedMapId,
            modifier = modifier,
        )
    }
}

@Suppress("LongParameterList") // разметка списка: всё приходит из CommunityMapsBody
@Composable
private fun MapsList(
    vehicle: MapsVehicle.Selected,
    list: MapsList,
    actions: CommunityMapsActions,
    showVehicle: Boolean,
    contentPadding: PaddingValues,
    selectedMapId: Int?,
    modifier: Modifier,
) {
    val listState = rememberLazyListState()
    NearEndEffect(listState, list.canLoadMore, actions.onLoadMore)
    val maps = list.maps
    val itemModifier = Modifier.widthIn(max = ListMaxWidth).fillMaxWidth()
    CmpPullToRefreshBox(
        isRefreshing = maps is LCEState.Content && maps.isUpdating,
        onRefresh = actions.onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = CmpSpacing.space16,
                end = CmpSpacing.space16,
                top = contentPadding.calculateTopPadding() + CmpSpacing.space16,
                bottom = contentPadding.calculateBottomPadding() + CmpSpacing.space24,
            ),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showVehicle) {
                item(key = VEHICLE_KEY) { VehicleBlock(vehicle, actions.onChangeVehicle, itemModifier) }
            }
            when (maps) {
                LCEState.None, LCEState.Loading -> items(SKELETONS) { MapCardSkeleton(itemModifier) }

                is LCEState.Error -> item(key = ERROR_KEY) { LoadError(maps.error, actions.onRetry, itemModifier) }

                is LCEState.Content -> if (maps.content.isEmpty()) {
                    item(key = EMPTY_KEY) {
                        CmpStateBox(
                            icon = CmpIcons.Map,
                            title = stringResource(Strings.string.communitymaps_maps_title_empty),
                            text = stringResource(Strings.string.communitymaps_maps_msg_empty),
                            modifier = itemModifier,
                        )
                    }
                } else {
                    item(key = LABEL_KEY) {
                        CmpText(
                            text = stringResource(Strings.string.communitymaps_maps_label_how_others, vehicle.title),
                            style = CmpTextStyle.Headline3,
                            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                            modifier = itemModifier.padding(top = CmpSpacing.space4),
                        )
                    }
                    items(maps.content, key = { it.id }) { map ->
                        MapCard(
                            map = map,
                            onClick = { actions.onOpenMap(map.id) },
                            selected = map.id == selectedMapId,
                            modifier = itemModifier,
                        )
                    }
                    footer(list, actions.onRetryMore, itemModifier)
                }
            }
        }
    }
}

private fun LazyListScope.footer(list: MapsList, onRetryMore: () -> Unit, modifier: Modifier) {
    val error = list.moreError
    when {
        list.loadingMore -> item(key = FOOTER_KEY) { LoadingMore(modifier) }

        error != null -> item(key = FOOTER_KEY) {
            LoadError(error, onRetryMore, modifier, CommunityMapsTags.RETRY_MORE)
        }
    }
}

@Composable
private fun LoadingMore(modifier: Modifier) {
    CmpRow(
        modifier = modifier.padding(vertical = CmpSpacing.space16),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpCircularProgressIndicator(modifier = Modifier.size(CmpSize.iconM), strokeWidth = SpinnerStroke)
        CmpText(
            text = stringResource(Strings.string.communitymaps_maps_loading_more),
            style = CmpTextStyle.Paragraph2,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
        )
    }
}

@Composable
private fun LoadError(
    error: CommunityMapsError,
    onRetry: () -> Unit,
    modifier: Modifier,
    retryTag: String = CommunityMapsTags.RETRY,
) {
    CmpStateBox(
        icon = CmpIcons.CloudOff,
        title = stringResource(Strings.string.communitymaps_maps_error_load),
        text = error.reason(),
        tone = CmpStateTone.Error,
        compact = true,
        modifier = modifier,
    ) {
        CmpButton(
            text = stringResource(Strings.string.communitymaps_common_btn_retry),
            onClick = onRetry,
            type = CmpButtonType.Secondary,
            size = CmpButtonSize.M,
            icon = CmpIcons.Refresh,
            modifier = Modifier.testTag(retryTag),
        )
    }
}

/** Догрузка заранее, за несколько карточек до конца списка. */
@Composable
private fun NearEndEffect(listState: LazyListState, enabled: Boolean, onNearEnd: () -> Unit) {
    val currentOnNearEnd by rememberUpdatedState(onNearEnd)
    val nearEnd by remember(listState) {
        derivedStateOf {
            val layout = listState.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            lastVisible >= layout.totalItemsCount - NEAR_END_ITEMS
        }
    }
    LaunchedEffect(listState, enabled) {
        if (enabled) snapshotFlow { nearEnd }.filter { it }.collect { currentOnNearEnd() }
    }
}

private val ListMaxWidth = 720.dp
private val SpinnerStroke = 3.dp
private const val SKELETONS = 4
private const val NEAR_END_ITEMS = 3
private const val VEHICLE_KEY = "vehicle"
private const val ERROR_KEY = "error"
private const val EMPTY_KEY = "empty"
private const val LABEL_KEY = "label"
private const val FOOTER_KEY = "footer"
