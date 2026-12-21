package ru.alarmtrade.specmp.feature.device.state.ui.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_a11y_program
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_format_a11y_more
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_format_alarm
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_format_stale
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_loading_first
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_msg_online
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_msg_program
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_msg_program_exit
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_msg_service
import ru.alarmtrade.specmp.core.localization.resources.devicestate_hero_status_alarm
import ru.alarmtrade.specmp.core.localization.resources.devicestate_pill_msg_program
import ru.alarmtrade.specmp.core.localization.resources.devicestate_pill_msg_program_exit
import ru.alarmtrade.specmp.core.localization.resources.devicestate_pill_msg_service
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
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.progress.CmpSkeleton
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpClickableCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.state.domain.model.DeviceEventKind
import ru.alarmtrade.specmp.feature.device.state.domain.model.SecurityState
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateState
import specmp.feature.device.state.generated.resources.Res
import specmp.feature.device.state.generated.resources.devicestate_cmd_program_mode_enable
import specmp.feature.device.state.generated.resources.devicestate_status_active_arm
import specmp.feature.device.state.generated.resources.devicestate_status_arm
import specmp.feature.device.state.generated.resources.devicestate_status_disarm
import specmp.feature.device.state.generated.resources.devicestate_status_sensors

internal const val CHECK_STATE_HERO_TAG = "devicestate_hero"
private const val TONE_BORDER_ALPHA = 0.3f
private val HeroMinHeight = 72.dp
private val DotSize = 12.dp
private val DotRing = 2.dp
private val DotInset = 1.dp
private const val TITLE_SKELETON_FRACTION = 0.55f
private val SpinnerStroke = 2.5.dp
private const val DOT_PULSE_MILLIS = 600
private const val DOT_MIN_SCALE = 0.6f
private const val FLASH_MILLIS = 1_800
private const val FLASH_ALPHA = 0.45f

@Composable
internal fun StatusHero(state: CheckStateState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val vehicle = state.vehicle
    val style = heroStyle(state, mode = state.programMark)
    val tappable = state.heroSheet != null
    val title = heroTitle(state)
    val subtitle = heroSubtitle(state)
    val a11y = if (tappable) heroA11y(state, title, subtitle) else null
    val cardModifier = modifier
        .fillMaxWidth()
        .testTag(CHECK_STATE_HERO_TAG)
        .then(if (a11y != null) Modifier.semantics { contentDescription = a11y } else Modifier)
    val border = BorderStroke(CmpBorderWidth.listItem, style.border)
    val content: @Composable ColumnScope.() -> Unit = {
        CmpBox(modifier = Modifier.fillMaxWidth()) {
            GuardFlash(
                on = state.guardChanged,
                key = state.tick,
                color = style.accent,
                modifier = Modifier.matchParentSize(),
            )
            CmpRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = HeroMinHeight)
                    .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space12)
                    .then(if (tappable) Modifier.clearAndSetSemantics {} else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            ) {
                CmpBox(
                    modifier = Modifier.size(CmpSize.iconXl).background(style.iconBackground, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.programExit) {
                        CmpCircularProgressIndicator(
                            modifier = Modifier.size(CmpSize.iconM),
                            strokeWidth = SpinnerStroke,
                            color = style.iconTint,
                            trackColor = Color.Transparent,
                        )
                    } else {
                        HeroIconView(
                            style.icon,
                            tint = style.iconTint,
                            vectorSize = CmpSize.iconM,
                            drawableSize = CmpSize.iconL,
                        )
                    }
                    if (vehicle != null && state.staleSeconds == null && !state.programExit) {
                        OnlineDot(tick = state.tick, ring = style.background)
                    }
                }
                HeroLines(state, title, subtitle, Modifier.weight(1f))
                // Место под значок держим всегда: появление значка не должно переносить строки.
                if (tappable) {
                    CmpIcon(
                        icon = CmpIcons.Info,
                        contentDescription = null,
                        tint = CmpTheme.colors.foregroundOnDarkPrimaryDefault,
                        modifier = Modifier.size(CmpSize.iconM),
                    )
                } else {
                    CmpBox(modifier = Modifier.size(CmpSize.iconM))
                }
            }
        }
    }
    if (tappable) {
        CmpClickableCard(
            onClick = onClick,
            modifier = cardModifier,
            containerColor = style.background,
            border = border,
            content = content,
        )
    } else {
        CmpCard(modifier = cardModifier, containerColor = style.background, border = border, content = content)
    }
}

/** Две строки по одной всегда, даже пока ждём снимок: высота карточки не меняется ни от состояния, ни от текста. */
@Composable
private fun HeroLines(state: CheckStateState, title: String?, subtitle: String?, modifier: Modifier) {
    val colors = CmpTheme.colors
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
        CmpBox(modifier = if (title == null) Modifier.fillMaxWidth(TITLE_SKELETON_FRACTION) else Modifier) {
            CmpText(
                text = title.orEmpty(),
                style = CmpTextStyle.Headline1,
                color = colors.foregroundOnDarkPrimaryDefault,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (title == null) CmpSkeleton(modifier = Modifier.matchParentSize())
        }
        CmpText(
            text = if (state.vehicle == null) {
                stringResource(Strings.string.devicestate_hero_loading_first)
            } else {
                subtitle.orEmpty()
            },
            style = CmpTextStyle.Paragraph2,
            color = colors.foregroundOnDarkSecondaryDefault,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HeroIconView(icon: HeroIcon, tint: Color, vectorSize: Dp, drawableSize: Dp) {
    when (icon) {
        is HeroIcon.Vector -> CmpIcon(
            icon = icon.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(vectorSize),
        )

        is HeroIcon.Drawable -> CmpIcon(
            painter = painterResource(icon.drawable),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(drawableSize),
        )
    }
}

/** Статус в шапке низкого окна (телефон-ландшафт): карточки статуса там нет. */
@Composable
internal fun StatusPill(state: CheckStateState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val style = heroStyle(state, mode = false)
    val shape = RoundedCornerShape(CmpRadius.round)
    val tappable = state.heroSheet != null
    val title = heroTitle(state) ?: stringResource(Strings.string.devicestate_hero_loading_first)
    val note = pillNote(state)
    val a11y = if (tappable) heroA11y(state, title, heroSubtitle(state)) else null
    CmpRow(
        modifier = modifier
            .heightIn(min = CmpSize.touchMin)
            .then(if (tappable) Modifier.cmpPressable(onClick = onClick, shape = shape) else Modifier)
            .background(style.background, shape)
            .border(CmpBorderWidth.listItem, style.border, shape)
            .padding(start = CmpSpacing.space12, end = CmpSpacing.space16)
            .testTag(CHECK_STATE_HERO_TAG)
            .then(if (a11y != null) Modifier.clearAndSetSemantics { contentDescription = a11y } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        if (state.programExit) {
            CmpCircularProgressIndicator(
                modifier = Modifier.size(CmpSize.iconS),
                strokeWidth = SpinnerStroke,
                color = style.accent,
                trackColor = Color.Transparent,
            )
        } else {
            HeroIconView(style.icon, tint = style.accent, vectorSize = CmpSize.iconM, drawableSize = CmpSize.iconM)
        }
        CmpText(
            text = title,
            style = CmpTextStyle.Headline3,
            color = CmpTheme.colors.foregroundOnDarkPrimaryDefault,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        note?.let { text ->
            CmpText(
                text = text,
                style = CmpTextStyle.Paragraph3,
                color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun pillNote(state: CheckStateState): String? {
    val vehicle = state.vehicle ?: return null
    val stale = state.staleSeconds
    return when {
        stale != null -> stringResource(Strings.string.devicestate_hero_format_stale, stale)
        state.programExit -> stringResource(Strings.string.devicestate_pill_msg_program_exit)
        state.programLocked -> stringResource(Strings.string.devicestate_pill_msg_program)
        vehicle.serviceMode -> stringResource(Strings.string.devicestate_pill_msg_service)
        else -> null
    }
}

/** Быстрый монтаж: приложение само выводит блок из режима — вместо значка охраны спиннер. */
private val CheckStateState.programExit: Boolean
    get() = fastMount && vehicle?.programMode == true

/** Значок режима программирования вместо охраны — когда тревоги и «нет данных» нет. */
private val CheckStateState.programMark: Boolean
    get() = programLocked && !alarm && staleSeconds == null

@Composable
private fun heroTitle(state: CheckStateState): String? {
    val vehicle = state.vehicle ?: return null
    return stringResource(if (state.alarm) Strings.string.devicestate_hero_status_alarm else vehicle.security.title)
}

@Composable
private fun heroA11y(state: CheckStateState, title: String?, subtitle: String?): String = stringResource(
    Strings.string.devicestate_hero_format_a11y_more,
    title.orEmpty(),
    if (state.programMark) stringResource(Strings.string.devicestate_hero_a11y_program) else subtitle.orEmpty(),
)

private sealed interface HeroIcon {
    data class Vector(val icon: CmpIcons) : HeroIcon

    data class Drawable(val drawable: DrawableResource) : HeroIcon
}

private data class HeroStyle(
    val background: Color,
    val border: Color,
    val accent: Color,
    val icon: HeroIcon,
    val iconBackground: Color,
    val iconTint: Color,
)

/** Тон по охране: снято — обычная карточка, охрана — `brandPrimaryHighlight`, тревога — `errorHighlight`. */
@Composable
private fun heroStyle(state: CheckStateState, mode: Boolean): HeroStyle {
    val colors = CmpTheme.colors
    val vehicle = state.vehicle
    val calm = vehicle == null || (vehicle.security == SecurityState.DISARMED && !state.alarm)
    val icon = when {
        state.staleSeconds != null -> HeroIcon.Vector(CmpIcons.SyncProblem)
        vehicle == null -> HeroIcon.Vector(CmpIcons.Bluetooth)
        state.alarm -> HeroIcon.Drawable(Res.drawable.devicestate_status_sensors)
        mode -> HeroIcon.Drawable(Res.drawable.devicestate_cmd_program_mode_enable)
        else -> HeroIcon.Drawable(vehicle.security.icon)
    }
    val style = when {
        calm -> HeroStyle(
            background = colors.backgroundSurfaceCard,
            border = colors.borderHighlight,
            accent = colors.brandPrimaryDefault,
            icon = icon,
            iconBackground = colors.backgroundSurfaceHighlight,
            iconTint = colors.foregroundOnDarkPrimaryDefault,
        )

        state.alarm -> HeroStyle(
            background = colors.errorHighlight,
            border = colors.errorDefault.copy(alpha = TONE_BORDER_ALPHA),
            accent = colors.errorDefault,
            icon = icon,
            iconBackground = colors.errorDefault,
            iconTint = colors.staticWhite,
        )

        else -> HeroStyle(
            background = colors.brandPrimaryHighlight,
            border = colors.brandPrimaryDefault.copy(alpha = TONE_BORDER_ALPHA),
            accent = colors.brandPrimaryDefault,
            icon = icon,
            iconBackground = colors.brandPrimaryDefault,
            iconTint = colors.onBrand,
        )
    }
    return if (mode) style.copy(iconBackground = colors.warningHighlight, iconTint = colors.warningDefault) else style
}

private val SecurityState.icon: DrawableResource
    get() = when (this) {
        SecurityState.DISARMED -> Res.drawable.devicestate_status_disarm
        SecurityState.ARMED -> Res.drawable.devicestate_status_arm
        SecurityState.ACTIVE_ARMED -> Res.drawable.devicestate_status_active_arm
    }

@Composable
private fun heroSubtitle(state: CheckStateState): String? {
    val vehicle = state.vehicle ?: return null
    val stale = state.staleSeconds
    return when {
        stale != null -> stringResource(Strings.string.devicestate_hero_format_stale, stale)

        state.alarm -> {
            val zones = vehicle.alarmZones().map { stringResource(it.label) }
            if (zones.isEmpty()) {
                null
            } else {
                stringResource(
                    Strings.string.devicestate_hero_format_alarm,
                    zones.joinToString(),
                )
            }
        }

        state.programExit -> stringResource(Strings.string.devicestate_hero_msg_program_exit)

        state.programLocked -> stringResource(Strings.string.devicestate_hero_msg_program)

        vehicle.serviceMode -> stringResource(Strings.string.devicestate_hero_msg_service)

        else -> vehicle.event?.takeIf { it != DeviceEventKind.CAR_STATE }?.let { stringResource(it.text) }
    }
}

@Composable
private fun OnlineDot(tick: Int, ring: Color) {
    val scale = remember(tick) { Animatable(DOT_MIN_SCALE) }
    LaunchedEffect(scale) { scale.animateTo(1f, tween(DOT_PULSE_MILLIS)) }
    val a11y = stringResource(Strings.string.devicestate_hero_msg_online)
    CmpBox(
        modifier = Modifier
            .size(CmpSize.iconXl)
            .padding(DotInset),
        contentAlignment = Alignment.TopEnd,
    ) {
        CmpBox(
            modifier = Modifier
                .size(DotSize)
                .scale(scale.value)
                .background(CmpTheme.colors.successDefault, CircleShape)
                .border(DotRing, ring, CircleShape)
                .semantics { contentDescription = a11y },
        )
    }
}

@Composable
private fun GuardFlash(on: Boolean, key: Int, color: Color, modifier: Modifier) {
    if (!on) return
    val alpha = remember(key) { Animatable(FLASH_ALPHA) }
    LaunchedEffect(alpha) { alpha.animateTo(0f, tween(FLASH_MILLIS)) }
    val corner = CmpRadius.cardMedium
    CmpBox(
        modifier = modifier
            .drawBehind {
                drawRoundRect(
                    color = color.copy(alpha = alpha.value),
                    cornerRadius = CornerRadius(corner.toPx()),
                )
            },
    )
}
