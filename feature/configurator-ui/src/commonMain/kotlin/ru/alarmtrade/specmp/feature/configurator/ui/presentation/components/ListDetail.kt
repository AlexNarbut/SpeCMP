package ru.alarmtrade.specmp.feature.configurator.ui.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.input.hideKeyboardOnScroll
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBreakpoints
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpResizeHandle
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.rememberPaneWidthState
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.progress.CmpSkeleton
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateArea

internal val ListDetailWideFrom = CmpBreakpoints.Medium

/** Ключ ширины списка: общий для «Моих» и облака — один и тот же список слева. */
internal const val LIST_PANE_KEY = "configurator.list"

private const val LIST_DEFAULT_FRACTION = 0.45f
private const val LIST_MAX_FRACTION = 0.65f
private val ListMinWidth = 280.dp

/** [listWidthDp] — ширина списка, перетащенная пользователем; `null` — по умолчанию. */
@Composable
internal fun ListDetailPane(
    wide: Boolean,
    listWidthDp: Int?,
    onListWidthChange: (Int) -> Unit,
    detail: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    list: @Composable ColumnScope.() -> Unit,
) {
    if (!wide) {
        CmpColumn(modifier = modifier.fillMaxSize(), content = list)
        return
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val pane = rememberPaneWidthState(
            saved = listWidthDp?.dp,
            default = maxWidth * LIST_DEFAULT_FRACTION,
            min = ListMinWidth,
            max = maxWidth * LIST_MAX_FRACTION,
        )
        CmpRow(modifier = Modifier.fillMaxSize()) {
            CmpColumn(modifier = Modifier.width(pane.width).fillMaxHeight(), content = list)
            CmpResizeHandle(state = pane, onDragStop = { onListWidthChange(it.value.roundToInt()) })
            CmpBox(modifier = Modifier.weight(1f).fillMaxHeight()) { detail() }
        }
    }
}

/**
 * Низкое окно (телефон-ландшафт): шапка списка [header] (поиск, фильтры) и содержимое — одна прокрутка, шапка уезжает.
 * [state] — плашка или загрузка вместо списка: получает видимую высоту списка (после прокрутки шапки — весь экран),
 * иначе — карточки [items] с отступом снизу.
 */
@Composable
internal fun HeaderScrollList(
    header: @Composable () -> Unit,
    state: (@Composable (viewport: Dp) -> Unit)?,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    items: LazyListScope.() -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewport = maxHeight
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().hideKeyboardOnScroll(),
            contentPadding = PaddingValues(bottom = if (state == null) CmpSpacing.screenPaddingBottom else 0.dp),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            item(key = HEADER_KEY) { header() }
            if (state != null) item(key = STATE_KEY) { state(viewport) } else items()
        }
    }
}

private const val HEADER_KEY = "header"
private const val STATE_KEY = "state"

/** Плашка на месте списка; [minHeight] — видимая высота [HeaderScrollList] в низком окне. */
@Composable
internal fun ListStateArea(minHeight: Dp, content: @Composable ColumnScope.() -> Unit) {
    CmpStateArea(
        minHeight = minHeight,
        contentPadding = PaddingValues(
            start = CmpSpacing.screenPaddingH,
            end = CmpSpacing.screenPaddingH,
            top = CmpSpacing.space8,
            bottom = CmpSpacing.screenPaddingBottom,
        ),
        content = content,
    )
}

@Composable
internal fun BusyOverlay() {
    CmpBox(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CmpCircularProgressIndicator()
    }
}

@Composable
internal fun SkeletonCards(rows: Int, cardHeight: Dp = CmpSize.rowSection) {
    CmpColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = CmpSpacing.screenPaddingH),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
    ) {
        repeat(rows) {
            CmpSkeleton(
                modifier = Modifier.fillMaxWidth().height(cardHeight),
                shape = RoundedCornerShape(CmpRadius.cardMedium),
            )
        }
    }
}
