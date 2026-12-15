package ru.alarmtrade.specmp.core.ui.view.effect

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion

/**
 * Появление и скрытие блока, который сдвигает соседей (ошибка в строке, уведомление панели): высота и прозрачность,
 * соседи съезжают вместе с ним. [from] — край, от которого раскрывается блок. «Уменьшить движение» — без анимации.
 */
@Composable
fun CmpAnimatedVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    from: Alignment.Vertical = Alignment.Top,
    content: @Composable () -> Unit,
) {
    val reduce = cmpReduceMotion()
    val size = tween<IntSize>(REVEAL_MS, easing = CmpMotion.standardEasing)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = if (reduce) {
            EnterTransition.None
        } else {
            expandVertically(size, expandFrom = from) + fadeIn(tween(FADE_MS))
        },
        exit = if (reduce) {
            ExitTransition.None
        } else {
            shrinkVertically(size, shrinkTowards = from) + fadeOut(tween(FADE_MS))
        },
    ) {
        content()
    }
}

private const val REVEAL_MS = 320
private const val FADE_MS = 220
