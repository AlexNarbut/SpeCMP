package ru.alarmtrade.specmp.core.ui.view.state

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing

/**
 * Место под плашку состояния на всю доступную область: содержимое по центру, пока помещается, иначе — прокрутка
 * (крупный шрифт, низкое окно). Плашке внутри передаётся своя высота: картинка у неё скрывается, если не помещается.
 * Внутри чужой вертикальной прокрутки (высота не ограничена) своей прокрутки нет: область не ниже [minHeight],
 * содержимое по её центру, остальное прокручивает внешний список.
 */
@Composable
fun CmpStateArea(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(CmpSpacing.space16),
    minHeight: Dp = Dp.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    BoxWithConstraints(modifier.fillMaxSize()) {
        val bounded = constraints.hasBoundedHeight
        val area = if (bounded) maxHeight else minHeight
        val height = if (area.isSpecified) {
            area - contentPadding.calculateTopPadding() - contentPadding.calculateBottomPadding()
        } else {
            Dp.Unspecified
        }
        CompositionLocalProvider(LocalCmpStateAreaHeight provides height) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (bounded) Modifier.verticalScroll(scroll) else Modifier)
                    .heightIn(min = if (area.isSpecified) area else 0.dp)
                    .padding(contentPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16, Alignment.CenterVertically),
                content = content,
            )
        }
    }
}

/** Высота [CmpStateArea] без отступов: по ней плашка внутри прокрутки решает, помещается ли картинка. */
internal val LocalCmpStateAreaHeight = staticCompositionLocalOf { Dp.Unspecified }
