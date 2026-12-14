@file:Suppress("MatchingDeclarationName")

package ru.alarmtrade.specmp.core.ui.view.input

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.cmpDomainColors
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

enum class CmpRatingBarSize(internal val star: Dp, internal val hit: Dp, internal val gap: Dp) {
    Large(star = 48.dp, hit = 56.dp, gap = 4.dp),
    Compact(star = 28.dp, hit = 48.dp, gap = 0.dp),
}

const val CMP_RATING_MAX = 5

@Composable
fun CmpRatingBar(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    labels: List<String> = emptyList(),
    placeholder: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    size: CmpRatingBarSize = CmpRatingBarSize.Large,
    contentDescription: String? = null,
) {
    val sources = remember { List(CMP_RATING_MAX) { MutableInteractionSource() } }
    val hovered = sources.mapIndexedNotNull { index, source ->
        val isHovered by source.collectIsHoveredAsState()
        (index + 1).takeIf { isHovered }
    }.maxOrNull()
    val shown = if (enabled) hovered ?: value else value
    val caption = ratingCaption(shown, labels, placeholder, error)
    val select: (Int) -> Unit = { if (enabled) onValueChange(it.coerceIn(1, CMP_RATING_MAX)) }
    CmpColumn(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        CmpRow(
            modifier = Modifier
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .selectableGroup()
                .semantics {
                    contentDescription?.let { this.contentDescription = it }
                    error?.let { this.error(it) }
                }
                .ratingKeys(enabled, value, select),
            horizontalArrangement = Arrangement.spacedBy(size.gap),
        ) {
            for (star in 1..CMP_RATING_MAX) {
                RatingStar(
                    filled = star <= shown,
                    selected = star == value,
                    label = labels.getOrNull(star - 1) ?: star.toString(),
                    isError = error != null,
                    enabled = enabled,
                    size = size,
                    source = sources[star - 1],
                    onClick = { select(star) },
                )
            }
        }
        if (caption != null) RatingCaption(caption, isError = error != null, active = shown > 0, size = size)
    }
}

@Composable
private fun RatingStar(
    filled: Boolean,
    selected: Boolean,
    label: String,
    isError: Boolean,
    enabled: Boolean,
    size: CmpRatingBarSize,
    source: MutableInteractionSource,
    onClick: () -> Unit,
) {
    val colors = CmpTheme.colors
    val domain = cmpDomainColors()
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, tween(PRESS_MILLIS), label = "rating-press")
    val tint = when {
        filled -> domain.rating
        isError -> colors.errorDefault
        else -> colors.foregroundOnDarkSecondaryDefault
    }
    CmpBox(
        modifier = Modifier
            .size(size.hit)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(if (focused) Modifier.border(CmpBorderWidth.focus, colors.borderFocus, CircleShape) else Modifier)
            .then(if (pressed) Modifier.background(domain.ratingHighlight, CircleShape) else Modifier)
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = source,
                indication = null,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        CmpIcon(
            icon = if (filled) CmpIcons.StarFilled else CmpIcons.StarBorder,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size.star),
        )
    }
}

@Composable
private fun RatingCaption(text: String, isError: Boolean, active: Boolean, size: CmpRatingBarSize) {
    val colors = CmpTheme.colors
    val color = when {
        isError -> colors.errorDefault
        active -> colors.foregroundOnDarkPrimaryDefault
        else -> colors.foregroundOnDarkSecondaryDefault
    }
    CmpRow(
        modifier = Modifier.semantics { if (isError) liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (isError) {
            CmpIcon(
                CmpIcons.ErrorOutline,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp),
            )
        }
        CmpText(
            text = text,
            style = if (size == CmpRatingBarSize.Large) CmpTextStyle.Headline2 else CmpTextStyle.Headline3,
            color = color,
        )
    }
}

private fun ratingCaption(shown: Int, labels: List<String>, placeholder: String?, error: String?): String? =
    error ?: labels.getOrNull(shown - 1)?.takeIf { shown > 0 } ?: placeholder

private fun Modifier.ratingKeys(enabled: Boolean, value: Int, select: (Int) -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        if (!enabled || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val next = nextRating(value, event.key) ?: return@onPreviewKeyEvent false
        select(next)
        true
    }

internal fun nextRating(value: Int, key: Key): Int? = when (key) {
    Key.DirectionRight, Key.DirectionUp -> (value + 1).coerceAtMost(CMP_RATING_MAX)
    Key.DirectionLeft, Key.DirectionDown -> (value - 1).coerceAtLeast(1)
    Key.MoveHome -> 1
    Key.MoveEnd -> CMP_RATING_MAX
    else -> null
}

private const val DISABLED_ALPHA = 0.5f
private const val PRESSED_SCALE = 0.9f
private const val PRESS_MILLIS = 120
