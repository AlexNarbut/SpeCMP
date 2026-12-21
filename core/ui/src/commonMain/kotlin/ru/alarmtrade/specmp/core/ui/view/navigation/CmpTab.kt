@file:Suppress("MatchingDeclarationName")

package ru.alarmtrade.specmp.core.ui.view.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/** [badge] — после подписи (счётчик вкладки). */
data class CmpTabItem(
    val title: String,
    val icon: (@Composable () -> Unit)? = null,
    val badge: (@Composable () -> Unit)? = null,
)

private const val TAB_COLOR_MS = 600
private const val DENSE_TABS = 3

/**
 * Табы-сегменты (kit SegmentedTabs): трек — ступень чернил 5% + рамка, выбранный сегмент залит чернилами, высота 48,
 * подпись Headline3 капсом. [scrollable] — сегменты по ширине текста с прокруткой, а когда помещаются — растянуты
 * на ширину трека; выбранный сегмент плавно доезжает к центру (у краёв — к краю), а со стороны, где есть ещё
 * сегменты, контент затухает. [minTabWidth] — адаптивный ряд (всегда с прокруткой): сегмент не уже минимума или
 * своей подписи; рекомендуемый минимум — `CmpSize.tabMinWidth`. [inset] — отступ трека по бокам.
 */
@Composable
fun CmpTabRow(
    selectedTabIndex: Int,
    tabs: List<CmpTabItem>,
    onTabSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollable: Boolean = false,
    minTabWidth: Dp? = null,
    inset: Dp = CmpSpacing.space16,
) {
    val colors = CmpTheme.colors
    val trackShape = RoundedCornerShape(CmpRadius.controls + CmpSpacing.space4)
    val trackModifier = modifier
        .padding(horizontal = inset, vertical = CmpSpacing.space8)
        .background(colors.backgroundSurfaceUltraHighlight, trackShape)
        .border(CmpBorderWidth.listItem, colors.borderHighlight, trackShape)
    val segments: @Composable (Modifier?) -> Unit = { fillModifier ->
        tabs.forEachIndexed { index, tab ->
            TabSegment(
                tab = tab,
                selected = index == selectedTabIndex,
                onClick = { onTabSelect(index) },
                fill = fillModifier != null,
                dense = fillModifier != null && tabs.size >= DENSE_TABS,
                modifier = fillModifier ?: Modifier,
            )
        }
    }
    if (scrollable || minTabWidth != null) {
        ScrollableTabTrack(
            selectedTabIndex = selectedTabIndex,
            minTabWidth = minTabWidth,
            trackShape = trackShape,
            modifier = trackModifier,
            segments = { segments(null) },
        )
    } else {
        Row(
            modifier = trackModifier.padding(CmpSpacing.space4),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        ) {
            segments(Modifier.weight(1f))
        }
    }
}

@Composable
private fun ScrollableTabTrack(
    selectedTabIndex: Int,
    minTabWidth: Dp?,
    trackShape: Shape,
    modifier: Modifier = Modifier,
    segments: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val minTab = minTabWidth?.let { with(density) { it.roundToPx() } } ?: 0
    val gap = with(density) { CmpSpacing.space4.roundToPx() }
    val edge = with(density) { CmpSpacing.space4.roundToPx() }
    val scrollState = rememberScrollState()
    val bounds = remember { CmpTabBounds() }
    val fade = CmpSpacing.space24
    ScrollSelectedTabIntoView(scrollState, bounds, selectedTabIndex, edge, with(density) { fade.roundToPx() })
    // Отступ — внутри прокрутки, а обрезка — по форме трека: крайние сегменты не прилипают к скруглению, а
    // уезжающие за край режутся границей трека под затуханием, а не прямоугольником внутри него.
    Layout(
        content = segments,
        modifier = modifier
            .padding(vertical = CmpSpacing.space4)
            .clip(trackShape)
            .cmpScrollEdgeFade(scrollState, fade = fade)
            .horizontalScroll(scrollState)
            .padding(horizontal = CmpSpacing.space4),
    ) { measurables, constraints ->
        val height = constraints.maxHeight
        val natural = measurables.map { maxOf(it.maxIntrinsicWidth(height), minTab) }
        val gaps = gap * (measurables.size - 1).coerceAtLeast(0)
        val extra = (constraints.minWidth - natural.sum() - gaps).coerceAtLeast(0)
        val placeables = measurables.mapIndexed { index, measurable ->
            val share = extra / measurables.size + if (index < extra % measurables.size) 1 else 0
            val width = natural[index] + share
            measurable.measure(Constraints.fixedWidth(width).copy(maxHeight = constraints.maxHeight))
        }
        bounds.widths = IntArray(placeables.size) { placeables[it].width }
        bounds.starts = IntArray(placeables.size).also { starts ->
            if (starts.isNotEmpty()) starts[0] = edge
            for (i in 1 until starts.size) starts[i] = starts[i - 1] + bounds.widths[i - 1] + gap
        }
        val width = placeables.sumOf { it.width } + gaps
        val rowHeight = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, rowHeight) {
            var x = 0
            placeables.forEach { placeable ->
                placeable.placeRelative(x, 0)
                x += placeable.width + gap
            }
        }
    }
}

@Composable
private fun TabSegment(
    tab: CmpTabItem,
    selected: Boolean,
    onClick: () -> Unit,
    fill: Boolean,
    dense: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.controls)
    val container by animateColorAsState(
        targetValue = if (selected) {
            colors.backgroundSurfacePrimary
        } else {
            colors.backgroundSurfacePrimary.copy(
                alpha = 0f,
            )
        },
        animationSpec = tween(TAB_COLOR_MS),
        label = "tab-bg",
    )
    val content by animateColorAsState(
        targetValue = if (selected) colors.foregroundOnLightPrimaryDefault else colors.foregroundOnDarkSecondaryDefault,
        animationSpec = tween(TAB_COLOR_MS),
        label = "tab-fg",
    )
    Row(
        modifier = modifier
            .height(CmpSize.tab)
            .semantics { this.selected = selected }
            .cmpPressable(onClick = onClick, shape = shape, role = Role.Tab)
            .background(container, shape)
            .padding(horizontal = if (dense) CmpSpacing.space4 else CmpSpacing.space16),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
            tab.icon?.invoke()
            CmpText(
                text = tab.title,
                style = CmpTextStyle.Headline3,
                uppercase = true,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = true,
                modifier = if (fill && tab.badge != null) Modifier.weight(1f, fill = false) else Modifier,
            )
            tab.badge?.invoke()
        }
    }
}
