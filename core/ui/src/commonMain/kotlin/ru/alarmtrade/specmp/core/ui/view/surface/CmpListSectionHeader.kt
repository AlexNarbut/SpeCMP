package ru.alarmtrade.specmp.core.ui.view.surface

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/**
 * Заголовок группы в списке строк [CmpListItem]: Additional0 капсом, 60%, отступ сверху 4 — к промежутку списка.
 * Счётчик и прочее — в [text] (строка фичи).
 */
@Composable
fun CmpListSectionHeader(text: String, modifier: Modifier = Modifier) {
    CmpText(
        text = text,
        style = CmpTextStyle.Additional0,
        modifier = modifier.padding(top = CmpSpacing.space4).semantics { heading() },
        color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
        uppercase = true,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
