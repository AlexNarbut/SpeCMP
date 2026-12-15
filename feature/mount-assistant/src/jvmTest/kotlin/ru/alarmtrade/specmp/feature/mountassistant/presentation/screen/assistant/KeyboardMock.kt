package ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

private val KeyHeight = 46.dp
private val KeyGap = 4.dp
private val KeyRows = listOf("йцукенгшщзх", "фывапролджэ", "ячсмитьбю")

/** Экран над макетом системной клавиатуры (как `SysKeyboard` в макете): headless-сцена своей клавиатуры не рисует. */
@Composable
internal fun WithKeyboard(open: Boolean, content: @Composable () -> Unit) {
    CmpColumn(modifier = Modifier.fillMaxSize()) {
        CmpBox(modifier = Modifier.weight(1f).fillMaxWidth()) { content() }
        if (open) KeyboardMock()
    }
}

@Composable
private fun KeyboardMock() {
    val colors = CmpTheme.colors
    CmpColumn(
        modifier = Modifier.fillMaxWidth()
            .background(colors.backgroundSurfaceHighlight)
            .padding(start = CmpSpacing.space4, end = CmpSpacing.space4, top = CmpSpacing.space8, bottom = 22.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        (KeyRows + "␣").forEach { row ->
            CmpRow(horizontalArrangement = Arrangement.spacedBy(KeyGap)) {
                row.forEach { key ->
                    CmpBox(
                        modifier = Modifier.weight(1f)
                            .height(KeyHeight)
                            .background(colors.backgroundSurfaceCard, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center,
                    ) { CmpText(text = key.toString(), style = CmpTextStyle.Headline2) }
                }
            }
        }
    }
}
