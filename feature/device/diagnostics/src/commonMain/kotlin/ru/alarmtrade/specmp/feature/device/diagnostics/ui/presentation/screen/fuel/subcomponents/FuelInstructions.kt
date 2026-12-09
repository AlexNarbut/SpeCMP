package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel.subcomponents

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_a11y_illustration
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_fuel_item_steps
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import specmp.feature.device.diagnostics.generated.resources.Res
import specmp.feature.device.diagnostics.generated.resources.diagnostics_fuel_illustration

@Composable
internal fun FuelInstructions(illustrationWidth: Dp, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    CmpCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CmpRadius.cardLarge),
        border = BorderStroke(CmpBorderWidth.listItem, colors.borderHighlight),
        containerColor = colors.backgroundSurfaceCard,
    ) {
        CmpColumn(
            modifier = Modifier.fillMaxWidth().padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(StepsGap),
        ) {
            val illustration = painterResource(Res.drawable.diagnostics_fuel_illustration)
            CmpIcon(
                painter = illustration,
                contentDescription = stringResource(Strings.string.diagnostics_fuel_a11y_illustration),
                tint = colors.foregroundOnDarkPrimaryDefault,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .widthIn(max = illustrationWidth)
                    .fillMaxWidth()
                    .aspectRatio(illustration.intrinsicSize.width / illustration.intrinsicSize.height),
            )
            stringArrayResource(Strings.array.diagnostics_fuel_item_steps).forEachIndexed { index, step ->
                Step(number = index + 1, text = step)
            }
        }
    }
}

@Composable
private fun Step(number: Int, text: String) {
    val colors = CmpTheme.colors
    CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12), verticalAlignment = Alignment.Top) {
        CmpBox(
            modifier = Modifier.size(StepBadge).background(colors.brandPrimaryHighlight, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            CmpText(text = number.toString(), style = CmpTextStyle.Headline3, color = colors.brandPrimaryDefault)
        }
        CmpText(
            text = text,
            style = CmpTextStyle.Paragraph2,
            color = colors.foregroundOnDarkPrimaryDefault,
            modifier = Modifier.weight(1f),
        )
    }
}

private val StepBadge = 28.dp
private val StepsGap = 14.dp
