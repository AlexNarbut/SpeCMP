package ru.alarmtrade.specmp.feature.communitymaps.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/** Список слева и карта или заявка справа — от Medium; на телефоне одна панель. */
internal val CmpWindowSize.isSplit: Boolean
    get() = atLeast(CmpWidthClass.Medium)

/** Ширина списка по макету: 340 на планшете-портрете и узком desktop, 400 — шире. */
internal val CmpWindowSize.listPaneWidth: Dp
    get() = if (atLeast(CmpWidthClass.Expanded)) 400.dp else 340.dp

/**
 * От Medium — список и [detail] рядом; уже — одно из них на весь экран: [detail], если [detailOnPhone], иначе список.
 * Каждая панель вызывается в одном месте: состояние её содержимого переживает смену ширины окна.
 */
@Composable
internal fun ListDetailPanes(
    window: CmpWindowSize,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    detailOnPhone: Boolean = false,
) {
    val split = window.isSplit
    CmpRow(modifier = modifier.fillMaxSize()) {
        if (split || !detailOnPhone) {
            CmpBox(
                modifier = if (split) Modifier.width(window.listPaneWidth).fillMaxHeight() else Modifier.fillMaxSize(),
            ) { list() }
        }
        if (split) {
            CmpBox(
                modifier = Modifier
                    .width(CmpBorderWidth.listItem)
                    .fillMaxHeight()
                    .background(CmpTheme.colors.borderHighlight),
            )
        }
        if (split || detailOnPhone) CmpBox(modifier = Modifier.weight(1f).fillMaxHeight()) { detail() }
    }
}

/** Пустая правая панель: что выбрать слева. */
@Composable
internal fun DetailPlaceholder(icon: CmpIcons, text: String, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    CmpColumn(
        modifier = modifier.fillMaxSize().background(colors.backgroundPagePrimary).padding(CmpSpacing.space32),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CmpIcon(
            icon = icon,
            contentDescription = null,
            tint = colors.foregroundOnDarkTertiary,
            modifier = Modifier.size(CmpSize.iconXl),
        )
        CmpText(
            text = text,
            style = CmpTextStyle.Paragraph1,
            color = colors.foregroundOnDarkSecondaryDefault,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = PlaceholderTextWidth),
        )
    }
}

private val PlaceholderTextWidth = 360.dp
