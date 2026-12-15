package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.TileCarousel
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.TileGrid
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.levelKey
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.pulseSeq
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.tileContent
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.tileTag
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.DockHead
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.DockTile
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.DockUi

private const val SLIDE_MILLIS = 260
private val SlideShift = 28.dp

/**
 * Уровни пульта сменяются сдвигом на 28 dp с проявлением за 260 мс: назад к темам — слева, остальное — справа;
 * прежний уровень уходит сразу. [carouselHeight] `null` — сетка в 2 колонки, [rows] — строки в одну колонку
 * (низкое окно).
 */
@Composable
internal fun DockTiles(
    dock: DockUi,
    firmwareVersion: String,
    onTile: (DockTile) -> Unit,
    carouselHeight: Dp? = null,
    horizontalPadding: Dp = CmpSpacing.screenPaddingH,
    rows: Boolean = false,
) {
    val still = cmpReduceMotion()
    val shift = with(LocalDensity.current) { SlideShift.roundToPx() }
    AnimatedContent(
        targetState = dock,
        contentKey = { it.head.levelKey() },
        transitionSpec = {
            if (still) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                val back = initialState.head is DockHead.Topic && targetState.head == DockHead.Home
                val spec = tween<IntOffset>(SLIDE_MILLIS, easing = CmpMotion.standardEasing)
                (
                    slideInHorizontally(spec) { if (back) -shift else shift } +
                        fadeIn(tween(SLIDE_MILLIS, easing = CmpMotion.standardEasing))
                    )
                    .togetherWith(ExitTransition.None)
            }
        },
        label = "dock-level",
    ) { level ->
        when {
            rows -> TileRows(level.tiles, firmwareVersion, onTile)
            carouselHeight == null -> TileGrid(level.tiles, firmwareVersion, onTile)
            else -> TileCarousel(level.tiles, firmwareVersion, carouselHeight, horizontalPadding, onTile)
        }
    }
}

@Composable
private fun TileRows(tiles: ImmutableList<DockTile>, firmwareVersion: String, onTile: (DockTile) -> Unit) {
    AssistantRowGroup {
        tiles.forEachIndexed { index, tile ->
            if (index > 0) CmpDivider()
            AssistantRow(
                content = tileContent(tile, firmwareVersion),
                onClick = { onTile(tile) },
                tag = tileTag(tile),
                modifier = Modifier.fillMaxWidth(),
                pulseSeq = tile.pulseSeq(),
            )
        }
    }
}
