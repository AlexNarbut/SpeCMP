package ru.alarmtrade.specmp.core.ui.view.state

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.LocalThemeIsDark
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpColors
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion

/**
 * Сцена состояния (ошибка, не найдено, пусто) — генерируется из `scripts/state-art/state_art.py`. Цвета ролей
 * считаются из текущей темы, поэтому сцена следует пользовательской теме. Размер задаёт вызывающий, пропорции 4:3.
 * Одноразовое движение при появлении снимается при [still] и «Уменьшить движение».
 */
@Composable
fun CmpStateArt(scene: CmpStateScene, modifier: Modifier = Modifier, still: Boolean = false) {
    val colors = CmpTheme.colors
    val dark = LocalThemeIsDark.current.value
    val palette = remember(colors, dark) { StateArtRole.entries.map { colors.stateArtColor(it, dark) } }
    val moving = !still && !cmpReduceMotion()
    val progress = remember(scene) { Animatable(if (moving) 0f else 1f) }
    LaunchedEffect(progress, moving) {
        if (moving) {
            progress.animateTo(1f, tween(CmpMotion.STANDARD_MS, easing = CmpMotion.standardEasing))
        } else {
            progress.snapTo(1f)
        }
    }
    val elements = scene.artElements()
    Canvas(modifier.aspectRatio(STATE_ART_WIDTH / STATE_ART_HEIGHT)) {
        val shown = progress.value
        scale(size.width / STATE_ART_WIDTH, size.height / STATE_ART_HEIGHT, pivot = Offset.Zero) {
            elements.forEach { drawElement(it, palette[it.role.ordinal], shown) }
        }
    }
}

internal class StateArtElement(
    private val pathData: String,
    val role: StateArtRole,
    val stroke: Float? = null,
    val alpha: Float = 1f,
    val anim: StateArtAnim? = null,
) {
    val path: Path by lazy { PathParser().parsePathString(pathData).toPath() }
    val bounds: Rect by lazy { path.getBounds() }
    val style: DrawStyle by lazy {
        stroke?.let { Stroke(width = it, cap = StrokeCap.Round, join = StrokeJoin.Round) } ?: Fill
    }
}

internal class StateArtMotion(
    val degrees: Float = 0f,
    val pivotX: Float = 0f,
    val pivotY: Float = 0f,
    val offsetY: Float = 0f,
    val fade: Boolean = false,
)

internal fun CmpColors.artToken(color: Color): Color =
    if (color.alpha < 1f) color.compositeOver(backgroundPagePrimary) else color

internal fun CmpColors.artMix(color: Color, base: Color, percent: Int): Color =
    lerp(artToken(base), artToken(color), percent / PERCENT)

private fun DrawScope.drawElement(element: StateArtElement, color: Color, shown: Float) {
    val motion = element.anim?.motion()
    val rest = 1f - shown
    if (motion == null || rest <= 0f) {
        drawPath(element.path, color, element.alpha, element.style)
        return
    }
    val alpha = if (motion.fade) element.alpha * shown else element.alpha
    val box = element.bounds
    withTransform({
        translate(top = motion.offsetY * rest)
        rotate(
            motion.degrees * rest,
            Offset(box.left + box.width * motion.pivotX, box.top + box.height * motion.pivotY),
        )
    }) {
        drawPath(element.path, color, alpha, element.style)
    }
}

private const val PERCENT = 100f
