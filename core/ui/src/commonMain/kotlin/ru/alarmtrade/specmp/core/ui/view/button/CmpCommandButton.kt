package ru.alarmtrade.specmp.core.ui.view.button

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.effect.cmpReduceMotion
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.core.ui.view.text.cmpTextLinesHeight

/** Итог команды на блок: ждёт нажатия, отправляется (повтор заблокирован), отправлено, не выполнено. */
enum class CmpCommandStatus { Idle, Sending, Done, Failed }

/**
 * Цвет значка в покое: обычная — бренд, [Caution] — двигает или шумит, [Danger] — опасная, [Muted] — сейчас не
 * выполнить, но нажимается (причину показывает экран): значок и подпись вторичным цветом.
 */
enum class CmpCommandTone { Normal, Caution, Danger, Muted }

/**
 * [Row] — строка 56dp: значок слева, подпись и строка состояния (диагностика); [Tile] — плитка 104dp и [Square] —
 * квадрат 72dp: значок с кольцом сверху, подпись снизу (команды «Проверки состояния»); подпись с переносом строки в
 * [Square] — две строки и значок меньше.
 */
enum class CmpCommandLayout { Row, Tile, Square }

/**
 * Кнопка команды на блок. [caption] — строка состояния: в [CmpCommandLayout.Row] видна под подписью, в плитках —
 * только для доступности. [onClick] `null` — жест задаёт вызывающий через [modifier] (удержание, свой pressable).
 * [holdProgress] 0…1 — прогресс удержания: заливка слева в строке, кольцо у значка в плитках.
 */
@Composable
fun CmpCommandButton(
    label: String,
    icon: Painter,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    status: CmpCommandStatus = CmpCommandStatus.Idle,
    caption: String? = null,
    enabled: Boolean = true,
    tone: CmpCommandTone = CmpCommandTone.Normal,
    layout: CmpCommandLayout = CmpCommandLayout.Row,
    holdProgress: Float = 0f,
) {
    val active = enabled && status != CmpCommandStatus.Sending
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    val look = commandLook(status, tone, layout)
    val spec = colorSpec()
    val background by animateColorAsState(look.background, spec, label = "command-bg")
    val border by animateColorAsState(look.border, spec, label = "command-border")
    val iconTint by animateColorAsState(look.icon, spec, label = "command-icon")
    val base = modifier
        .then(if (onClick != null) Modifier.cmpPressable(onClick, enabled = active, shape = shape) else Modifier)
        .semantics { if (caption != null) stateDescription = caption }
    val tint = if (active) iconTint else iconTint.dim()
    val content = CommandContent(label, icon, status, caption, active, tint, look.label)
    if (layout == CmpCommandLayout.Row) {
        CommandRow(content, holdProgress, base.clip(shape).background(background, shape))
    } else {
        CommandTile(
            content = content,
            size = when {
                layout == CmpCommandLayout.Tile -> TileSize.Tile
                '\n' in label -> TileSize.SquareTwoLines
                else -> TileSize.Square
            },
            holdProgress = holdProgress,
            modifier = base,
            decorationModifier = Modifier.background(background, shape).border(CmpBorderWidth.listItem, border, shape),
        )
    }
}

@Immutable
private class CommandContent(
    val label: String,
    val icon: Painter,
    val status: CmpCommandStatus,
    val caption: String?,
    val active: Boolean,
    val tint: Color,
    val ink: Color,
)

@Composable
private fun CommandRow(content: CommandContent, holdProgress: Float, modifier: Modifier) {
    val colors = CmpTheme.colors
    val fill = colors.brandPrimaryDefault.copy(alpha = HOLD_FILL_ALPHA)
    CmpRow(
        modifier = modifier
            .drawBehind {
                if (holdProgress >
                    0f
                ) {
                    drawRect(fill, size = Size(size.width * holdProgress.coerceAtMost(1f), size.height))
                }
            }
            .heightIn(min = CmpSize.buttonXl)
            .padding(horizontal = CmpSpacing.space12, vertical = CmpSpacing.space4),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpBox(modifier = Modifier.size(CmpSize.iconM), contentAlignment = Alignment.Center) {
            when (content.status) {
                CmpCommandStatus.Sending -> CmpCircularProgressIndicator(
                    modifier = Modifier.size(RowSpinner),
                    strokeWidth = RingStroke,
                    color = colors.brandPrimaryDefault,
                    trackColor = colors.brandPrimaryDefault.copy(alpha = SPINNER_TRACK_ALPHA),
                )

                CmpCommandStatus.Done -> CmpIcon(
                    icon = CmpIcons.CheckCircle,
                    contentDescription = null,
                    tint = content.tint,
                )

                CmpCommandStatus.Failed -> CmpIcon(
                    icon = CmpIcons.AlertCircle,
                    contentDescription = null,
                    tint = content.tint,
                )

                CmpCommandStatus.Idle -> CmpIcon(
                    painter = content.icon,
                    contentDescription = null,
                    tint = content.tint,
                    modifier = Modifier.size(CmpSize.iconM),
                )
            }
        }
        CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CaptionGap)) {
            val ink = colors.foregroundOnDarkPrimaryDefault
            CmpText(
                text = content.label,
                style = CmpTextStyle.Headline3,
                color = if (content.active || content.status == CmpCommandStatus.Sending) {
                    content.ink
                } else {
                    content.ink.dim()
                },
            )
            if (content.caption != null) {
                CmpText(
                    text = content.caption,
                    style = CmpTextStyle.Paragraph3,
                    color = if (content.status ==
                        CmpCommandStatus.Idle
                    ) {
                        colors.foregroundOnDarkSecondaryDefault
                    } else {
                        ink
                    },
                )
            }
        }
    }
}

@Composable
private fun CommandTile(
    content: CommandContent,
    size: TileSize,
    holdProgress: Float,
    modifier: Modifier,
    decorationModifier: Modifier,
) {
    val labelHeight = cmpTextLinesHeight(size.label, size.maxLines)
    CmpColumn(
        modifier = modifier
            .height(maxOf(size.height, size.padding * 2 + size.ring + CmpSpacing.space4 + labelHeight))
            .then(decorationModifier)
            .padding(horizontal = CmpSpacing.space8, vertical = size.padding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4, Alignment.CenterVertically),
    ) {
        CmpBox(modifier = Modifier.size(size.ring), contentAlignment = Alignment.Center) {
            when {
                content.status == CmpCommandStatus.Sending -> CmpCircularProgressIndicator(
                    modifier = Modifier.size(size.ring),
                    strokeWidth = RingStroke,
                    color = content.tint,
                )

                holdProgress > 0f -> CmpCircularProgressIndicator(
                    modifier = Modifier.size(size.ring),
                    progress = holdProgress,
                    strokeWidth = RingStroke,
                    color = content.tint,
                )
            }
            CmpIcon(
                painter = content.icon,
                contentDescription = null,
                tint = content.tint,
                modifier = Modifier.size(size.icon),
            )
        }
        CmpBox(modifier = Modifier.fillMaxWidth().height(labelHeight), contentAlignment = Alignment.Center) {
            CmpText(
                text = content.label,
                style = size.label,
                color = content.ink,
                textAlign = TextAlign.Center,
                maxLines = size.maxLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private enum class TileSize(
    val height: Dp,
    val ring: Dp,
    val icon: Dp,
    val padding: Dp,
    val label: CmpTextStyle,
    val maxLines: Int,
) {
    Square(72.dp, 40.dp, 34.dp, CmpSpacing.space4, CmpTextStyle.Additional0, 1),
    SquareTwoLines(72.dp, 28.dp, CmpSize.iconM, CmpSpacing.space4, CmpTextStyle.Additional0, 2),
    Tile(104.dp, 52.dp, CmpSize.iconXl, CmpSpacing.space8, CmpTextStyle.Headline3, 2),
}

@Immutable
private data class CommandLook(val background: Color, val border: Color, val icon: Color, val label: Color)

@Composable
private fun commandLook(status: CmpCommandStatus, tone: CmpCommandTone, layout: CmpCommandLayout): CommandLook {
    val colors = CmpTheme.colors
    val tiles = layout != CmpCommandLayout.Row
    return when (status) {
        CmpCommandStatus.Done -> CommandLook(
            background = colors.successHighlight,
            border = if (tiles) colors.successDefault.copy(alpha = TONE_BORDER_ALPHA) else Color.Transparent,
            icon = colors.successDefault,
            label = colors.foregroundOnDarkPrimaryDefault,
        )

        CmpCommandStatus.Failed -> CommandLook(
            background = colors.errorHighlight,
            border = if (tiles) colors.errorDefault.copy(alpha = TONE_BORDER_ALPHA) else Color.Transparent,
            icon = colors.errorDefault,
            label = colors.foregroundOnDarkPrimaryDefault,
        )

        CmpCommandStatus.Idle, CmpCommandStatus.Sending -> CommandLook(
            background = colors.backgroundSurfaceHighlight,
            border = if (tiles) colors.borderHighlight else Color.Transparent,
            icon = when (tone) {
                CmpCommandTone.Normal -> colors.brandPrimaryDefault
                CmpCommandTone.Caution -> colors.warningDefault
                CmpCommandTone.Danger -> colors.errorDefault
                CmpCommandTone.Muted -> colors.foregroundOnDarkSecondaryDefault
            },
            label = if (tone == CmpCommandTone.Muted) {
                colors.foregroundOnDarkSecondaryDefault
            } else {
                colors.foregroundOnDarkPrimaryDefault
            },
        )
    }
}

@Composable
private fun colorSpec(): AnimationSpec<Color> =
    if (cmpReduceMotion()) snap() else tween(COLOR_MS, easing = CmpMotion.standardEasing)

private fun Color.dim(): Color = copy(alpha = alpha * DISABLED_ALPHA)

private val RingStroke = 3.dp
private val RowSpinner = 22.dp
private val CaptionGap = 1.dp
private const val COLOR_MS = 250
private const val DISABLED_ALPHA = 0.38f
private const val TONE_BORDER_ALPHA = 0.3f
private const val HOLD_FILL_ALPHA = 0.24f
private const val SPINNER_TRACK_ALPHA = 0.25f
