package ru.alarmtrade.specmp.feature.device.state.ui.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.devicestate_pult_msg_hold_hint
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressScale
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand

private const val BORDER_ALPHA = 0.3f
private val SpinnerStroke = 2.dp

/**
 * Плашка экрана: иконка | заголовок и текст | действие справа — удержанием, как команды. [neutral] — тон Info.
 * [sharedHold] — удержание пульта: прогресс и подсказку рисует силуэт машины, а не кнопка и текст плашки.
 */
@Composable
internal fun CheckStateBanner(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    icon: CmpIcons? = null,
    neutral: Boolean = false,
    busy: Boolean = false,
    action: String? = null,
    actionEnabled: Boolean = true,
    actionCommand: StateCommand? = null,
    sharedHold: HoldState? = null,
    onAction: () -> Unit = {},
) {
    val colors = CmpTheme.colors
    val fill = if (neutral) colors.infoHighlight else colors.warningHighlight
    val accent = if (neutral) colors.infoDefault else colors.warningDefault
    val shape = RoundedCornerShape(CmpRadius.cardSmall)
    val ownHold = remember { HoldState() }
    val hint = sharedHold == null && ownHold.hint
    Layout(
        modifier = modifier
            .fillMaxWidth()
            .background(fill, shape)
            .border(CmpBorderWidth.inputs, accent.copy(alpha = BORDER_ALPHA), shape)
            .padding(CmpSpacing.space12),
        content = {
            if (busy) {
                CmpCircularProgressIndicator(
                    modifier = Modifier.size(CmpSize.iconM),
                    strokeWidth = SpinnerStroke,
                    color = accent,
                    trackColor = Color.Transparent,
                )
            } else {
                CmpIcon(
                    icon = icon ?: if (neutral) CmpIcons.Info else CmpIcons.Warning,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(CmpSize.iconM),
                )
            }
            CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
                CmpText(text = title, style = CmpTextStyle.Headline3)
                CmpText(
                    text = if (hint) stringResource(Strings.string.devicestate_pult_msg_hold_hint) else text,
                    style = CmpTextStyle.Paragraph3,
                    color = colors.foregroundOnDarkSecondaryDefault,
                )
            }
            if (action != null) {
                BannerAction(
                    action = action,
                    enabled = actionEnabled,
                    fill = accent.copy(alpha = BORDER_ALPHA),
                    ownHold = ownHold,
                    sharedHold = sharedHold,
                    command = actionCommand,
                    onFire = onAction,
                )
            }
        },
        measurePolicy = BannerPolicy,
    )
}

// Вид — CmpButton, жест — слой поверх: у самой кнопки клик срабатывает по тапу.
@Composable
private fun BannerAction(
    action: String,
    enabled: Boolean,
    fill: Color,
    ownHold: HoldState,
    sharedHold: HoldState?,
    command: StateCommand?,
    onFire: () -> Unit,
) {
    val progress = if (sharedHold == null) holdProgress(ownHold, HOLD_MILLIS) else 0f
    val source = remember { MutableInteractionSource() }
    CmpBox(modifier = Modifier.cmpPressScale(source)) {
        CmpButton(
            onClick = {},
            modifier = Modifier.clearAndSetSemantics {},
            enabled = enabled,
            type = CmpButtonType.Tertiary,
            size = CmpButtonSize.S,
        ) {
            CmpText(text = action, style = CmpTextStyle.Headline3, maxLines = 1, uppercase = true)
        }
        CmpBox(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(CmpRadius.buttons))
                .drawBehind {
                    if (progress > 0f) {
                        drawRect(fill, size = Size(size.width * progress, size.height))
                    }
                }
                .semantics { contentDescription = action }
                .holdToFire(
                    enabled = enabled,
                    millis = HOLD_MILLIS,
                    label = action,
                    state = sharedHold ?: ownHold,
                    owner = command,
                    interactionSource = source,
                    onFire = onFire,
                ),
        )
    }
}

private class BannerGaps(val lead: Dp, val action: Dp)

private val WideGaps = BannerGaps(lead = CmpSpacing.space12, action = CmpSpacing.space12)

private val TightGaps = BannerGaps(lead = CmpSpacing.space8, action = 0.dp)

// Слова текста и подпись кнопки не рвутся и не сжимаются: сначала уже отступы (у кнопки свой внутренний),
// не влезло и так — кнопка под текстом справа.
private val BannerPolicy = MeasurePolicy { measurables, constraints ->
    val width = constraints.maxWidth
    val leading = measurables[0].measure(Constraints())
    val body = measurables[1]
    val button = measurables.getOrNull(2)
    val textMin = body.minIntrinsicWidth(constraints.maxHeight)
    val buttonMin = button?.minIntrinsicWidth(constraints.maxHeight) ?: 0
    val inRow = listOf(WideGaps, TightGaps).firstOrNull {
        button == null || leading.width + it.lead.roundToPx() + textMin + it.action.roundToPx() + buttonMin <= width
    }
    val afterLeading = (width - leading.width - (inRow ?: WideGaps).lead.roundToPx()).coerceAtLeast(0)
    val actionGap = inRow?.action?.roundToPx()
    val action = button?.let {
        val room = if (actionGap != null) afterLeading - actionGap - textMin else width
        val natural = it.maxIntrinsicWidth(constraints.maxHeight)
        it.measure(Constraints(maxWidth = room.coerceIn(buttonMin, maxOf(buttonMin, natural)).coerceAtMost(width)))
    }
    val beside = if (action != null && actionGap != null) action.width + actionGap else 0
    val content = body.measure(Constraints.fixedWidth((afterLeading - beside).coerceAtLeast(0)))
    val top = maxOf(leading.height, content.height, if (actionGap != null) action?.height ?: 0 else 0)
    val belowY = top + CmpSpacing.space8.roundToPx()
    val below = action != null && actionGap == null
    val height = (if (below) belowY + action.height else top).coerceIn(constraints.minHeight, constraints.maxHeight)
    layout(width, height) {
        leading.placeRelative(0, (top - leading.height) / 2)
        content.placeRelative(width - afterLeading, (top - content.height) / 2)
        action?.placeRelative(width - action.width, if (below) belowY else (top - action.height) / 2)
    }
}
