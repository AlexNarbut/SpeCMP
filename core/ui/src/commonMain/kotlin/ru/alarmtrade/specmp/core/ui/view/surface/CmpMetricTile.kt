package ru.alarmtrade.specmp.core.ui.view.surface

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

private val TileMinHeight = 72.dp

/**
 * Плитка показателя: ступень `backgroundSurfaceHighlight`, радиус `cardSmall`; сверху подпись Paragraph3 вторичным
 * цветом (с [icon] 16 dp слева), ниже значение Headline1 и единица [unit] Paragraph2.
 */
@Composable
fun CmpMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    icon: CmpIcons? = null,
) {
    val colors = CmpTheme.colors
    CmpColumn(
        modifier = modifier
            .heightIn(min = TileMinHeight)
            .background(colors.backgroundSurfaceHighlight, RoundedCornerShape(CmpRadius.cardSmall))
            .padding(horizontal = CmpSpacing.space12, vertical = CmpSpacing.space8),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4, Alignment.CenterVertically),
    ) {
        CmpRow(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        ) {
            if (icon != null) {
                CmpIcon(
                    icon = icon,
                    contentDescription = null,
                    tint = colors.foregroundOnDarkSecondaryDefault,
                    modifier = Modifier.size(CmpSize.iconS),
                )
            }
            CmpText(
                text = label,
                style = CmpTextStyle.Paragraph3,
                color = colors.foregroundOnDarkSecondaryDefault,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        CmpRow(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
            CmpText(text = value, style = CmpTextStyle.Headline1, color = colors.foregroundOnDarkPrimaryDefault)
            if (unit != null) {
                CmpText(text = unit, style = CmpTextStyle.Paragraph2, color = colors.foregroundOnDarkSecondaryDefault)
            }
        }
    }
}
