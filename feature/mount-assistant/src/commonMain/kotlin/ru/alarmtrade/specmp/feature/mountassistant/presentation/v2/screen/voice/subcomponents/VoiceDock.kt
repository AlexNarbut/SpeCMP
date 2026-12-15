package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_btn_text
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_hint_hotkey
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_label_hotkey_space
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.effect.cmpBorder
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceAssistantActions
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceDockSide
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceMicKind
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceScene

internal const val VOICE_MIC_TAG = "mountassistant_voice_mic"
internal const val VOICE_DOCK_TAG = "mountassistant_voice_dock"
internal const val VOICE_TEXT_TAG = "mountassistant_voice_text"
internal const val VOICE_CANCEL_TAG = "mountassistant_voice_cancel"

private const val MIC_TINT = 0.14f
private const val MIC_GLOW = 1.45f
private const val MIC_GLOW_ALPHA = 0.2f
private const val MIC_GLOW_FILLED_ALPHA = 0.35f
private const val MIC_RING_ALPHA = 0.5f
private const val MIC_RING_SCALE = 0.06f
private const val MIC_ICON = 0.42f
private const val MIC_SPINNER = 0.36f
private val MicSize = 96.dp
private val MicStroke = 2.dp
private val MicRingGap = 10.dp
private val MicDash = 7.dp
private val SpinnerStroke = 3.dp
private val CaptionGap = 6.dp
private val SideSize = 64.dp
private val SideWidth = 72.dp
private val SideIcon = 28.dp
private val SideStroke = 1.5.dp
private val DockGap = 24.dp
private val HintGap = 10.dp
private val KeyRadius = 6.dp

/** Микрофон 96 dp с подписью: заливка — идёт запись (второе нажатие — «Готово»), пунктир — подключение. */
@Composable
internal fun VoiceMicButton(
    kind: VoiceMicKind,
    color: Color,
    time: FloatState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    val filled = kind == VoiceMicKind.LISTEN
    val muted = kind == VoiceMicKind.OFF || kind == VoiceMicKind.BUSY
    val border = if (muted) colors.borderLight else color
    val background = when {
        filled -> color
        muted -> Color.Transparent
        else -> color.copy(alpha = MIC_TINT).compositeOver(colors.backgroundPagePrimary)
    }
    val content = when {
        filled -> colors.onBrand
        muted -> colors.foregroundOnDarkSecondaryDefault
        else -> color
    }
    CmpColumn(
        // Рисуем до cmpPressable: его обрезка по форме срезала бы кольцо и свечение, выходящие за кнопку.
        modifier = modifier
            .drawBehind { drawMic(kind, color, background, border, time.floatValue) }
            .cmpPressable(
                onClick = onClick,
                enabled = kind != VoiceMicKind.BUSY && kind != VoiceMicKind.CONNECT,
                shape = RoundedCornerShape(CmpRadius.cardMedium),
            )
            .testTag(VOICE_MIC_TAG),
        verticalArrangement = Arrangement.spacedBy(CaptionGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CmpBox(
            modifier = Modifier.padding(MicRingGap).size(MicSize),
            contentAlignment = Alignment.Center,
        ) {
            if (kind == VoiceMicKind.BUSY) {
                CmpCircularProgressIndicator(
                    modifier = Modifier.size(MicSize * MIC_SPINNER),
                    strokeWidth = SpinnerStroke,
                )
            } else {
                CmpIcon(
                    icon = kind.icon(),
                    contentDescription = null,
                    modifier = Modifier.size(MicSize * MIC_ICON),
                    tint = content,
                )
            }
        }
        CmpText(
            text = stringResource(kind.caption()),
            style = CmpTextStyle.Headline3,
            color = if (kind == VoiceMicKind.OFF) colors.foregroundOnDarkSecondaryDefault else color,
        )
    }
}

private fun DrawScope.drawMic(kind: VoiceMicKind, color: Color, background: Color, border: Color, time: Float) {
    val radius = MicSize.toPx() / 2
    val center = Offset(size.width / 2, MicRingGap.toPx() + radius)
    val filled = kind == VoiceMicKind.LISTEN
    if (kind != VoiceMicKind.OFF && kind != VoiceMicKind.BUSY) {
        val glow = radius * MIC_GLOW
        val alpha = if (filled) MIC_GLOW_FILLED_ALPHA else MIC_GLOW_ALPHA
        drawCircle(
            brush = Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center, glow),
            radius = glow,
            center = center,
        )
    }
    if (filled) {
        drawCircle(
            color = color.copy(alpha = MIC_RING_ALPHA),
            radius = (radius + MicRingGap.toPx()) * (1f + MIC_RING_SCALE * wave(time, period = 1f)),
            center = center,
            style = Stroke(width = MicStroke.toPx()),
        )
    }
    drawCircle(background, radius, center)
    val dash = MicDash.toPx().takeIf { kind == VoiceMicKind.CONNECT }
    drawCircle(
        color = border,
        radius = radius - MicStroke.toPx() / 2,
        center = center,
        style = Stroke(
            width = MicStroke.toPx(),
            pathEffect = dash?.let { PathEffect.dashPathEffect(floatArrayOf(it, it)) },
        ),
    )
}

private fun VoiceMicKind.icon(): CmpIcons = when (this) {
    VoiceMicKind.LISTEN -> CmpIcons.Check
    VoiceMicKind.OFF -> CmpIcons.MicOff
    VoiceMicKind.IDLE, VoiceMicKind.BUSY, VoiceMicKind.CONNECT -> CmpIcons.Mic
}

/** Круглая кнопка дока 64 dp с подписью. */
@Composable
private fun DockRoundButton(icon: CmpIcons, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    CmpColumn(
        modifier = modifier
            .widthIn(min = SideWidth)
            .padding(top = MicRingGap)
            .cmpPressable(onClick = onClick, shape = RoundedCornerShape(CmpRadius.cardMedium)),
        verticalArrangement = Arrangement.spacedBy(CaptionGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CmpBox(
            modifier = Modifier.size(SideSize)
                .background(colors.backgroundSurfaceCard, CircleShape)
                .cmpBorder(SideStroke, colors.borderLight, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            CmpIcon(icon = icon, contentDescription = null, modifier = Modifier.size(SideIcon))
        }
        CmpText(text = label, style = CmpTextStyle.Paragraph3, color = colors.foregroundOnDarkSecondaryDefault)
    }
}

@Composable
private fun DockSideButton(side: VoiceDockSide?, actions: VoiceAssistantActions) {
    when (side) {
        VoiceDockSide.TEXT -> DockRoundButton(
            icon = CmpIcons.Keyboard,
            label = stringResource(Strings.string.mountassistant_voice_btn_text),
            onClick = actions.onText,
            modifier = Modifier.testTag(VOICE_TEXT_TAG),
        )

        VoiceDockSide.CANCEL -> DockRoundButton(
            icon = CmpIcons.Close,
            label = stringResource(Strings.string.mountassistant_voice_btn_cancel),
            onClick = actions.onCancel,
            modifier = Modifier.testTag(VOICE_CANCEL_TAG),
        )

        null -> CmpBox(modifier = Modifier.width(SideWidth))
    }
}

/** Нижняя панель голосового режима: микрофон в центре, «Текст» / «Отмена» по бокам, подсказка. */
@Composable
internal fun VoiceDock(
    scene: VoiceScene,
    color: Color,
    time: FloatState,
    wide: Boolean,
    showHint: Boolean,
    still: Boolean,
    actions: VoiceAssistantActions,
    modifier: Modifier = Modifier,
) {
    val mic = scene.mic ?: return
    CmpColumn(
        modifier = modifier.fillMaxWidth()
            .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space8)
            .testTag(VOICE_DOCK_TAG),
        verticalArrangement = Arrangement.spacedBy(HintGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CmpRow(
            horizontalArrangement = Arrangement.spacedBy(DockGap, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Top,
        ) {
            DockSideButton(scene.left, actions)
            VoiceMicButton(kind = mic, color = color, time = time, onClick = actions.onMic)
            DockSideButton(scene.right, actions)
        }
        val hint = scene.hint
        if (hint != null && showHint) VoiceHintText(hint, still, textAlign = TextAlign.Center)
        if (wide) HotkeyHint()
    }
}

@Composable
private fun HotkeyHint() {
    val colors = CmpTheme.colors
    CmpRow(
        horizontalArrangement = Arrangement.spacedBy(CaptionGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpText(
            text = stringResource(Strings.string.mountassistant_voice_hint_hotkey),
            style = CmpTextStyle.Paragraph3,
            color = colors.foregroundOnDarkSecondaryDefault,
        )
        CmpText(
            text = stringResource(Strings.string.mountassistant_voice_label_hotkey_space),
            style = CmpTextStyle.Mono2,
            modifier = Modifier
                .cmpBorder(CmpBorderWidth.inputs, colors.borderLight, RoundedCornerShape(KeyRadius))
                .padding(horizontal = CmpSpacing.space8, vertical = CmpSpacing.space4),
        )
    }
}
