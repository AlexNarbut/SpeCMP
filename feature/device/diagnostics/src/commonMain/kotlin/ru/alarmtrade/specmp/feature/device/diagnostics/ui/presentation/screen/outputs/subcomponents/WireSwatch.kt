package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.subcomponents

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius

/**
 * Образец провода: продольные полосы. Один цвет — сплошной; два — основной с полосой посередине; три — основной
 * с двумя полосами; без цвета — штриховка. Цвета — из описания модели блока (SDK), а не роли темы.
 */
@Composable
internal fun WireSwatch(colors: ImmutableList<Int>, modifier: Modifier = Modifier) {
    val outline = CmpTheme.colors.borderTertiary
    val shape = RoundedCornerShape(CmpRadius.round)
    Canvas(
        modifier = modifier
            .size(width = SwatchWidth, height = SwatchHeight)
            .clip(shape)
            .border(SwatchBorder, outline, shape),
    ) {
        val fills = colors.map { Color(it) }
        when (fills.size) {
            0 -> hatch(outline)

            1 -> drawRect(fills[0])

            2 -> bands(fills[0], listOf(TWO_STRIPE_FROM to TWO_STRIPE_TO to fills[1]))

            else -> bands(
                fills[0],
                listOf(
                    THREE_FIRST_FROM to THREE_FIRST_TO to fills[1],
                    THREE_SECOND_FROM to THREE_SECOND_TO to fills[2],
                ),
            )
        }
    }
}

private fun DrawScope.bands(base: Color, stripes: List<Pair<Pair<Float, Float>, Color>>) {
    drawRect(base)
    stripes.forEach { (range, color) ->
        val (from, to) = range
        drawRect(color, topLeft = Offset(0f, size.height * from), size = Size(size.width, size.height * (to - from)))
    }
}

private fun DrawScope.hatch(color: Color) {
    val step = HATCH_STEP.dp.toPx()
    var x = -size.height
    while (x < size.width) {
        drawLine(color, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = HATCH_STROKE.dp.toPx())
        x += step
    }
}

private val SwatchWidth = 48.dp
private val SwatchHeight = 20.dp
private val SwatchBorder = 1.5.dp
private const val HATCH_STEP = 6
private const val HATCH_STROKE = 1.5f
private const val TWO_STRIPE_FROM = 0.34f
private const val TWO_STRIPE_TO = 0.66f
private const val THREE_FIRST_FROM = 0.2f
private const val THREE_FIRST_TO = 0.4f
private const val THREE_SECOND_FROM = 0.6f
private const val THREE_SECOND_TO = 0.8f
