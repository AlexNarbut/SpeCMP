package ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.mine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.common_state_msg_failure
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_label_updated
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_a11y_clear
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_btn_create
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_btn_delete
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_btn_open
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_btn_reset_filter
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_error_title
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_format_copy_name
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_title
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_item_cloud
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_item_file
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_item_scratch
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_item_unit
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_item_unit_none
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_item_unit_view
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_subtitle_cloud
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_subtitle_file
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_subtitle_scratch
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_subtitle_unit
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_subtitle_unit_busy
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_subtitle_unit_none
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_subtitle_unit_view
import ru.alarmtrade.specmp.core.localization.resources.configurator_create_title
import ru.alarmtrade.specmp.core.localization.resources.configurator_delete_msg
import ru.alarmtrade.specmp.core.localization.resources.configurator_delete_title
import ru.alarmtrade.specmp.core.localization.resources.configurator_detail_label_created
import ru.alarmtrade.specmp.core.localization.resources.configurator_detail_msg_no_description
import ru.alarmtrade.specmp.core.localization.resources.configurator_empty_msg
import ru.alarmtrade.specmp.core.localization.resources.configurator_empty_title
import ru.alarmtrade.specmp.core.localization.resources.configurator_menu_item_copy
import ru.alarmtrade.specmp.core.localization.resources.configurator_menu_item_delete
import ru.alarmtrade.specmp.core.localization.resources.configurator_menu_item_rename
import ru.alarmtrade.specmp.core.localization.resources.configurator_menu_item_replace_unit
import ru.alarmtrade.specmp.core.localization.resources.configurator_menu_item_save_file
import ru.alarmtrade.specmp.core.localization.resources.configurator_menu_item_write
import ru.alarmtrade.specmp.core.localization.resources.configurator_menu_subtitle_other_model
import ru.alarmtrade.specmp.core.localization.resources.configurator_menu_subtitle_unit_busy
import ru.alarmtrade.specmp.core.localization.resources.configurator_mine_msg_empty_pick
import ru.alarmtrade.specmp.core.localization.resources.configurator_mine_msg_empty_pick_all
import ru.alarmtrade.specmp.core.localization.resources.configurator_mine_placeholder_search
import ru.alarmtrade.specmp.core.localization.resources.configurator_mine_title
import ru.alarmtrade.specmp.core.localization.resources.configurator_mine_title_empty_pick
import ru.alarmtrade.specmp.core.localization.resources.configurator_mine_title_empty_pick_all
import ru.alarmtrade.specmp.core.localization.resources.configurator_mine_value_all_models
import ru.alarmtrade.specmp.core.localization.resources.configurator_nothing_msg
import ru.alarmtrade.specmp.core.localization.resources.configurator_nothing_title
import ru.alarmtrade.specmp.core.localization.resources.configurator_unit_label_from
import ru.alarmtrade.specmp.core.localization.resources.configurator_unit_title_form
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpFloatingActionButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.chip.CmpChip
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHost
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.input.CmpSearchField
import ru.alarmtrade.specmp.core.ui.view.input.hideKeyboardOnScroll
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpFlowRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.cmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.menu.CmpDropdownMenu
import ru.alarmtrade.specmp.core.ui.view.menu.CmpDropdownMenuItem
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateContent
import ru.alarmtrade.specmp.core.ui.view.state.CmpStatePlaque
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateScene
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.configurator.domain.model.LocalConfiguration
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.ConfiguratorTestTags
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.BusyOverlay
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.HeaderScrollList
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.ListDetailPane
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.ListDetailWideFrom
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.ListStateArea
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.LoadErrorPlaque
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.MineCard
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.SelectConfigurationPlaque
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.SkeletonCards
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.rememberDateTimeText
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ConfiguratorError
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ModelOption
import ru.alarmtrade.specmp.feature.device.presentation.core.components.ConfigurationInfoDialog
import ru.alarmtrade.specmp.feature.device.presentation.core.components.ConfigurationOptionRow
import ru.alarmtrade.specmp.feature.device.presentation.core.components.ConfigurationOptionsPanel
import ru.alarmtrade.specmp.feature.device.presentation.core.components.ModelBadge
import ru.alarmtrade.specmp.feature.device.presentation.core.components.ReplaceWithUnitDialog
import ru.alarmtrade.specmp.feature.device.presentation.core.components.UnitSettingsProgressDialog
import ru.alarmtrade.specmp.feature.device.presentation.core.components.UnitSettingsReadErrorDialog

@Composable
internal fun MineScreen(state: MineState, actions: MineActions, snackbarHostState: CmpSnackbarHostState) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wide = maxWidth >= ListDetailWideFrom
        val lowHeight = cmpWindowSize.isLowHeight
        val twoPane = wide && !lowHeight
        CmpScaffold(
            topBar = {
                CmpTopAppBar(
                    title = stringResource(
                        if (state.pickMode) {
                            Strings.string.configurator_mine_title
                        } else {
                            Strings.string.configurator_common_title
                        },
                    ),
                    navigationIcon = {
                        CmpIconButton(
                            onClick = actions.onBack,
                            icon = CmpIcons.ArrowBack,
                            contentDescription = stringResource(Strings.string.configurator_common_a11y_back),
                        )
                    },
                    actions = {
                        if (wide && !state.pickMode) {
                            CmpButton(
                                text = stringResource(Strings.string.configurator_common_btn_create),
                                onClick = actions.onCreateRequest,
                                icon = CmpIcons.Add,
                                size = CmpButtonSize.S,
                                modifier = Modifier.padding(end = CmpSpacing.space16)
                                    .testTag(ConfiguratorTestTags.CREATE),
                                type = CmpButtonType.Accent,
                            )
                        }
                    },
                )
            },
            floatingActionButton = {
                if (!wide && !state.pickMode) CreateFab(actions.onCreateRequest)
            },
            snackbarHost = { CmpSnackbarHost(hostState = snackbarHostState) },
        ) { padding ->
            ListDetailPane(
                wide = twoPane,
                listWidthDp = state.listWidthDp,
                onListWidthChange = actions.onListWidthChange,
                detail = { MineDetail(state, actions) },
                modifier = Modifier.padding(padding),
            ) {
                if (lowHeight) {
                    MineScrolling(state, actions)
                } else {
                    MineToolbar(state, actions)
                    MineContent(state, actions, twoPane = twoPane, fab = !wide)
                }
            }
        }
        MineDialogs(state, actions, wide)
        if (state.busy) BusyOverlay()
    }
}

@Composable
private fun CreateFab(onClick: () -> Unit) {
    CmpFloatingActionButton(onClick = onClick, modifier = Modifier.testTag(ConfiguratorTestTags.CREATE)) {
        CmpRow(
            modifier = Modifier.padding(start = CmpSpacing.space16, end = CmpSpacing.space20),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        ) {
            CmpIcon(icon = CmpIcons.Add, contentDescription = null, modifier = Modifier.size(CmpSize.iconM))
            CmpText(
                text = stringResource(Strings.string.configurator_common_btn_create),
                style = CmpTextStyle.Headline3,
            )
        }
    }
}

@Composable
private fun MineToolbar(state: MineState, actions: MineActions, bottom: Dp = CmpSpacing.space8) {
    CmpColumn(
        modifier = Modifier.fillMaxWidth().padding(
            start = CmpSpacing.screenPaddingH,
            end = CmpSpacing.screenPaddingH,
            top = CmpSpacing.space4,
            bottom = bottom,
        ),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        CmpSearchField(
            value = state.query,
            onValueChange = actions.onQueryChange,
            placeholder = stringResource(Strings.string.configurator_mine_placeholder_search),
            clearContentDescription = stringResource(Strings.string.configurator_common_a11y_clear),
            modifier = Modifier.fillMaxWidth().testTag(ConfiguratorTestTags.SEARCH),
        )
        ModelFilterChip(
            models = state.models,
            selected = state.modelFilter,
            selectedName = state.modelFilterName,
            onSelect = actions.onModelFilter,
        )
    }
}

@Composable
internal fun ModelFilterChip(
    models: List<ModelOption>,
    selected: String?,
    selectedName: String?,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val clear = stringResource(Strings.string.configurator_common_a11y_clear)
    CmpBox {
        CmpChip(
            text = selectedName ?: selected ?: stringResource(Strings.string.configurator_mine_value_all_models),
            onClick = { expanded = true },
            selected = selected != null,
            onClear = selected?.let { { onSelect(null) } },
            clearContentDescription = clear,
            dropdown = selected == null,
            modifier = Modifier.testTag(ConfiguratorTestTags.MODEL_FILTER),
        )
        CmpDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            CmpDropdownMenuItem(
                text = stringResource(Strings.string.configurator_mine_value_all_models),
                selected = selected == null,
                onClick = {
                    expanded = false
                    onSelect(null)
                },
            )
            models.forEach { model ->
                CmpDropdownMenuItem(
                    text = model.name,
                    selected = model.systemName == selected,
                    onClick = {
                        expanded = false
                        onSelect(model.systemName)
                    },
                )
            }
        }
    }
}

/** Низкое окно: поиск и фильтр прокручиваются вместе со списком или плашкой. */
@Composable
private fun MineScrolling(state: MineState, actions: MineActions) {
    val listState = rememberLazyListState()
    val list = state.list
    val showList = list is LCEState.Content && !state.isListEmpty(list.content) && state.filtered.isNotEmpty()
    val shown = state.filtered.take(state.shown)
    val hasMore = shown.size < state.filtered.size
    if (showList) LoadMoreEffect(listState, hasMore, actions.onLoadMore)
    val dateText = rememberDateTimeText()
    HeaderScrollList(
        header = { MineToolbar(state, actions, bottom = 0.dp) },
        state = if (showList) {
            null
        } else {
            { viewport -> MineContent(state, actions, twoPane = false, fab = false, areaMinHeight = viewport) }
        },
        listState = listState,
    ) {
        mineItems(
            state = state,
            shown = shown,
            hasMore = hasMore,
            actions = actions,
            twoPane = false,
            dateText = dateText,
            itemModifier = Modifier.padding(horizontal = CmpSpacing.screenPaddingH),
        )
    }
}

private fun MineState.isListEmpty(all: List<LocalConfiguration>) =
    all.isEmpty() || (pickMode && filtered.isEmpty() && query.isBlank())

@Composable
private fun MineContent(
    state: MineState,
    actions: MineActions,
    twoPane: Boolean,
    fab: Boolean,
    areaMinHeight: Dp = Dp.Unspecified,
) {
    CmpStateContent(
        state = state.list,
        error = { error, retrying -> MineError(error, retrying, actions.onRetry, areaMinHeight) },
        modifier = Modifier.fillMaxSize(),
        isEmpty = state::isListEmpty,
        loading = { SkeletonCards(SKELETON_ROWS) },
        empty = { EmptyState(state, actions, areaMinHeight) },
    ) {
        val items = state.filtered
        if (items.isEmpty()) {
            ListStateArea(areaMinHeight) {
                CmpStatePlaque(
                    scene = CmpStateScene.NotFound,
                    onAction = actions.onResetFilter,
                    title = stringResource(Strings.string.configurator_nothing_title),
                    text = stringResource(Strings.string.configurator_nothing_msg),
                    actionText = stringResource(Strings.string.configurator_common_btn_reset_filter),
                )
            }
        } else {
            MineList(state, items, actions, twoPane = twoPane, fab = fab)
        }
    }
}

@Composable
private fun MineError(error: ConfiguratorError, retrying: Boolean, onRetry: () -> Unit, areaMinHeight: Dp) {
    ListStateArea(areaMinHeight) {
        LoadErrorPlaque(
            error = error,
            title = Strings.string.configurator_common_error_title,
            fallback = Strings.string.common_state_msg_failure,
            retrying = retrying,
            onRetry = onRetry,
            scene = CmpStateScene.ErrorLocal,
            retryTag = ConfiguratorTestTags.RETRY,
        )
    }
}

@Composable
private fun EmptyState(state: MineState, actions: MineActions, areaMinHeight: Dp) {
    ListStateArea(areaMinHeight) {
        if (state.pickMode) {
            val filtered = state.modelFilter != null
            CmpStatePlaque(
                scene = CmpStateScene.NotFound,
                onAction = actions.onResetFilter.takeIf { filtered },
                title = if (filtered) {
                    stringResource(Strings.string.configurator_mine_title_empty_pick, state.modelFilterName.orEmpty())
                } else {
                    stringResource(Strings.string.configurator_mine_title_empty_pick_all)
                },
                text = stringResource(
                    if (filtered) {
                        Strings.string.configurator_mine_msg_empty_pick
                    } else {
                        Strings.string.configurator_mine_msg_empty_pick_all
                    },
                ),
                actionText = stringResource(Strings.string.configurator_common_btn_reset_filter),
            )
        } else {
            CmpStatePlaque(
                scene = CmpStateScene.Empty,
                onAction = null,
                title = stringResource(Strings.string.configurator_empty_title),
                text = stringResource(Strings.string.configurator_empty_msg),
            )
            CmpCard(modifier = Modifier.widthIn(max = CmpSize.stateMaxWidth).fillMaxWidth()) {
                CreateOptions(state, actions, tagged = false)
            }
        }
    }
}

@Composable
private fun ColumnScope.CreateOptions(state: MineState, actions: MineActions, tagged: Boolean) {
    fun Modifier.tag(tag: String) = if (tagged) testTag(tag) else this
    state.unitCreate?.let { unit ->
        val available = unit == UnitAction.AVAILABLE
        val reason = when (unit) {
            UnitAction.NO_UNIT -> stringResource(Strings.string.configurator_create_subtitle_unit_none)
            UnitAction.BUSY -> stringResource(Strings.string.configurator_create_subtitle_unit_busy)
            UnitAction.AVAILABLE, UnitAction.OTHER_MODEL -> null
        }
        ConfigurationOptionRow(
            icon = CmpIcons.AlarmUnit,
            title = state.unit?.let {
                stringResource(Strings.string.configurator_create_item_unit, state.modelName(it.deviceName))
            } ?: stringResource(Strings.string.configurator_create_item_unit_none),
            subtitle = reason ?: stringResource(Strings.string.configurator_create_subtitle_unit),
            onClick = actions.onCreateFromUnit,
            enabled = available,
            modifier = Modifier.tag(ConfiguratorTestTags.CREATE_UNIT),
        )
        ConfigurationOptionRow(
            icon = CmpIcons.Tune,
            title = stringResource(Strings.string.configurator_create_item_unit_view),
            subtitle = reason ?: stringResource(Strings.string.configurator_create_subtitle_unit_view),
            onClick = actions.onViewUnit,
            enabled = available,
            modifier = Modifier.tag(ConfiguratorTestTags.CREATE_UNIT_VIEW),
        )
    }
    ConfigurationOptionRow(
        icon = CmpIcons.Factory,
        title = stringResource(Strings.string.configurator_create_item_scratch),
        subtitle = stringResource(Strings.string.configurator_create_subtitle_scratch),
        onClick = actions.onCreateScratch,
        modifier = Modifier.tag(ConfiguratorTestTags.CREATE_SCRATCH),
    )
    ConfigurationOptionRow(
        icon = CmpIcons.Cloud,
        title = stringResource(Strings.string.configurator_create_item_cloud),
        subtitle = stringResource(Strings.string.configurator_create_subtitle_cloud),
        onClick = actions.onCreateCloud,
        modifier = Modifier.tag(ConfiguratorTestTags.CREATE_CLOUD),
    )
    ConfigurationOptionRow(
        icon = CmpIcons.Description,
        title = stringResource(Strings.string.configurator_create_item_file),
        subtitle = stringResource(Strings.string.configurator_create_subtitle_file),
        onClick = actions.onCreateFile,
        modifier = Modifier.tag(ConfiguratorTestTags.CREATE_FILE),
    )
}

@Composable
private fun MineList(
    state: MineState,
    items: List<LocalConfiguration>,
    actions: MineActions,
    twoPane: Boolean,
    fab: Boolean,
) {
    val listState = rememberLazyListState()
    val dateText = rememberDateTimeText()
    val shown = items.take(state.shown)
    val hasMore = shown.size < items.size
    LoadMoreEffect(listState, hasMore, actions.onLoadMore)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().hideKeyboardOnScroll(),
        contentPadding = PaddingValues(
            start = CmpSpacing.screenPaddingH,
            end = CmpSpacing.screenPaddingH,
            bottom = if (fab) FabClearance else CmpSpacing.screenPaddingBottom,
        ),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
    ) {
        mineItems(state, shown, hasMore, actions, twoPane, dateText)
    }
}

@Composable
private fun LoadMoreEffect(listState: LazyListState, hasMore: Boolean, onLoadMore: () -> Unit) {
    val loadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(listState, hasMore) {
        if (!hasMore) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .distinctUntilChanged()
            .collect { last -> if (last >= listState.layoutInfo.totalItemsCount - LOAD_MORE_AHEAD) loadMore() }
    }
}

@Suppress("LongParameterList")
private fun LazyListScope.mineItems(
    state: MineState,
    shown: List<LocalConfiguration>,
    hasMore: Boolean,
    actions: MineActions,
    twoPane: Boolean,
    dateText: (LocalDateTime) -> String,
    itemModifier: Modifier = Modifier,
) {
    items(shown, key = { it.id }) { item ->
        MineCard(
            item = item,
            modelName = state.modelName(item.deviceName),
            selected = twoPane && item.id == state.selectedId,
            dateText = dateText,
            onClick = { if (twoPane && !state.pickMode) actions.onSelect(item.id) else actions.onOpen(item) },
            onMenu = if (state.pickMode) null else ({ actions.onMenu(item) }),
            modifier = itemModifier,
        )
    }
    if (hasMore) {
        item(key = "more") {
            CmpBox(
                modifier = Modifier.fillMaxWidth().padding(CmpSpacing.space8),
                contentAlignment = Alignment.Center,
            ) {
                CmpCircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun MineDetail(state: MineState, actions: MineActions) {
    val colors = CmpTheme.colors
    val item = state.selected
    if (item == null) {
        if (state.list !is LCEState.Content || state.filtered.isEmpty()) return
        SelectConfigurationPlaque()
        return
    }
    val dateText = rememberDateTimeText()
    val copyName = stringResource(Strings.string.configurator_common_format_copy_name, item.name)
    CmpColumn(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = CmpSpacing.screenPaddingHMedium, vertical = CmpSpacing.space24),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
    ) {
        ModelBadge(state.modelName(item.deviceName))
        CmpText(text = item.name, style = CmpTextStyle.Headline1)
        CmpFlowRow(
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        ) {
            CmpText(
                text = stringResource(Strings.string.configurator_card_label_updated, dateText(item.updated)),
                style = CmpTextStyle.Paragraph2,
                color = colors.foregroundOnDarkSecondaryDefault,
            )
            CmpText(
                text = stringResource(Strings.string.configurator_detail_label_created, dateText(item.created)),
                style = CmpTextStyle.Paragraph2,
                color = colors.foregroundOnDarkSecondaryDefault,
            )
        }
        CmpText(
            text = item.description.ifBlank { stringResource(Strings.string.configurator_detail_msg_no_description) },
            style = CmpTextStyle.Paragraph1,
            color = if (item.description.isBlank()) {
                colors.foregroundOnDarkSecondaryDefault
            } else {
                colors.foregroundOnDarkPrimaryDefault
            },
        )
        CmpFlowRow(
            modifier = Modifier.padding(top = CmpSpacing.space8),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        ) {
            CmpButton(
                text = stringResource(Strings.string.configurator_common_btn_open),
                onClick = { actions.onOpen(item) },
                icon = CmpIcons.Tune,
                size = CmpButtonSize.M,
                modifier = Modifier.testTag(ConfiguratorTestTags.OPEN),
                type = CmpButtonType.Accent,
            )
            if (state.canWrite) {
                CmpButton(
                    text = stringResource(Strings.string.configurator_menu_item_write),
                    onClick = { actions.onWrite(item) },
                    type = CmpButtonType.Secondary,
                    icon = CmpIcons.Upload,
                    size = CmpButtonSize.M,
                )
            }
            CmpButton(
                text = stringResource(Strings.string.configurator_menu_item_save_file),
                onClick = { actions.onExport(item) },
                type = CmpButtonType.Secondary,
                icon = CmpIcons.Description,
                size = CmpButtonSize.M,
            )
        }
        CmpDivider()
        CmpFlowRow(
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        ) {
            CmpButton(
                text = stringResource(Strings.string.configurator_menu_item_rename),
                onClick = { actions.onRenameRequest(item) },
                type = CmpButtonType.Tertiary,
                icon = CmpIcons.Edit,
                size = CmpButtonSize.S,
            )
            CmpButton(
                text = stringResource(Strings.string.configurator_menu_item_copy),
                onClick = { actions.onCopy(item, copyName) },
                type = CmpButtonType.Tertiary,
                icon = CmpIcons.ContentCopy,
                size = CmpButtonSize.S,
            )
            state.unitReplace(item)?.let { replace ->
                CmpButton(
                    text = stringResource(Strings.string.configurator_menu_item_replace_unit),
                    onClick = { actions.onReplaceRequest(item) },
                    type = CmpButtonType.Tertiary,
                    icon = CmpIcons.Sync,
                    size = CmpButtonSize.S,
                    enabled = replace == UnitAction.AVAILABLE,
                    modifier = Modifier.testTag(ConfiguratorTestTags.DETAIL_REPLACE_UNIT),
                )
            }
            CmpButton(
                text = stringResource(Strings.string.configurator_menu_item_delete),
                onClick = { actions.onDeleteRequest(item) },
                type = CmpButtonType.TertiaryDanger,
                icon = CmpIcons.Delete,
                size = CmpButtonSize.S,
            )
        }
    }
}

@Composable
private fun MineDialogs(state: MineState, actions: MineActions, wide: Boolean) {
    when (val dialog = state.dialog) {
        MineDialog.Create -> ConfigurationOptionsPanel(
            title = stringResource(Strings.string.configurator_create_title),
            wide = wide,
            onDismiss = actions.onDialogDismiss,
        ) {
            CreateOptions(state, actions, tagged = true)
        }

        is MineDialog.Menu -> ItemMenu(dialog.item, state, wide, actions)

        is MineDialog.Rename -> ConfigurationInfoDialog(
            title = stringResource(Strings.string.configurator_menu_item_rename),
            name = dialog.name,
            description = dialog.description,
            deviceName = null,
            onChange = actions.onRenameChange,
            onConfirm = actions.onRenameSubmit,
            onDismiss = actions.onDialogDismiss,
        )

        is MineDialog.Delete -> CmpDialog(
            onDismissRequest = actions.onDialogDismiss,
            title = {
                CmpText(
                    text = stringResource(Strings.string.configurator_delete_title, dialog.item.name),
                    style = CmpTextStyle.Headline1,
                )
            },
            text = {
                CmpText(text = stringResource(Strings.string.configurator_delete_msg), style = CmpTextStyle.Paragraph2)
            },
            confirmButton = {
                CmpButton(
                    text = stringResource(Strings.string.configurator_common_btn_delete),
                    onClick = actions.onDeleteConfirm,
                    type = CmpButtonType.Danger,
                    size = CmpButtonSize.S,
                    modifier = Modifier.testTag(ConfiguratorTestTags.DELETE_CONFIRM),
                )
            },
            dismissButton = {
                CmpButton(
                    text = stringResource(Strings.string.configurator_common_btn_cancel),
                    onClick = actions.onDialogDismiss,
                    type = CmpButtonType.Tertiary,
                    size = CmpButtonSize.S,
                )
            },
        )

        is MineDialog.UnitReading -> UnitSettingsProgressDialog(
            deviceName = state.modelName(dialog.deviceName),
            replacing = dialog.task is UnitTask.Replace,
            onCancel = actions.onUnitCancel.takeUnless { dialog.task is UnitTask.Replace },
        )

        is MineDialog.UnitReadError -> UnitSettingsReadErrorDialog(
            deviceName = state.modelName(dialog.deviceName),
            onRetry = actions.onUnitRetry,
            onDismiss = actions.onDialogDismiss,
        )

        is MineDialog.UnitForm -> ConfigurationInfoDialog(
            title = stringResource(Strings.string.configurator_unit_title_form),
            name = dialog.name,
            description = dialog.description,
            deviceName = null,
            onChange = actions.onUnitFormChange,
            onConfirm = actions.onUnitFormSubmit,
            onDismiss = actions.onDialogDismiss,
            sourceLine = stringResource(
                Strings.string.configurator_unit_label_from,
                state.modelName(dialog.snapshot.deviceName),
            ),
            selectName = true,
        )

        is MineDialog.ReplaceConfirm -> ReplaceWithUnitDialog(
            name = dialog.item.name,
            deviceName = state.modelName(dialog.deviceName),
            onConfirm = actions.onReplaceConfirm,
            onDismiss = actions.onDialogDismiss,
        )

        null -> Unit
    }
}

@Composable
private fun ItemMenu(item: LocalConfiguration, state: MineState, wide: Boolean, actions: MineActions) {
    val copyName = stringResource(Strings.string.configurator_common_format_copy_name, item.name)
    ConfigurationOptionsPanel(title = item.name, wide = wide, onDismiss = actions.onDialogDismiss) {
        ConfigurationOptionRow(
            icon = CmpIcons.Edit,
            title = stringResource(Strings.string.configurator_menu_item_rename),
            subtitle = null,
            onClick = { actions.onRenameRequest(item) },
            modifier = Modifier.testTag(ConfiguratorTestTags.MENU_RENAME),
        )
        ConfigurationOptionRow(
            icon = CmpIcons.ContentCopy,
            title = stringResource(Strings.string.configurator_menu_item_copy),
            subtitle = null,
            onClick = { actions.onCopy(item, copyName) },
            modifier = Modifier.testTag(ConfiguratorTestTags.MENU_COPY),
        )
        ConfigurationOptionRow(
            icon = CmpIcons.Description,
            title = stringResource(Strings.string.configurator_menu_item_save_file),
            subtitle = null,
            onClick = { actions.onExport(item) },
            modifier = Modifier.testTag(ConfiguratorTestTags.MENU_SAVE_FILE),
        )
        if (state.canWrite) {
            ConfigurationOptionRow(
                icon = CmpIcons.Upload,
                title = stringResource(Strings.string.configurator_menu_item_write),
                subtitle = null,
                onClick = { actions.onWrite(item) },
                modifier = Modifier.testTag(ConfiguratorTestTags.MENU_WRITE),
            )
        }
        state.unitReplace(item)?.let { replace ->
            ConfigurationOptionRow(
                icon = CmpIcons.Sync,
                title = stringResource(Strings.string.configurator_menu_item_replace_unit),
                subtitle = when (replace) {
                    UnitAction.OTHER_MODEL -> stringResource(
                        Strings.string.configurator_menu_subtitle_other_model,
                        state.modelName(item.deviceName),
                    )

                    UnitAction.BUSY -> stringResource(Strings.string.configurator_menu_subtitle_unit_busy)

                    UnitAction.AVAILABLE, UnitAction.NO_UNIT -> null
                },
                onClick = { actions.onReplaceRequest(item) },
                enabled = replace == UnitAction.AVAILABLE,
                modifier = Modifier.testTag(ConfiguratorTestTags.MENU_REPLACE_UNIT),
            )
        }
        ConfigurationOptionRow(
            icon = CmpIcons.Delete,
            title = stringResource(Strings.string.configurator_menu_item_delete),
            subtitle = null,
            onClick = { actions.onDeleteRequest(item) },
            modifier = Modifier.testTag(ConfiguratorTestTags.MENU_DELETE),
        )
    }
}

private val FabClearance = CmpSize.iconXxl + CmpSpacing.space32
private const val SKELETON_ROWS = 4
private const val LOAD_MORE_AHEAD = 3
