package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/**
 * Шапка содержимого раздела: [Screen] — только описание (заголовок в `TopAppBar`), [Panel] — заголовок `Headline1`
 * и описание (вкладка без своей шапки), [Compact] — ничего (низкое окно: первая команда над сгибом).
 */
internal enum class DiagnosticsHeader { Screen, Panel, Compact }

@Composable
internal fun DiagnosticsIntro(
    header: DiagnosticsHeader,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
) {
    if (header == DiagnosticsHeader.Compact) return
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        if (header == DiagnosticsHeader.Panel) CmpText(text = title, style = CmpTextStyle.Headline1)
        CmpText(
            text = description,
            style = CmpTextStyle.Paragraph2,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
        )
    }
}
