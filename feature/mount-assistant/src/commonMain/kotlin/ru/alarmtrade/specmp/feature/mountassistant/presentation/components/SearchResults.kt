package ru.alarmtrade.specmp.feature.mountassistant.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_dock_title_found
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_dock_title_nothing
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_search_a11y_close
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_search_label_actions
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_search_label_product
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_search_label_settings
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_search_label_topics
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_search_label_try
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.divider.CmpVerticalDivider
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpSurface
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.mountassistant.domain.engine.matchCatalog
import ru.alarmtrade.specmp.feature.mountassistant.domain.engine.stemRanges
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.DeviceFacts
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.DockHead
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.DockTile
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.DockUi
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.ResultGroup
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.dockOf
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.rememberCatalogTexts
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.resultGroups
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.DockLevel
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.MountAssistantState

internal const val SEARCH_RESULTS_TAG = "mountassistant_search_results"

private val PanelShape: RoundedCornerShape
    @Composable @ReadOnlyComposable
    get() = RoundedCornerShape(topStart = CmpRadius.sheet, topEnd = CmpRadius.sheet)
private val RowMinWidth = 300.dp
private val RowGap = CmpSpacing.space8
private val PanelPadding = CmpSpacing.space16
private val PanelRise = 8.dp
private const val PANEL_IN_MS = 260

/**
 * Найденное в широком окне: строки по группам поверх ленты, над строкой поиска; появляется подъёмом на 8 dp за 260 мс.
 * [dense] — низкое окно: плотнее, все строки одной группой без заголовков.
 */
@Composable
internal fun SearchResultsPanel(
    results: DockUi,
    query: String,
    firmwareVersion: String,
    onTile: (DockTile) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    dense: Boolean = false,
) {
    val colors = CmpTheme.colors
    val shown = remember { MutableTransitionState(false) }
    shown.targetState = true
    val still = cmpReduceMotion()
    val rise = with(LocalDensity.current) { PanelRise.roundToPx() }
    val spec = CmpMotion.standardEasing
    AnimatedVisibility(
        visibleState = shown,
        modifier = modifier,
        enter = if (still) {
            EnterTransition.None
        } else {
            fadeIn(tween(PANEL_IN_MS, easing = spec)) + slideInVertically(tween(PANEL_IN_MS, easing = spec)) { rise }
        },
    ) {
        CmpSurface(
            modifier = Modifier.testTag(SEARCH_RESULTS_TAG),
            shape = PanelShape,
            color = colors.backgroundPagePrimary,
            border = BorderStroke(CmpBorderWidth.listItem, colors.borderHighlight),
        ) {
            BoxWithConstraints(modifier = Modifier.background(colors.backgroundSurfaceUltraHighlight)) {
                val side = if (dense) CmpSpacing.space12 else PanelPadding
                val columns = if (!dense && maxWidth - side * 2 >= RowMinWidth * 2 + RowGap) 2 else 1
                CmpColumn(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(
                        start = side,
                        end = side,
                        top = if (dense) CmpSpacing.space4 else CmpSpacing.space8,
                        bottom = side,
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (dense) CmpSpacing.space8 else CmpSpacing.space12),
                ) {
                    PanelHead(results.head, onClose)
                    if (dense) {
                        ResultRows(results.tiles, columns = 1, query, firmwareVersion, onTile)
                    } else {
                        resultGroups(results).forEach { (group, tiles) ->
                            ResultGroupRows(group, tiles, columns, query, firmwareVersion, onTile)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PanelHead(head: DockHead, onClose: () -> Unit) {
    CmpRow(
        modifier = Modifier.fillMaxWidth().heightIn(min = CmpSize.touchMin),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpText(
            text = if (head is DockHead.Found) {
                stringResource(Strings.string.mountassistant_dock_title_found, head.count)
            } else {
                stringResource(Strings.string.mountassistant_dock_title_nothing)
            },
            modifier = Modifier.weight(1f),
            style = CmpTextStyle.Headline2,
        )
        CmpIconButton(
            onClick = onClose,
            icon = CmpIcons.Close,
            contentDescription = stringResource(Strings.string.mountassistant_search_a11y_close),
        )
    }
}

@Composable
private fun ResultGroupRows(
    group: ResultGroup,
    tiles: ImmutableList<DockTile>,
    columns: Int,
    query: String,
    firmwareVersion: String,
    onTile: (DockTile) -> Unit,
) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(RowGap)) {
        ResultGroupHead(group)
        ResultRows(tiles, columns, query, firmwareVersion, onTile)
    }
}

@Composable
private fun ResultRows(
    tiles: ImmutableList<DockTile>,
    columns: Int,
    query: String,
    firmwareVersion: String,
    onTile: (DockTile) -> Unit,
) {
    AssistantRowGroup {
        tiles.chunked(columns).forEachIndexed { index, row ->
            if (index > 0) CmpDivider()
            CmpRow(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                row.forEachIndexed { column, tile ->
                    if (column > 0) CmpVerticalDivider()
                    ResultRow(tile, query, firmwareVersion, { onTile(tile) }, Modifier.weight(1f).fillMaxHeight())
                }
                repeat(columns - row.size) {
                    CmpVerticalDivider()
                    CmpBox(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Значок настройки стоит один раз в заголовке группы, а не в каждой строке. */
@Composable
private fun ResultGroupHead(group: ResultGroup) {
    val color = CmpTheme.colors.foregroundOnDarkSecondaryDefault
    CmpRow(
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (group == ResultGroup.SETTINGS) {
            CmpIcon(
                icon = CmpIcons.Tune,
                contentDescription = null,
                modifier = Modifier.size(CmpSize.iconS),
                tint = color,
            )
        }
        CmpText(
            text = stringResource(
                when (group) {
                    ResultGroup.PRODUCT -> Strings.string.mountassistant_search_label_product
                    ResultGroup.TOPICS -> Strings.string.mountassistant_search_label_topics
                    ResultGroup.ACTIONS -> Strings.string.mountassistant_search_label_actions
                    ResultGroup.SETTINGS -> Strings.string.mountassistant_search_label_settings
                    ResultGroup.TRY -> Strings.string.mountassistant_search_label_try
                },
            ),
            style = CmpTextStyle.Headline3,
            color = color,
        )
    }
}

/** Найденное по запросу голосового экрана: те же группы и строки, что в панели поиска ленты. */
@Composable
internal fun SearchResultsList(
    state: MountAssistantState,
    facts: DeviceFacts,
    onTile: (DockTile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val texts = rememberCatalogTexts()
    val match = remember(state.query, texts) {
        matchCatalog(state.query, texts.actions, texts.topics, texts.keywords, texts.actionKeywords)
    }
    val progress = state.journal.progress
    val results = remember(facts, progress, state.query, match, state.liveSettings) {
        dockOf(facts, progress, DockLevel.Home, state.query, match, state.liveSettings, pulse = null)
    }
    val head = results.head
    CmpColumn(
        modifier = modifier.fillMaxWidth().padding(CmpSpacing.space12).testTag(SEARCH_RESULTS_TAG),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
    ) {
        CmpText(
            text = if (head is DockHead.Found) {
                stringResource(Strings.string.mountassistant_dock_title_found, head.count)
            } else {
                stringResource(Strings.string.mountassistant_dock_title_nothing)
            },
            style = CmpTextStyle.Headline3,
        )
        resultGroups(results).forEach { (group, tiles) ->
            ResultGroupRows(group, tiles, columns = 1, state.query.trim(), facts.firmwareVersion, onTile)
        }
    }
}

internal fun resultTag(tile: DockTile): String = tileTag(tile).replace("_tile_", "_result_")

@Composable
private fun ResultRow(
    tile: DockTile,
    query: String,
    firmwareVersion: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val content = tileContent(tile, firmwareVersion)
    val setting = (tile as? DockTile.Setting)?.setting
    val subtitle = if (setting != null && !content.blocked) setting.path.lastOrNull().orEmpty() else content.subtitle
    val ranges = when {
        tile is DockTile.ProductNumber -> emptyList()
        else -> setting?.nameHighlights?.takeIf { it.isNotEmpty() } ?: stemRanges(content.title, query)
    }
    AssistantRow(
        content = content,
        onClick = onClick,
        tag = resultTag(tile),
        modifier = modifier,
        title = highlighted(content.title, ranges).takeIf { ranges.isNotEmpty() },
        subtitle = subtitle,
    )
}
