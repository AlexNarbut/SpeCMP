package ru.alarmtrade.specmp.core.ui.view.input

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

@Composable
fun CmpSegmentedButton(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 48.dp,
) {
    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        options.forEachIndexed { index, label ->
            SegmentedButton(
                selected = index == selectedIndex,
                onClick = { onSelect(index) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                enabled = enabled,
                modifier = Modifier.weight(1f).heightIn(min = minHeight),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = CmpTheme.colors.backgroundSurfacePrimary,
                    activeContentColor = CmpTheme.colors.foregroundOnLightPrimaryDefault,
                    activeBorderColor = CmpTheme.colors.backgroundSurfacePrimary,
                    inactiveContainerColor = CmpTheme.colors.backgroundSurfaceUltraHighlight,
                    inactiveContentColor = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                    inactiveBorderColor = CmpTheme.colors.borderLight,
                ),
                label = {
                    CmpText(
                        text = label,
                        style = CmpTextStyle.Headline3,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = true,
                        modifier = Modifier.reserveSegmentIcon(),
                    )
                },
            )
        }
    }
}

private val SegmentIconSpacing = 8.dp

// M3 меряет подпись сегмента на всю ширину, а место под галочку прибавляет сверху — длинная подпись вылезала под
// скругление; отдаём подписи ширину без галочки, дальше autoSize и многоточие.
private fun Modifier.reserveSegmentIcon(): Modifier = layout { measurable, constraints ->
    val maxWidth = if (constraints.hasBoundedWidth) {
        val reserve = (SegmentedButtonDefaults.IconSize + SegmentIconSpacing).roundToPx()
        (constraints.maxWidth - reserve).coerceAtLeast(0)
    } else {
        constraints.maxWidth
    }
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = maxWidth))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}
