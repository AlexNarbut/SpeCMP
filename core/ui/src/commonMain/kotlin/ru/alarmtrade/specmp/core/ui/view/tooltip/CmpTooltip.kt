package ru.alarmtrade.specmp.core.ui.view.tooltip

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/**
 * Подсказка-название над [content]: на телефоне — по долгому нажатию (короткое нажатие доходит до [content]), на
 * desktop — по наведению мыши. Оформление как у снекбара: заливка чернилами, текст `Paragraph3`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CmpTooltip(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    val colors = CmpTheme.colors
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip(
                shape = RoundedCornerShape(CmpRadius.snackbar),
                containerColor = colors.backgroundSurfacePrimary,
                contentColor = colors.foregroundOnLightPrimaryDefault,
            ) {
                CmpText(
                    text = text,
                    style = CmpTextStyle.Paragraph3,
                    color = colors.foregroundOnLightPrimaryDefault,
                    modifier = Modifier.padding(horizontal = CmpSpacing.space4, vertical = CmpSpacing.space4),
                )
            }
        },
        state = rememberTooltipState(),
        modifier = modifier,
        enableUserInput = enabled,
        content = content,
    )
}
