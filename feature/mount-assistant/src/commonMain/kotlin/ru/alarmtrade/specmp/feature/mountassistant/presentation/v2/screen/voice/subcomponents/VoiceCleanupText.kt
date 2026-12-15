package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.subcomponents

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpMotion
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VOICE_MORPH_MS
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceCleanup
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceCleanupStage
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.firstStage

internal const val VOICE_STRIKE_MS = 350
internal const val VOICE_STRUCK_HOLD_MS = 700
private const val STRUCK_TOTAL_MS = VOICE_STRIKE_MS + VOICE_STRUCK_HOLD_MS

private const val REMOVED_ALPHA = 0.55f
private const val RAW_ALPHA = 0.7f
private const val STRIKE_HEIGHT = 0.35f
private const val QUOTE_MARK = "\u0001"
private val StrikeWidth = 2.dp

/**
 * Очистка дословного текста (макет v1 `Transcript`/`Cleaned`): выброшенные сервером слова зачёркиваются и бледнеют,
 * затем на их месте — очищенный запрос, под ним мелко зачёркнутый дословный. [still] — сразу итог.
 */
@Composable
internal fun VoiceCleanupText(text: String, verbatim: String, cleanup: VoiceCleanup, still: Boolean) {
    var stage by remember(cleanup) { mutableStateOf(cleanup.firstStage(still)) }
    val clock = remember(cleanup) { Animatable(0f) }
    LaunchedEffect(cleanup, still) {
        if (still) {
            stage = VoiceCleanupStage.CLEANED
            return@LaunchedEffect
        }
        if (stage != VoiceCleanupStage.STRUCK) return@LaunchedEffect
        // Пауза — тоже анимацией: её ведут часы кадров, а не таймер.
        clock.animateTo(STRUCK_TOTAL_MS.toFloat(), tween(STRUCK_TOTAL_MS, easing = LinearEasing))
        stage = VoiceCleanupStage.CLEANED
    }
    val strike = CmpMotion.standardEasing.transform((clock.value / VOICE_STRIKE_MS).coerceAtMost(1f))
    val size = if (still) {
        Modifier
    } else {
        Modifier.animateContentSize(
            tween(VOICE_MORPH_MS, easing = CmpMotion.standardEasing),
        )
    }
    Crossfade(
        targetState = stage,
        modifier = Modifier.fillMaxWidth().then(size),
        animationSpec = if (still) snap() else tween(VOICE_MORPH_MS, easing = CmpMotion.standardEasing),
    ) { shown ->
        when (shown) {
            VoiceCleanupStage.STRUCK -> StruckText(cleanup, strike)
            VoiceCleanupStage.CLEANED -> CleanedText(text, verbatim)
        }
    }
}

@Composable
private fun StruckText(cleanup: VoiceCleanup, progress: Float) {
    val colors = CmpTheme.colors
    val base = colors.foregroundOnDarkPrimaryDefault
    val faded = colors.foregroundOnDarkSecondaryDefault.copy(alpha = REMOVED_ALPHA)
    val strikeColor = colors.errorDefault
    val (open, close) = quoteMarks()
    val ranges = remember(cleanup, open) { removedRanges(cleanup, open.length) }
    val text = remember(cleanup, open, close, progress, base, faded) {
        buildAnnotatedString {
            append(open)
            cleanup.words.forEachIndexed { index, word ->
                if (index > 0) append(' ')
                if (word.removed) {
                    withStyle(SpanStyle(color = lerp(base, faded, progress), fontWeight = FontWeight.Medium)) {
                        append(word.text)
                    }
                } else {
                    append(word.text)
                }
            }
            append(close)
        }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    CmpText(
        text = text,
        style = CmpTextStyle.Headline1,
        modifier = Modifier.fillMaxWidth().drawWithContent {
            drawContent()
            val result = layout ?: return@drawWithContent
            val width = StrikeWidth.toPx()
            ranges.forEach { range ->
                result.strikeSegments(range).forEach { (start, end, y) ->
                    val right = start + (end - start) * progress
                    drawLine(strikeColor, Offset(start, y), Offset(right, y), strokeWidth = width)
                }
            }
        },
        color = base,
        onTextLayout = { layout = it },
    )
}

@Composable
private fun CleanedText(text: String, verbatim: String) {
    val colors = CmpTheme.colors
    CmpColumn(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        CmpText(text = quoted(text), style = CmpTextStyle.Headline1)
        CmpText(
            text = AnnotatedString(verbatim, SpanStyle(textDecoration = TextDecoration.LineThrough)),
            style = CmpTextStyle.Paragraph3,
            color = colors.foregroundOnDarkSecondaryDefault.copy(alpha = RAW_ALPHA),
            modifier = Modifier.testTag(VOICE_VERBATIM_TAG),
        )
    }
}

@Composable
private fun quoteMarks(): Pair<String, String> {
    val sample = quoted(QUOTE_MARK)
    val at = sample.indexOf(QUOTE_MARK)
    return sample.take(at) to sample.drop(at + QUOTE_MARK.length)
}

private fun removedRanges(cleanup: VoiceCleanup, offset: Int): List<IntRange> {
    var at = offset
    return buildList {
        cleanup.words.forEach { word ->
            if (word.removed) add(at until at + word.text.length)
            at += word.text.length + 1
        }
    }
}

/** Отрезки зачёркивания слова по строкам: слово могло разорваться переносом. */
private fun TextLayoutResult.strikeSegments(range: IntRange): List<Triple<Float, Float, Float>> {
    val first = getLineForOffset(range.first)
    val last = getLineForOffset(range.last)
    return (first..last).map { line ->
        val from = maxOf(range.first, getLineStart(line))
        val to = minOf(range.last + 1, getLineEnd(line, visibleEnd = true))
        val baseline = getLineBaseline(line)
        val y = baseline - (baseline - getLineTop(line)) * STRIKE_HEIGHT
        Triple(getHorizontalPosition(from, usePrimaryDirection = true), getHorizontalPosition(to, true), y)
    }
}
