package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.effect.CmpAnimatedVisibility
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/**
 * Тон уведомления панели: [WAITING] — команда ушла, ждём статус (спиннер), [PROGRESS] — идёт действие (спиннер),
 * [SUCCESS], [ERROR], [WARNING] — итог или предупреждение со значком.
 */
enum class DiagnosticsNoticeTone { WAITING, PROGRESS, SUCCESS, ERROR, WARNING }

@Immutable
data class DiagnosticsNotice(val tone: DiagnosticsNoticeTone, val title: String, val subtitle: String? = null)

/**
 * Нижняя панель результата (подогреватель, холостой ход, топливо): уведомление над кнопками действий у большого
 * пальца. Уведомление остаётся до следующего действия; появляется и скрывается плавно, при скрытии показывает
 * прежний текст. [actions] — кнопки `CmpButton` (`Modifier.weight(1f)`), пусто — только уведомление.
 */
@Composable
internal fun DiagnosticsResultPanel(
    notice: DiagnosticsNotice?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    var last by remember { mutableStateOf(notice) }
    SideEffect { if (notice != null) last = notice }
    val shown = notice ?: last
    CmpColumn(modifier = modifier.fillMaxWidth().background(CmpTheme.colors.backgroundPagePrimary)) {
        CmpDivider()
        CmpColumn(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = CmpSpacing.space16)
                .padding(top = CmpSpacing.space12, bottom = CmpSpacing.space16),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CmpColumn(modifier = Modifier.widthIn(max = PanelMaxWidth).fillMaxWidth()) {
                CmpAnimatedVisibility(visible = notice != null, from = Alignment.Bottom) {
                    shown?.let { NoticeRow(it, Modifier.padding(bottom = CmpSpacing.space8)) }
                }
                CmpRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
                    content = actions,
                )
            }
        }
    }
}

@Composable
private fun NoticeRow(notice: DiagnosticsNotice, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val (background, tint) = when (notice.tone) {
        DiagnosticsNoticeTone.WAITING -> colors.backgroundSurfaceUltraHighlight to colors.brandPrimaryDefault
        DiagnosticsNoticeTone.PROGRESS -> colors.infoHighlight to colors.brandPrimaryDefault
        DiagnosticsNoticeTone.SUCCESS -> colors.successHighlight to colors.successDefault
        DiagnosticsNoticeTone.ERROR -> colors.errorHighlight to colors.errorDefault
        DiagnosticsNoticeTone.WARNING -> colors.warningHighlight to colors.warningDefault
    }
    CmpRow(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = CmpSize.buttonXl)
            .background(background, RoundedCornerShape(CmpRadius.cardMedium))
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(
                start = CmpSpacing.space12,
                end = CmpSpacing.space8,
                top = CmpSpacing.space8,
                bottom = CmpSpacing.space8,
            ),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpBox(modifier = Modifier.size(CmpSize.iconM), contentAlignment = Alignment.Center) {
            NoticeIcon(notice.tone, tint)
        }
        CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TextGap)) {
            CmpText(text = notice.title, style = CmpTextStyle.Headline3, color = colors.foregroundOnDarkPrimaryDefault)
            notice.subtitle?.let {
                CmpText(text = it, style = CmpTextStyle.Paragraph3, color = colors.foregroundOnDarkSecondaryDefault)
            }
        }
    }
}

@Composable
private fun NoticeIcon(tone: DiagnosticsNoticeTone, tint: Color) {
    val icon = when (tone) {
        DiagnosticsNoticeTone.WAITING, DiagnosticsNoticeTone.PROGRESS -> null
        DiagnosticsNoticeTone.SUCCESS -> CmpIcons.CheckCircle
        DiagnosticsNoticeTone.ERROR -> CmpIcons.AlertCircle
        DiagnosticsNoticeTone.WARNING -> CmpIcons.Warning
    }
    if (icon == null) {
        CmpCircularProgressIndicator(
            modifier = Modifier.size(SpinnerSize),
            strokeWidth = SpinnerStroke,
            color = tint,
            trackColor = tint.copy(alpha = SPINNER_TRACK_ALPHA),
        )
    } else {
        CmpIcon(icon = icon, contentDescription = null, tint = tint)
    }
}

private val PanelMaxWidth = 720.dp
private val TextGap = 2.dp
private val SpinnerSize = 22.dp
private val SpinnerStroke = 3.dp
private const val SPINNER_TRACK_ALPHA = 0.25f
