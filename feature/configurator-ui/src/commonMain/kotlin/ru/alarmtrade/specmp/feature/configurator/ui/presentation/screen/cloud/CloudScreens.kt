package ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.cloud

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_btn_firmware
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_btn_less
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_btn_load
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_btn_more
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_btn_open
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_btn_save_mine
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_btn_select
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_btn_write
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_error
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_label_can
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_msg_can_mismatch
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_title_attachments
import ru.alarmtrade.specmp.core.localization.resources.configurator_card_title_manual
import ru.alarmtrade.specmp.core.localization.resources.configurator_cloud_error
import ru.alarmtrade.specmp.core.localization.resources.configurator_cloud_error_msg
import ru.alarmtrade.specmp.core.localization.resources.configurator_cloud_format_meta
import ru.alarmtrade.specmp.core.localization.resources.configurator_cloud_msg_empty
import ru.alarmtrade.specmp.core.localization.resources.configurator_cloud_msg_empty_all
import ru.alarmtrade.specmp.core.localization.resources.configurator_cloud_title
import ru.alarmtrade.specmp.core.localization.resources.configurator_cloud_title_empty
import ru.alarmtrade.specmp.core.localization.resources.configurator_cloud_value_order_best
import ru.alarmtrade.specmp.core.localization.resources.configurator_cloud_value_order_new
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_btn_close
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_btn_reset_filter
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpActionBar
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpFullScreenDialog
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHost
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.image.CmpAttachmentKind
import ru.alarmtrade.specmp.core.ui.view.image.CmpAttachmentTile
import ru.alarmtrade.specmp.core.ui.view.image.CmpZoomableImage
import ru.alarmtrade.specmp.core.ui.view.input.CmpSegmentedButton
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBreakpoints
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpFlowRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.cmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateArea
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateContent
import ru.alarmtrade.specmp.core.ui.view.state.CmpStatePlaque
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateScene
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListItem
import ru.alarmtrade.specmp.core.ui.view.text.CmpHtmlText
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.configurator.domain.model.AttachmentKind
import ru.alarmtrade.specmp.feature.configurator.domain.model.CloudConfiguration
import ru.alarmtrade.specmp.feature.configurator.domain.model.CloudConfigurationOrder
import ru.alarmtrade.specmp.feature.configurator.domain.model.CloudConfigurationSummary
import ru.alarmtrade.specmp.feature.configurator.domain.model.ConfigurationAttachment
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.ConfiguratorTestTags
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.BusyOverlay
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.CloudItemCard
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.HeaderScrollList
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.ListDetailPane
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.ListDetailWideFrom
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.ListStateArea
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.LoadErrorPlaque
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.OnlyAuthorTag
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.RatingLabel
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.SelectConfigurationPlaque
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.SkeletonCards
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.components.rememberDateTimeText
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.mine.ModelFilterChip
import ru.alarmtrade.specmp.feature.device.presentation.core.components.ConfigurationInfoDialog
import ru.alarmtrade.specmp.feature.device.presentation.core.components.ModelBadge

@Composable
internal fun CloudListScreen(
    state: CloudListState,
    carTitle: String,
    onBack: () -> Unit,
    onOrder: (CloudConfigurationOrder) -> Unit,
    onModelFilter: (String?) -> Unit,
    onRetry: () -> Unit,
    onOpen: (CloudConfigurationSummary) -> Unit,
    onSelect: (Int) -> Unit,
    onListWidthChange: (Int) -> Unit,
    snackbarHostState: CmpSnackbarHostState,
    detail: @Composable (id: Int) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val lowHeight = cmpWindowSize.isLowHeight
        val twoPane = maxWidth >= ListDetailWideFrom && !lowHeight
        CmpScaffold(
            topBar = {
                CmpTopAppBar(
                    title = stringResource(Strings.string.configurator_cloud_title),
                    subtitle = carTitle,
                    navigationIcon = { BackButton(onBack) },
                )
            },
            snackbarHost = { CmpSnackbarHost(hostState = snackbarHostState) },
        ) { padding ->
            ListDetailPane(
                wide = twoPane,
                listWidthDp = state.listWidthDp,
                onListWidthChange = onListWidthChange,
                detail = {
                    val id = state.selectedId
                    if (id != null) {
                        detail(id)
                    } else if (state.hasItems) {
                        SelectConfigurationPlaque()
                    }
                },
                modifier = Modifier.padding(padding),
            ) {
                if (lowHeight) {
                    HeaderScrollList(
                        header = { CloudToolbar(state, onOrder, onModelFilter, bottom = 0.dp) },
                        state = if (state.hasItems) {
                            null
                        } else {
                            { viewport ->
                                CloudListContent(
                                    state = state,
                                    wide = false,
                                    onRetry = onRetry,
                                    onOpen = onOpen,
                                    onSelect = onSelect,
                                    onResetFilter = { onModelFilter(null) },
                                    areaMinHeight = viewport,
                                )
                            }
                        },
                    ) {
                        cloudItems(
                            state = state,
                            twoPane = false,
                            onClick = onOpen,
                            itemModifier = Modifier.padding(horizontal = CmpSpacing.screenPaddingH),
                        )
                    }
                } else {
                    CloudToolbar(state, onOrder, onModelFilter)
                    CloudListContent(state, twoPane, onRetry, onOpen, onSelect, onResetFilter = { onModelFilter(null) })
                }
            }
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    CmpIconButton(
        onClick = onBack,
        icon = CmpIcons.ArrowBack,
        contentDescription = stringResource(Strings.string.configurator_common_a11y_back),
    )
}

@Composable
private fun CloudToolbar(
    state: CloudListState,
    onOrder: (CloudConfigurationOrder) -> Unit,
    onModelFilter: (String?) -> Unit,
    bottom: Dp = CmpSpacing.space8,
) {
    CmpFlowRow(
        modifier = Modifier.fillMaxWidth().padding(
            start = CmpSpacing.screenPaddingH,
            end = CmpSpacing.screenPaddingH,
            top = CmpSpacing.space4,
            bottom = bottom,
        ),
        itemVerticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        val options = listOf(
            stringResource(Strings.string.configurator_cloud_value_order_best),
            stringResource(Strings.string.configurator_cloud_value_order_new),
        )
        CmpSegmentedButton(
            options = options,
            selectedIndex = state.order.ordinal,
            onSelect = { index -> onOrder(CloudConfigurationOrder.entries[index]) },
        )
        if (state.models.size > 1 || state.modelFilter != null) {
            ModelFilterChip(
                models = state.models,
                selected = state.modelFilter,
                selectedName = state.modelFilterName,
                onSelect = onModelFilter,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun CloudListContent(
    state: CloudListState,
    wide: Boolean,
    onRetry: () -> Unit,
    onOpen: (CloudConfigurationSummary) -> Unit,
    onSelect: (Int) -> Unit,
    onResetFilter: () -> Unit,
    areaMinHeight: Dp = Dp.Unspecified,
) {
    CmpStateContent(
        state = state.list,
        error = { error, retrying ->
            ListStateArea(areaMinHeight) {
                LoadErrorPlaque(
                    error = error,
                    title = Strings.string.configurator_cloud_error,
                    fallback = Strings.string.configurator_cloud_error_msg,
                    retrying = retrying,
                    onRetry = onRetry,
                    retryTag = ConfiguratorTestTags.RETRY,
                )
            }
        },
        modifier = Modifier.fillMaxSize(),
        isEmpty = { it.isEmpty() },
        loading = { SkeletonCards(SKELETON_ROWS, cardHeight = CloudSkeletonHeight) },
        empty = {
            ListStateArea(areaMinHeight) {
                CmpStatePlaque(
                    scene = CmpStateScene.Empty,
                    onAction = null,
                    title = stringResource(Strings.string.configurator_cloud_title_empty),
                    text = state.cloudEmptyText(),
                )
            }
        },
    ) {
        if (state.shown.isEmpty()) {
            ListStateArea(areaMinHeight) {
                CmpStatePlaque(
                    scene = CmpStateScene.NotFound,
                    onAction = onResetFilter.takeIf { state.modelFilter != null },
                    title = stringResource(Strings.string.configurator_cloud_title_empty),
                    text = state.cloudEmptyText(),
                    actionText = stringResource(Strings.string.configurator_common_btn_reset_filter),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = CmpSpacing.screenPaddingH,
                    end = CmpSpacing.screenPaddingH,
                    bottom = CmpSpacing.screenPaddingBottom,
                ),
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            ) {
                cloudItems(state, wide, onClick = { item -> if (wide) onSelect(item.id) else onOpen(item) })
            }
        }
    }
}

private val CloudListState.hasItems get() = list is LCEState.Content && shown.isNotEmpty()

@Composable
private fun CloudListState.cloudEmptyText(): String =
    modelFilterName?.let { stringResource(Strings.string.configurator_cloud_msg_empty, it) }
        ?: stringResource(Strings.string.configurator_cloud_msg_empty_all)

private fun LazyListScope.cloudItems(
    state: CloudListState,
    twoPane: Boolean,
    onClick: (CloudConfigurationSummary) -> Unit,
    itemModifier: Modifier = Modifier,
) {
    items(state.shown, key = { it.id }) { item ->
        CloudItemCard(
            item = item,
            modelName = state.modelName(item.deviceName),
            selected = twoPane && item.id == state.selectedId,
            dateText = rememberDateTimeText(),
            onClick = { onClick(item) },
            modifier = itemModifier,
        )
    }
}

/** Пустое действие — кнопки нет. */
@Immutable
internal class CloudCardActions(
    val onRetry: () -> Unit,
    val onDescriptionToggle: () -> Unit,
    val onAttachmentOpen: (ConfigurationAttachment) -> Unit,
    val onViewerClose: () -> Unit,
    val onSaveRequest: () -> Unit,
    val onSaveChange: (String, String) -> Unit,
    val onSaveSubmit: () -> Unit,
    val onSaveDismiss: () -> Unit,
    val onLoad: ((CloudConfiguration) -> Unit)?,
    val onOpenSettings: ((CloudConfiguration) -> Unit)?,
    val onWrite: ((CloudConfiguration) -> Unit)?,
    val onOpenFirmwareUpdate: (() -> Unit)?,
    /** Выбор для быстрого монтажа: [onLoad] — «Выбрать», без «Сохранить в мои». */
    val selectForMount: Boolean = false,
)

@Composable
internal fun CloudCardScreen(
    state: CloudCardState,
    title: String,
    onBack: () -> Unit,
    actions: CloudCardActions,
    snackbarHostState: CmpSnackbarHostState,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxWidth < CmpBreakpoints.Medium
        CmpScaffold(
            topBar = { CmpTopAppBar(title = title, navigationIcon = { BackButton(onBack) }) },
            snackbarHost = { CmpSnackbarHost(hostState = snackbarHostState) },
        ) { padding ->
            CloudCardContent(state, actions, contentPadding = padding, pinnedActions = compact)
        }
    }
}

/** [contentPadding] — отступы каркаса: текст карточки прокручивается под прозрачным топбаром. */
@Composable
internal fun CloudCardContent(
    state: CloudCardState,
    actions: CloudCardActions,
    contentPadding: PaddingValues = PaddingValues(),
    pinnedActions: Boolean = false,
) {
    CmpBox(modifier = Modifier.fillMaxSize()) {
        CmpStateContent(
            state = state.card,
            error = { error, retrying ->
                CmpStateArea(modifier = Modifier.padding(contentPadding)) {
                    LoadErrorPlaque(
                        error = error,
                        title = Strings.string.configurator_card_error,
                        fallback = Strings.string.configurator_cloud_error_msg,
                        retrying = retrying,
                        onRetry = actions.onRetry,
                    )
                }
            },
            modifier = Modifier.fillMaxSize(),
            loading = {
                CmpBox(
                    modifier = Modifier.fillMaxSize().padding(contentPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CmpCircularProgressIndicator()
                }
            },
        ) { card ->
            CardBody(state, card, actions, contentPadding, pinnedActions)
        }
        state.viewer?.let { AttachmentViewer(it, actions.onViewerClose) }
        state.saveForm?.let { form ->
            ConfigurationInfoDialog(
                title = stringResource(Strings.string.configurator_card_btn_save_mine),
                name = form.name,
                description = form.description,
                deviceName = state.card.content?.summary?.deviceName,
                onChange = actions.onSaveChange,
                onConfirm = actions.onSaveSubmit,
                onDismiss = actions.onSaveDismiss,
            )
        }
        if (state.busy) BusyOverlay()
    }
}

@Composable
private fun CardBody(
    state: CloudCardState,
    card: CloudConfiguration,
    actions: CloudCardActions,
    contentPadding: PaddingValues,
    pinnedActions: Boolean,
) {
    val horizontal = if (pinnedActions) CmpSpacing.screenPaddingH else CmpSpacing.screenPaddingHMedium
    val bottomInset = contentPadding.calculateBottomPadding()
    CmpColumn(modifier = Modifier.fillMaxSize()) {
        CmpColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = horizontal,
                    end = horizontal,
                    top = contentPadding.calculateTopPadding() + CmpSpacing.screenPaddingTop,
                    bottom = CmpSpacing.screenPaddingBottom + if (pinnedActions) 0.dp else bottomInset,
                ),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
        ) {
            CardHead(card.summary, state.modelName ?: card.summary.deviceName)
            CardMeta(state, card.summary)
            if (state.canMismatch) CanMismatch(state, actions, fullWidth = pinnedActions)
            if (!pinnedActions) InlineCardActions(state, card, actions)
            CardDescription(state, card, actions)
            CardAttachments(card, actions)
        }
        if (pinnedActions) CmpActionBar { CardActions(state, card, actions) }
    }
}

@Composable
private fun CardHead(summary: CloudConfigurationSummary, modelName: String) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        CmpFlowRow(
            itemVerticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        ) {
            ModelBadge(modelName)
            RatingLabel(summary.rating)
            if (summary.onlyForAuthor) OnlyAuthorTag()
        }
        CmpText(text = summary.name, style = CmpTextStyle.Headline1)
        if (summary.shortDescription.isNotBlank()) {
            CmpText(
                text = summary.shortDescription,
                style = CmpTextStyle.Paragraph1,
                color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            )
        }
    }
}

@Composable
private fun CardMeta(state: CloudCardState, summary: CloudConfigurationSummary) {
    val dateText = rememberDateTimeText()
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
        MetaRow(CmpIcons.DirectionsCar, summary.car.title)
        MetaRow(
            CmpIcons.Person,
            stringResource(Strings.string.configurator_cloud_format_meta, summary.author, dateText(summary.updated)),
        )
        state.canCode?.let { MetaRow(CmpIcons.Memory, stringResource(Strings.string.configurator_card_label_can, it)) }
    }
}

@Composable
private fun MetaRow(icon: CmpIcons, text: String) {
    CmpRow(
        modifier = Modifier.heightIn(min = CmpSize.tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
    ) {
        CmpIcon(
            icon = icon,
            contentDescription = null,
            tint = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            modifier = Modifier.size(CmpSize.iconM),
        )
        CmpText(text = text, style = CmpTextStyle.Paragraph2)
    }
}

@Composable
private fun CanMismatch(state: CloudCardState, actions: CloudCardActions, fullWidth: Boolean) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    CmpColumn(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.errorHighlight, shape)
            .border(CmpBorderWidth.listItem, colors.errorDefault.copy(alpha = ALERT_BORDER_ALPHA), shape)
            .padding(CmpSpacing.space16),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
    ) {
        CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
            CmpIcon(
                icon = CmpIcons.Warning,
                contentDescription = null,
                tint = colors.errorDefault,
                modifier = Modifier.size(CmpSize.iconM),
            )
            CmpText(
                text = stringResource(
                    Strings.string.configurator_card_msg_can_mismatch,
                    state.firmwareCanCode.orEmpty(),
                    state.canCode.orEmpty(),
                ),
                style = CmpTextStyle.Paragraph1,
                color = colors.foregroundOnDarkPrimaryDefault,
            )
        }
        actions.onOpenFirmwareUpdate?.let { open ->
            CmpButton(
                text = stringResource(Strings.string.configurator_card_btn_firmware),
                onClick = open,
                type = CmpButtonType.Danger,
                size = CmpButtonSize.M,
                fullWidth = fullWidth,
                maxLines = 2,
                modifier = Modifier.testTag(ConfiguratorTestTags.CARD_FIRMWARE),
            )
        }
    }
}

/** Узкий экран (в CmpActionBar): главная тянется, вторичные — кнопки-иконки; широкий — в ряд с подписями. */
@Composable
private fun RowScope.CardActions(state: CloudCardState, card: CloudConfiguration, actions: CloudCardActions) {
    val main = cardMainAction(state, card, actions) ?: return
    val secondary = cardSecondaryActions(state, card, actions)
    CmpButton(
        text = stringResource(main.label),
        onClick = main.onClick,
        type = CmpButtonType.Accent,
        enabled = main.enabled,
        icon = main.icon,
        size = CmpButtonSize.M,
        fullWidth = true,
        modifier = Modifier.weight(1f).testTag(main.tag),
    )
    secondary.forEach { action ->
        CmpButton(
            icon = action.icon,
            contentDescription = stringResource(action.label),
            onClick = action.onClick,
            type = CmpButtonType.Secondary,
            enabled = action.enabled,
            size = CmpButtonSize.M,
            modifier = Modifier.testTag(action.tag),
        )
    }
}

@Composable
private fun InlineCardActions(state: CloudCardState, card: CloudConfiguration, actions: CloudCardActions) {
    val main = cardMainAction(state, card, actions) ?: return
    CmpFlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        val secondary = cardSecondaryActions(state, card, actions)
        (listOf(main) + secondary).forEach { action ->
            CmpButton(
                text = stringResource(action.label),
                onClick = action.onClick,
                type = if (action === main) CmpButtonType.Accent else CmpButtonType.Secondary,
                enabled = action.enabled,
                icon = action.icon,
                size = CmpButtonSize.M,
                modifier = Modifier.testTag(action.tag),
            )
        }
    }
}

private class CardAction(
    val label: StringResource,
    val icon: CmpIcons,
    val tag: String,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

private fun cardMainAction(state: CloudCardState, card: CloudConfiguration, actions: CloudCardActions): CardAction? {
    actions.onLoad?.let { load ->
        return CardAction(
            label = if (actions.selectForMount) {
                Strings.string.configurator_card_btn_select
            } else {
                Strings.string.configurator_card_btn_load
            },
            icon = CmpIcons.Download,
            tag = ConfiguratorTestTags.CARD_LOAD,
            enabled = !state.canMismatch,
            onClick = { load(card) },
        )
    }
    return actions.onOpenSettings?.let { open ->
        CardAction(
            label = Strings.string.configurator_card_btn_open,
            icon = CmpIcons.Tune,
            tag = ConfiguratorTestTags.CARD_OPEN,
            enabled = true,
            onClick = { open(card) },
        )
    }
}

private fun cardSecondaryActions(
    state: CloudCardState,
    card: CloudConfiguration,
    actions: CloudCardActions,
): List<CardAction> {
    if (actions.selectForMount) return emptyList()
    val write = actions.onWrite?.takeIf { state.connectedDeviceName != null }?.let { write ->
        CardAction(
            label = Strings.string.configurator_card_btn_write,
            icon = CmpIcons.Upload,
            tag = ConfiguratorTestTags.CARD_WRITE,
            enabled = !state.canMismatch,
            onClick = { write(card) },
        )
    }
    val save = CardAction(
        label = Strings.string.configurator_card_btn_save_mine,
        icon = CmpIcons.Inventory2,
        tag = ConfiguratorTestTags.CARD_SAVE_MINE,
        enabled = true,
        onClick = actions.onSaveRequest,
    )
    return listOfNotNull(write, save)
}

@Composable
private fun CardDescription(state: CloudCardState, card: CloudConfiguration, actions: CloudCardActions) {
    if (card.fullDescriptionHtml.isBlank()) return
    var overflows by remember(card.fullDescriptionHtml) { mutableStateOf(false) }
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
        CmpHtmlText(
            html = card.fullDescriptionHtml,
            maxLines = if (state.descriptionExpanded) Int.MAX_VALUE else DESCRIPTION_COLLAPSED_LINES,
            onOverflowChange = { if (!state.descriptionExpanded) overflows = it },
        )
        if (state.descriptionExpanded || overflows) {
            CmpButton(
                text = stringResource(
                    if (state.descriptionExpanded) {
                        Strings.string.configurator_card_btn_less
                    } else {
                        Strings.string.configurator_card_btn_more
                    },
                ),
                onClick = actions.onDescriptionToggle,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
                icon = if (state.descriptionExpanded) CmpIcons.KeyboardArrowUp else CmpIcons.KeyboardArrowDown,
            )
        }
    }
}

@Composable
private fun CardAttachments(card: CloudConfiguration, actions: CloudCardActions) {
    card.mountingManual?.let { manual ->
        CmpListItem(
            title = stringResource(Strings.string.configurator_card_title_manual),
            icon = CmpIcons.PictureAsPdf,
            onClick = { actions.onAttachmentOpen(manual) },
            trailing = {
                CmpIcon(
                    icon = CmpIcons.OpenInNew,
                    contentDescription = null,
                    tint = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                    modifier = Modifier.size(CmpSize.iconM),
                )
            },
            modifier = Modifier.fillMaxWidth().testTag(ConfiguratorTestTags.CARD_MANUAL),
        )
    }
    if (card.attachments.isEmpty()) return
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        CmpText(
            text = stringResource(Strings.string.configurator_card_title_attachments),
            style = CmpTextStyle.Headline2,
        )
        CmpFlowRow(
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            card.attachments.forEachIndexed { index, attachment ->
                CmpAttachmentTile(
                    label = attachment.title,
                    kind = attachment.kind.toTileKind(),
                    previewUrl = attachment.previewUrl,
                    onClick = { actions.onAttachmentOpen(attachment) },
                    modifier = Modifier.testTag(ConfiguratorTestTags.attachment(index)),
                )
            }
        }
    }
}

@Composable
private fun AttachmentViewer(attachment: ConfigurationAttachment, onClose: () -> Unit) {
    val colors = CmpTheme.colors
    CmpFullScreenDialog(onDismissRequest = onClose) {
        CmpBox(modifier = Modifier.fillMaxSize().background(colors.staticBlack)) {
            CmpZoomableImage(
                model = attachment.url,
                contentDescription = attachment.title,
                modifier = Modifier.fillMaxSize(),
            )
            CmpIconButton(
                onClick = onClose,
                icon = CmpIcons.Close,
                contentDescription = stringResource(Strings.string.configurator_common_btn_close),
                tint = colors.staticWhite,
                modifier = Modifier.align(Alignment.TopEnd).padding(CmpSpacing.space8),
            )
        }
    }
}

private fun AttachmentKind.toTileKind() = when (this) {
    AttachmentKind.IMAGE -> CmpAttachmentKind.Image
    AttachmentKind.PDF -> CmpAttachmentKind.Pdf
    AttachmentKind.OTHER -> CmpAttachmentKind.Other
}

private const val DESCRIPTION_COLLAPSED_LINES = 4
private const val SKELETON_ROWS = 4
private const val ALERT_BORDER_ALPHA = 0.3f
private val CloudSkeletonHeight = CmpSize.rowSection + CmpSize.touchMin
