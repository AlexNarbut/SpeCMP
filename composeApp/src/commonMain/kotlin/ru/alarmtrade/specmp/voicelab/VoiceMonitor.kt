package ru.alarmtrade.specmp.voicelab

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_error_metrics
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_format_memory
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_hint_monitor
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_label_cpu
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_label_memory
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_label_now
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_label_past
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_label_peak
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_label_unavailable
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_title_app
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_title_asr
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_title_monitor
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_title_tts
import ru.alarmtrade.specmp.core.localization.resources.appsettings_voicelab_value_percent
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

private const val GRID_ROWS = 4
private const val CPU_MIN = 100
private const val MEMORY_MIN = 256
private const val SCALE_MARGIN = 1.12f

private enum class Metric {
    MEMORY,
    CPU,
    ;

    fun value(load: Load) = if (this == MEMORY) load.memory else load.cpu
}

@Composable
internal fun VoiceMonitor(lab: VoiceLabSession, wide: Boolean) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        val title = if (lab.trace.samples.lastOrNull()?.app == null) {
            Strings.string.appsettings_voicelab_title_monitor
        } else {
            Strings.string.appsettings_voicelab_title_app
        }
        CmpText(stringResource(title), style = CmpTextStyle.Headline2)
        if (lab.metricsFailed) {
            LabCaption(stringResource(Strings.string.appsettings_voicelab_error_metrics))
        } else {
            LabPair(
                wide = wide || lab.trace.samples.lastOrNull()?.app != null,
                left = { MetricCard(lab.trace, Metric.MEMORY, it) },
                right = { MetricCard(lab.trace, Metric.CPU, it) },
            )
            LabCaption(stringResource(Strings.string.appsettings_voicelab_hint_monitor))
        }
    }
}

@Composable
private fun MetricCard(trace: Trace, metric: Metric, modifier: Modifier = Modifier) {
    val latest = trace.samples.lastOrNull()
    val memory = metric == Metric.MEMORY
    val current = metric.format(latest?.total ?: Load())
    val peak = metric.format(trace.peak)
    CmpCard(modifier = modifier.testTag("voicelab_${metric.name.lowercase()}")) {
        CmpColumn(
            modifier = Modifier.padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        ) {
            val title = if (memory) {
                Strings.string.appsettings_voicelab_label_memory
            } else {
                Strings.string.appsettings_voicelab_label_cpu
            }
            if (latest?.app != null) {
                LabCaption(stringResource(title))
                CmpText(current, style = CmpTextStyle.Headline2)
            } else {
                CmpRow(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CmpText(stringResource(title), style = CmpTextStyle.Headline3, modifier = Modifier.weight(1f))
                    CmpText(current, style = CmpTextStyle.Headline1)
                }
                CmpRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    SeriesLabel(
                        stringResource(Strings.string.appsettings_voicelab_title_tts),
                        metric.format(latest?.tts),
                        CmpTheme.colors.brandPrimaryDefault,
                    )
                    SeriesLabel(
                        stringResource(Strings.string.appsettings_voicelab_title_asr),
                        metric.format(latest?.asr),
                        CmpTheme.colors.successDefault,
                    )
                }
            }
            LoadChart(trace, metric)
            CmpRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (latest?.app == null) LabCaption(stringResource(Strings.string.appsettings_voicelab_label_past))
                LabCaption(stringResource(Strings.string.appsettings_voicelab_label_peak, peak))
                if (latest?.app == null) LabCaption(stringResource(Strings.string.appsettings_voicelab_label_now))
            }
        }
    }
}

@Composable
private fun Metric.format(load: Load?): String = when {
    load == null -> stringResource(Strings.string.appsettings_voicelab_label_unavailable)
    this == Metric.MEMORY -> stringResource(Strings.string.appsettings_voicelab_format_memory, load.memory)
    else -> load.cpu.toString() + stringResource(Strings.string.appsettings_voicelab_value_percent)
}

@Composable
private fun SeriesLabel(title: String, value: String, color: Color) {
    CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
        CmpText(title, style = CmpTextStyle.Paragraph3, color = color)
        CmpText(value, style = CmpTextStyle.Mono2)
    }
}

@Composable
private fun LoadChart(trace: Trace, metric: Metric) {
    val tts = CmpTheme.colors.brandPrimaryDefault
    val asr = CmpTheme.colors.successDefault
    val grid = CmpTheme.colors.borderHighlight
    val height = if (trace.samples.lastOrNull()?.app == null) 116.dp else 72.dp
    Canvas(modifier = Modifier.fillMaxWidth().height(height)) {
        for (row in 0..GRID_ROWS) {
            val y = size.height * row / GRID_ROWS
            drawLine(grid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
        }
        val samples = trace.samples
        val now = samples.lastOrNull()?.time ?: return@Canvas
        val minimum = if (metric == Metric.MEMORY) MEMORY_MIN else CPU_MIN
        val scale = maxOf(minimum.toFloat(), samples.maxOf { metric.value(it.total) } * SCALE_MARGIN)
        fun series(color: Color, select: (VoiceSample) -> Load?) {
            val path = Path()
            samples.forEachIndexed { index, point ->
                val x = size.width * (1f - (now - point.time).toFloat() / HISTORY_MS)
                val y = size.height * (1f - metric.value(select(point) ?: Load()) / scale)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = Stroke(width = 2.dp.toPx()))
        }
        if (samples.last().app != null) {
            series(tts) { it.app }
        } else {
            series(tts) { it.tts }
            series(asr) { it.asr }
        }
    }
}
