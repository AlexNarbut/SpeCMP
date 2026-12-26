@file:Suppress("MatchingDeclarationName")

package ru.alarmtrade.specmp.core.ui.view.state

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.common_state_btn_add
import ru.alarmtrade.specmp.core.localization.resources.common_state_btn_reset_filters
import ru.alarmtrade.specmp.core.localization.resources.common_state_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.common_state_loading
import ru.alarmtrade.specmp.core.localization.resources.common_state_msg_empty
import ru.alarmtrade.specmp.core.localization.resources.common_state_msg_failure
import ru.alarmtrade.specmp.core.localization.resources.common_state_msg_load_error
import ru.alarmtrade.specmp.core.localization.resources.common_state_msg_not_found
import ru.alarmtrade.specmp.core.localization.resources.common_state_title_empty
import ru.alarmtrade.specmp.core.localization.resources.common_state_title_failure
import ru.alarmtrade.specmp.core.localization.resources.common_state_title_load_error
import ru.alarmtrade.specmp.core.localization.resources.common_state_title_not_found
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.custom.LocalCmpTextScale
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.effect.cmpBorder
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/** Что стоит над заголовком плашки: сцена [CmpStateArt], знак-иконка в круге или ничего. */
@Immutable
sealed interface CmpStateVisual {
    data object Art : CmpStateVisual

    data object None : CmpStateVisual

    data class Icon(val icon: CmpIcons) : CmpStateVisual
}

/**
 * Плашка состояния вместо содержимого: картинка → заголовок → пояснение → одно действие ([onAction] `null` — без
 * кнопки). [scene] задаёт сцену, тексты по умолчанию и тон: ошибки и «не найдено» — нейтральная карточка с кнопкой
 * Secondary, «пусто» — мягкий тон бренда с кнопкой Accent. Картинка скрывается при крупном тексте и когда плашка
 * с ней не помещается по высоте (ограничения родителя, внутри [CmpStateArea] — его высота). [actionModifier] —
 * модификатор кнопки (`testTag` действия).
 */
@Composable
fun CmpStatePlaque(
    scene: CmpStateScene,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actionModifier: Modifier = Modifier,
    title: String = scene.defaultTitle(),
    text: String? = scene.defaultText(),
    actionText: String = scene.defaultAction(),
    visual: CmpStateVisual = CmpStateVisual.Art,
    actionLoading: Boolean = false,
    still: Boolean = false,
) {
    val large = cmpLargeText()
    val top = if (large) CmpSpacing.space24 else CmpSpacing.space32
    val bottom = if (large) CmpSpacing.space16 else CmpSpacing.space24
    val areaHeight = LocalCmpStateAreaHeight.current
    PlaqueFrame(
        scene = scene,
        shape = RoundedCornerShape(CmpRadius.cardLarge),
        padding = PaddingValues(
            start = if (large) CmpSpacing.space16 else CmpSpacing.space24,
            end = if (large) CmpSpacing.space16 else CmpSpacing.space24,
            top = top,
            bottom = bottom,
        ),
        modifier = modifier,
    ) {
        ArtOrNothing(
            art = if (visual == CmpStateVisual.Art && !large) {
                { CmpStateArt(scene, Modifier.size(ArtWidth, ArtHeight), still = still) }
            } else {
                null
            },
            budget = if (areaHeight.isSpecified) areaHeight - top - bottom else Dp.Infinity,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            ) {
                if (visual is CmpStateVisual.Icon) StateSign(visual.icon)
                CmpText(text = title, style = CmpTextStyle.Headline1, textAlign = TextAlign.Center)
                text?.let {
                    CmpText(
                        text = it,
                        style = CmpTextStyle.Paragraph2,
                        color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                        textAlign = TextAlign.Center,
                    )
                }
                if (onAction != null) {
                    CmpButton(
                        text = actionText,
                        onClick = onAction,
                        type = scene.actionType(),
                        modifier = actionModifier.padding(top = CmpSpacing.space8),
                        loading = actionLoading,
                        fullWidth = true,
                    )
                }
            }
        }
    }
}

/**
 * Картинка над текстами плашки — только если вся плашка помещается по высоте: в ограничения родителя и в [budget]
 * (высота [CmpStateArea] без отступов плашки, внутри прокрутки ограничений нет). Не помещается — тексты и действие
 * без картинки.
 */
@Composable
private fun ArtOrNothing(art: (@Composable () -> Unit)?, budget: Dp, body: @Composable () -> Unit) {
    Layout(
        content = {
            Box(Modifier.layoutId(TEXTS)) { body() }
            if (art != null) Box(Modifier.layoutId(ART)) { art() }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val bodyPlace = measurables.first { it.layoutId == TEXTS }.measure(Constraints(maxWidth = width))
        val gap = CmpSpacing.space12.roundToPx()
        val limit = minOf(
            constraints.maxHeight,
            if (budget == Dp.Infinity) Constraints.Infinity else budget.roundToPx(),
        )
        val artPlace = measurables.firstOrNull { it.layoutId == ART }?.measure(Constraints(maxWidth = width))
            ?.takeIf { bodyPlace.height + gap + it.height <= limit }
        val artSpace = artPlace?.let { it.height + gap } ?: 0
        layout(width, artSpace + bodyPlace.height) {
            artPlace?.placeRelative((width - artPlace.width) / 2, 0)
            bodyPlace.placeRelative(0, artSpace)
        }
    }
}

/**
 * Плашка-строка внутри блока: знак в круге, заголовок и пояснение, кнопка Secondary S справа; в узком окне кнопка
 * уходит под текст вправо, при крупном тексте — столбец без знака с кнопкой во всю ширину.
 */
@Composable
fun CmpStatePlaqueRow(
    scene: CmpStateScene,
    icon: CmpIcons,
    onAction: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actionModifier: Modifier = Modifier,
    title: String = scene.defaultTitle(),
    text: String? = scene.defaultText(),
    actionText: String = scene.defaultAction(),
    actionLoading: Boolean = false,
) {
    val large = cmpLargeText()
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    if (large) {
        PlaqueFrame(scene, shape, PaddingValues(CmpSpacing.space16), modifier) {
            Column(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
                RowTexts(title, text)
                if (onAction != null) {
                    CmpButton(
                        text = actionText,
                        onClick = onAction,
                        type = CmpButtonType.Secondary,
                        size = CmpButtonSize.S,
                        modifier = actionModifier,
                        loading = actionLoading,
                        fullWidth = true,
                    )
                }
            }
        }
        return
    }
    PlaqueFrame(
        scene = scene,
        shape = shape,
        padding = PaddingValues(
            start = CmpSpacing.space16,
            end = CmpSpacing.space12,
            top = CmpSpacing.space12,
            bottom = CmpSpacing.space12,
        ),
        modifier = modifier,
    ) {
        WrapRow(
            sign = { StateSign(icon) },
            texts = { RowTexts(title, text) },
            action = onAction?.let { click ->
                {
                    CmpButton(
                        text = actionText,
                        onClick = click,
                        type = CmpButtonType.Secondary,
                        size = CmpButtonSize.S,
                        modifier = actionModifier,
                        loading = actionLoading,
                    )
                }
            },
        )
    }
}

/** Загрузка в том же каркасе: индикатор в слоте картинки и подпись. */
@Composable
fun CmpStatePlaqueLoading(
    modifier: Modifier = Modifier,
    text: String = stringResource(Strings.string.common_state_loading),
) {
    PlaqueFrame(
        scene = null,
        shape = RoundedCornerShape(CmpRadius.cardLarge),
        padding = PaddingValues(CmpSpacing.space24),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        ) {
            Box(Modifier.height(LoadingSlotHeight), contentAlignment = Alignment.Center) {
                CmpCircularProgressIndicator(Modifier.size(SpinnerSize))
            }
            CmpText(
                text = text,
                style = CmpTextStyle.Paragraph2,
                color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun PlaqueFrame(
    scene: CmpStateScene?,
    shape: Shape,
    padding: PaddingValues,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val empty = scene == CmpStateScene.Empty
    val error = scene == CmpStateScene.ErrorRemote || scene == CmpStateScene.ErrorLocal
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        PlaqueSurface(empty, error, shape, padding, content)
    }
}

@Composable
private fun PlaqueSurface(
    empty: Boolean,
    error: Boolean,
    shape: Shape,
    padding: PaddingValues,
    content: @Composable () -> Unit,
) {
    val colors = CmpTheme.colors
    Box(
        modifier = Modifier
            .widthIn(max = CmpSize.stateMaxWidth)
            .fillMaxWidth()
            .clip(shape)
            .background(if (empty) colors.brandPrimaryHighlight else colors.backgroundSurfaceCard)
            .then(
                if (empty) Modifier else Modifier.cmpBorder(CmpBorderWidth.listItem, colors.borderHighlight, shape),
            )
            .then(if (error) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier)
            .padding(padding),
    ) {
        content()
    }
}

@Composable
private fun StateSign(icon: CmpIcons) {
    Box(
        modifier = Modifier
            .size(CmpSize.iconXl)
            .clip(RoundedCornerShape(CmpRadius.icon))
            .background(CmpTheme.colors.backgroundSurfaceHighlight),
        contentAlignment = Alignment.Center,
    ) {
        CmpIcon(
            icon = icon,
            contentDescription = null,
            tint = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            modifier = Modifier.size(CmpSize.iconM),
        )
    }
}

@Composable
private fun RowTexts(title: String, text: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
        CmpText(text = title, style = CmpTextStyle.Headline3)
        text?.let {
            CmpText(
                text = it,
                style = CmpTextStyle.Paragraph3,
                color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            )
        }
    }
}

@Composable
private fun WrapRow(sign: @Composable () -> Unit, texts: @Composable () -> Unit, action: (@Composable () -> Unit)?) {
    Layout(
        content = {
            Box(Modifier.layoutId(SIGN)) { sign() }
            Box(Modifier.layoutId(TEXTS)) { texts() }
            if (action != null) Box(Modifier.layoutId(ACTION)) { action() }
        },
    ) { measurables, constraints ->
        val gap = CmpSpacing.space12.roundToPx()
        val width = constraints.maxWidth
        val loose = Constraints(maxWidth = width)
        val signPlace = measurables.first { it.layoutId == SIGN }.measure(loose)
        val button = measurables.firstOrNull { it.layoutId == ACTION }?.measure(loose)
        val buttonSpace = button?.let { it.width + gap } ?: 0
        val textSpace = width - signPlace.width - gap
        val inline = textSpace - buttonSpace >= TextMinWidth.roundToPx()
        val textWidth = (if (inline) textSpace - buttonSpace else textSpace).coerceAtLeast(0)
        val textsPlace = measurables.first { it.layoutId == TEXTS }.measure(Constraints(maxWidth = textWidth))
        val rowHeight = maxOf(signPlace.height, textsPlace.height, if (inline) button?.height ?: 0 else 0)
        val height = if (inline || button == null) rowHeight else rowHeight + gap + button.height
        layout(width, height) {
            signPlace.placeRelative(0, (rowHeight - signPlace.height) / 2)
            textsPlace.placeRelative(signPlace.width + gap, (rowHeight - textsPlace.height) / 2)
            button?.let {
                if (inline) {
                    it.placeRelative(width - it.width, (rowHeight - it.height) / 2)
                } else {
                    it.placeRelative(width - it.width, rowHeight + gap)
                }
            }
        }
    }
}

@Composable
private fun cmpLargeText(): Boolean = LocalDensity.current.fontScale * LocalCmpTextScale.current >= LARGE_TEXT_SCALE

private fun CmpStateScene.actionType(): CmpButtonType =
    if (this == CmpStateScene.Empty) CmpButtonType.Accent else CmpButtonType.Secondary

@Composable
private fun CmpStateScene.defaultTitle(): String = stringResource(
    when (this) {
        CmpStateScene.ErrorRemote -> Strings.string.common_state_title_load_error
        CmpStateScene.ErrorLocal -> Strings.string.common_state_title_failure
        CmpStateScene.NotFound -> Strings.string.common_state_title_not_found
        CmpStateScene.Empty -> Strings.string.common_state_title_empty
    },
)

@Composable
private fun CmpStateScene.defaultText(): String = stringResource(
    when (this) {
        CmpStateScene.ErrorRemote -> Strings.string.common_state_msg_load_error
        CmpStateScene.ErrorLocal -> Strings.string.common_state_msg_failure
        CmpStateScene.NotFound -> Strings.string.common_state_msg_not_found
        CmpStateScene.Empty -> Strings.string.common_state_msg_empty
    },
)

@Composable
private fun CmpStateScene.defaultAction(): String = stringResource(
    when (this) {
        CmpStateScene.ErrorRemote, CmpStateScene.ErrorLocal -> Strings.string.common_state_btn_retry
        CmpStateScene.NotFound -> Strings.string.common_state_btn_reset_filters
        CmpStateScene.Empty -> Strings.string.common_state_btn_add
    },
)

private const val SIGN = "sign"
private const val TEXTS = "texts"
private const val ACTION = "action"
private const val ART = "art"
private const val LARGE_TEXT_SCALE = 1.5f
private val ArtWidth = 168.dp
private val ArtHeight = 126.dp
private val LoadingSlotHeight = 84.dp
private val SpinnerSize = 48.dp
private val TextMinWidth = 200.dp
