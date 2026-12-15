package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpSurface
import ru.alarmtrade.specmp.core.ui.view.surface.CmpTag
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.StatusTone
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.TileContent
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.TileCorner
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.TileVariant
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.dotColor
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.rememberTilePulse
import ru.alarmtrade.specmp.feature.mountassistant.presentation.components.tileFrame

private val RowMinHeight = CmpSize.touchMin + CmpSpacing.space4
private const val ROW_TITLE_LINES = 2

/** Строки ассистента одной группой: общая рамка со скруглением, между строками — разделители (ставит вызывающий). */
@Composable
internal fun AssistantRowGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = CmpTheme.colors
    CmpSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CmpRadius.cardMedium),
        color = colors.backgroundSurfaceCard,
        border = BorderStroke(CmpBorderWidth.listItem, colors.borderHighlight),
    ) {
        CmpColumn(content = content)
    }
}

/**
 * Строка пульта и найденного: без своей рамки, живёт внутри [AssistantRowGroup]. У настройки значка слева нет.
 * [title] — заголовок с подсветкой совпадения, [subtitle] — вместо подписи плитки (у найденной настройки — раздел).
 */
@Composable
internal fun AssistantRow(
    content: TileContent,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    title: AnnotatedString? = null,
    subtitle: String = content.subtitle,
    pulseSeq: Long? = null,
) {
    val colors = CmpTheme.colors
    val filled = content.filled && !content.blocked
    val pulse = rememberTilePulse(pulseSeq)
    val ink = if (filled) colors.onBrand else colors.foregroundOnDarkPrimaryDefault
    CmpRow(
        modifier = modifier
            .heightIn(min = RowMinHeight)
            .background(
                when {
                    filled -> colors.brandPrimaryDefault
                    content.blocked -> colors.backgroundSurfaceHighlight
                    else -> Color.Transparent
                },
            )
            .tileFrame(pulse = { pulse.value }, ring = colors.brandPrimaryDefault, dashed = null, corner = Dp.Hairline)
            .cmpPressable(onClick = onClick)
            .padding(horizontal = CmpSpacing.space12, vertical = CmpSpacing.space4)
            .testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (content.variant != TileVariant.SETTING) {
            CmpIcon(
                icon = content.icon,
                contentDescription = null,
                modifier = Modifier.size(CmpSize.iconM),
                tint = when {
                    filled -> ink
                    content.blocked -> colors.foregroundOnDarkSecondaryDefault
                    else -> colors.brandPrimaryDefault
                },
            )
        }
        CmpColumn(modifier = Modifier.weight(1f)) {
            // На залитой строке подсветка совпадения сливается с фоном: заголовок без неё.
            if (title != null && !filled) {
                CmpText(
                    text = title,
                    style = CmpTextStyle.Headline2,
                    color = ink,
                    maxLines = ROW_TITLE_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                CmpText(
                    text = content.title,
                    style = CmpTextStyle.Headline2,
                    color = ink,
                    maxLines = ROW_TITLE_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            RowSubtitle(content, subtitle, filled)
        }
        RowTrailing(content, filled)
    }
}

@Composable
private fun RowSubtitle(content: TileContent, subtitle: String, filled: Boolean) {
    if (subtitle.isBlank()) return
    val colors = CmpTheme.colors
    val tone = content.tone
    val warn = tone == StatusTone.WARN || tone == StatusTone.LOCK
    CmpRow(
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tone != null && content.variant == TileVariant.TOPIC && !content.blocked) {
            CmpBox(modifier = Modifier.size(CmpSpacing.space8).background(tone.dotColor(), CircleShape))
        }
        CmpText(
            text = subtitle,
            style = CmpTextStyle.Paragraph3,
            color = when {
                filled -> colors.onBrand
                content.blocked || warn -> colors.warningDefault
                else -> colors.foregroundOnDarkSecondaryDefault
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RowTrailing(content: TileContent, filled: Boolean) {
    if (content.value != null) {
        CmpTag(text = content.value)
        return
    }
    val colors = CmpTheme.colors
    val corner = when {
        content.blocked -> CmpIcons.Lock
        content.corner == TileCorner.MORE -> CmpIcons.ChevronRight
        content.corner == TileCorner.OPENS -> CmpIcons.OpenInNew
        else -> return
    }
    CmpIcon(
        icon = corner,
        contentDescription = null,
        modifier = Modifier.size(CmpSize.iconM),
        tint = if (filled) colors.onBrand else colors.foregroundOnDarkSecondaryDefault,
    )
}
