package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlin.time.Duration
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_a11y_edit
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_item_example_autostart
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_item_example_firmware
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_item_example_sensor
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_item_example_turbo
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_label_cleaned
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_label_examples
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_label_recording
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_label_request
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_label_verbatim
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_voice_msg_silence
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.progress.CmpLinearProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListItem
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.core.ui.view.text.cmpTextLinesHeight
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceTranscript
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.voiceCleanupOf

internal const val VOICE_VERBATIM_TAG = "mountassistant_voice_verbatim"

private const val CARET = "▍"
private const val LIVE_LINES = 6
private const val TAIL_ALPHA = 0.6f
private const val BLINK_PERIOD = 1f
private const val BLINK_ON = 0.5f
private const val EXAMPLES_COMPACT = 3
private val NoticeIcon = 28.dp
private val NoticeGap = 14.dp
private val NoticeActionsGap = 10.dp
private val RecDot = 10.dp
private val LiveFade = 48.dp
private val HeardIcon = 18.dp
private val StepIcon = 28.dp
private val StepSpinner = 20.dp
private val StepSpinnerStroke = 2.5.dp
private val SilenceBar = 200.dp
private val PillIcon = 20.dp

/** Сообщение HUD: иконка и заголовок в цвет состояния, пояснение и действия. */
@Composable
internal fun VoiceNotice(
    color: Color,
    icon: CmpIcons,
    title: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    actions: (@Composable ColumnScope.() -> Unit)? = null,
) {
    VoicePanel(color = color, modifier = modifier) {
        CmpRow(horizontalArrangement = Arrangement.spacedBy(NoticeGap)) {
            CmpIcon(icon = icon, contentDescription = null, modifier = Modifier.size(NoticeIcon), tint = color)
            CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
                CmpText(text = title, style = CmpTextStyle.Headline1)
                if (text != null) {
                    CmpText(
                        text = text,
                        style = CmpTextStyle.Paragraph2,
                        color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                    )
                }
            }
        }
        if (actions != null) {
            CmpColumn(
                modifier = Modifier.padding(top = NoticeGap),
                verticalArrangement = Arrangement.spacedBy(NoticeActionsGap),
                content = actions,
            )
        }
    }
}

/** Примеры фраз: нажатие отправляет фразу как запрос. */
@Composable
internal fun VoiceExamples(deviceTitle: String, compact: Boolean, onExample: (String) -> Unit) {
    val colors = CmpTheme.colors
    val examples = listOf(
        CmpIcons.SystemUpdate to stringResource(Strings.string.mountassistant_voice_item_example_firmware),
        CmpIcons.Schedule to stringResource(Strings.string.mountassistant_voice_item_example_autostart),
        CmpIcons.Sensors to stringResource(Strings.string.mountassistant_voice_item_example_sensor),
        CmpIcons.Search to stringResource(Strings.string.mountassistant_voice_item_example_turbo),
    )
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        CmpText(
            text = stringResource(Strings.string.mountassistant_voice_label_examples, deviceTitle),
            style = CmpTextStyle.Mono2,
            color = colors.foregroundOnDarkSecondaryDefault,
            uppercase = true,
        )
        CmpCard(border = BorderStroke(CmpBorderWidth.listItem, colors.borderLight)) {
            CmpColumn(modifier = Modifier.padding(CmpSpacing.space4)) {
                examples.take(if (compact) EXAMPLES_COMPACT else examples.size).forEach { (icon, phrase) ->
                    CmpListItem(title = quoted(phrase), icon = icon, onClick = { onExample(phrase) }, flat = true)
                }
            }
        }
    }
}

/** Текст по мере речи: закреплённое начало и бледный «хвост»; виден не больше 6 последних строк. */
@Composable
internal fun VoiceLiveText(
    transcript: VoiceTranscript,
    elapsedSeconds: Int,
    color: Color,
    time: FloatState,
    centered: Boolean,
    onLongChange: (Boolean) -> Unit,
) {
    val colors = CmpTheme.colors
    val caretOn by remember(time) { derivedStateOf { time.floatValue % BLINK_PERIOD < BLINK_ON } }
    val maxHeight = cmpTextLinesHeight(CmpTextStyle.Headline1, LIVE_LINES)
    val maxHeightPx = with(LocalDensity.current) { maxHeight.roundToPx() }
    val fadePx = with(LocalDensity.current) { LiveFade.toPx() }
    val mask = colors.staticBlack
    CmpColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(NoticeActionsGap),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        CmpRow(
            horizontalArrangement = Arrangement.spacedBy(NoticeActionsGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CmpBox(
                modifier = Modifier.size(RecDot)
                    .background(if (caretOn) color else Color.Transparent, CircleShape),
            )
            CmpText(
                text = stringResource(Strings.string.mountassistant_voice_label_recording, recordTime(elapsedSeconds)),
                style = CmpTextStyle.Mono2,
                color = colors.foregroundOnDarkSecondaryDefault,
                uppercase = true,
            )
        }
        val tailColor = colors.foregroundOnDarkSecondaryDefault.copy(alpha = TAIL_ALPHA)
        val text = remember(transcript, caretOn, tailColor, color) {
            buildAnnotatedString {
                append(transcript.stableText)
                if (transcript.tail.isNotBlank()) {
                    if (transcript.stableText.isNotEmpty()) append(' ')
                    withStyle(SpanStyle(color = tailColor)) { append(transcript.tail.trim()) }
                }
                withStyle(SpanStyle(color = if (caretOn) color else Color.Transparent)) { append(CARET) }
            }
        }
        CmpBox(
            modifier = Modifier.fillMaxWidth()
                .heightIn(max = maxHeight)
                .clipToBounds()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    if (size.height >= maxHeightPx) {
                        drawRect(
                            brush = Brush.verticalGradient(listOf(Color.Transparent, mask), endY = fadePx),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            CmpText(
                text = text,
                style = CmpTextStyle.Headline1,
                modifier = Modifier.fillMaxWidth()
                    .wrapContentHeight(align = Alignment.Bottom, unbounded = true)
                    .onSizeChanged { onLongChange(it.height >= maxHeightPx) },
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            )
        }
    }
}

/**
 * Запрос, который ушёл в поиск: сказанный — с меткой микрофона; [verbatim] — дословно сказанное, если очистка изменила
 * текст: выброшенное зачёркивается и уступает место очищенному (`VoiceCleanupText`); [onEdit] — исправить текст.
 */
@Composable
internal fun VoiceHeard(
    text: String,
    spoken: Boolean,
    centered: Boolean = false,
    verbatim: String? = null,
    still: Boolean = false,
    onEdit: (() -> Unit)? = null,
) {
    val colors = CmpTheme.colors
    val cleanup = remember(verbatim, text) { verbatim?.let { voiceCleanupOf(it, text) } }
    val removed = cleanup?.removedCount ?: 0
    CmpColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        if (spoken) {
            CmpRow(
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CmpIcon(
                    icon = CmpIcons.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(HeardIcon),
                    tint = colors.foregroundOnDarkSecondaryDefault,
                )
                CmpText(
                    text = if (removed > 0) {
                        pluralStringResource(Strings.plurals.mountassistant_voice_label_cleaned, removed, removed)
                    } else {
                        stringResource(Strings.string.mountassistant_voice_label_request)
                    },
                    style = CmpTextStyle.Mono2,
                    color = colors.foregroundOnDarkSecondaryDefault,
                    uppercase = true,
                )
            }
        }
        CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
            if (verbatim != null && cleanup != null) {
                CmpBox(modifier = Modifier.weight(1f)) { VoiceCleanupText(text, verbatim, cleanup, still) }
            } else {
                CmpText(
                    text = quoted(text),
                    style = CmpTextStyle.Headline1,
                    modifier = Modifier.weight(1f),
                    textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                )
            }
            if (onEdit != null) {
                CmpIconButton(
                    onClick = onEdit,
                    icon = CmpIcons.Edit,
                    contentDescription = stringResource(Strings.string.mountassistant_voice_a11y_edit),
                )
            }
        }
    }
}

/** «Дословно: …» — сказанное до очистки. */
@Composable
internal fun VoiceVerbatim(text: String) {
    CmpText(
        text = stringResource(Strings.string.mountassistant_voice_label_verbatim, text),
        style = CmpTextStyle.Paragraph3,
        color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
        modifier = Modifier.testTag(VOICE_VERBATIM_TAG),
    )
}

/** Шаг обработки: выполненный — галочкой, идущий — индикатором. */
@Composable
internal fun VoiceStep(text: String, done: Boolean) {
    CmpRow(
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpBox(modifier = Modifier.size(StepIcon), contentAlignment = Alignment.Center) {
            if (done) {
                CmpIcon(
                    icon = CmpIcons.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(CmpSize.iconM),
                    tint = CmpTheme.colors.successDefault,
                )
            } else {
                CmpCircularProgressIndicator(modifier = Modifier.size(StepSpinner), strokeWidth = StepSpinnerStroke)
            }
        }
        CmpText(text = text, style = CmpTextStyle.Paragraph2)
    }
}

/** «Слушаю, тишина»: полосы без движения, срок до автоостановки и его отсчёт. */
@Composable
internal fun VoiceSilence(color: Color, time: FloatState, noSpeech: Duration, still: Boolean) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(noSpeech, still) {
        if (!still) progress.animateTo(1f, tween(noSpeech.inWholeMilliseconds.toInt(), easing = LinearEasing))
    }
    CmpColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(NoticeActionsGap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VoiceWave(color = color, active = false, time = time, level = { 0f })
        CmpText(
            text = stringResource(Strings.string.mountassistant_voice_msg_silence, noSpeech.inWholeSeconds.toInt()),
            style = CmpTextStyle.Paragraph2,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            textAlign = TextAlign.Center,
        )
        if (!still) {
            CmpLinearProgressIndicator(
                modifier = Modifier.width(SilenceBar),
                progress = progress.value,
                color = color,
            )
        }
    }
}

/** «Запись отменена» — строка-таблетка над примерами. */
@Composable
internal fun VoiceIdlePill(icon: CmpIcons, text: String, modifier: Modifier = Modifier) {
    CmpRow(
        modifier = modifier
            .background(CmpTheme.colors.backgroundSurfaceHighlight, CircleShape)
            .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space12),
        horizontalArrangement = Arrangement.spacedBy(NoticeActionsGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(icon = icon, contentDescription = null, modifier = Modifier.size(PillIcon))
        CmpText(text = text, style = CmpTextStyle.Headline3)
    }
}
