package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.subcomponents

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_btn_clear
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_format_error_code
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_title_error
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_heater_title_errors
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.effect.CmpAnimatedVisibility
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/** Карточка ошибок — первой на экране; при скрытии держит прежние коды, пока сворачивается. */
@Composable
internal fun HeaterErrorCard(
    errors: ImmutableList<Int>,
    clearing: Boolean,
    enabled: Boolean,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val last = remember { HeaterLastErrors(errors) }
    SideEffect { if (errors.isNotEmpty()) last.value = errors }
    val shown = errors.ifEmpty { last.value }
    CmpAnimatedVisibility(visible = errors.isNotEmpty(), modifier = modifier) {
        ErrorCardBody(
            errors = shown,
            clearing = clearing,
            enabled = enabled,
            onClear = onClear,
            modifier = Modifier.padding(bottom = CmpSpacing.space24),
        )
    }
}

@Composable
private fun ErrorCardBody(
    errors: ImmutableList<Int>,
    clearing: Boolean,
    enabled: Boolean,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    CmpRow(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.errorHighlight, shape)
            .border(1.5.dp, colors.errorDefault.copy(alpha = BORDER_ALPHA), shape)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(start = 14.dp, end = CmpSpacing.space12, top = CmpSpacing.space12, bottom = CmpSpacing.space12),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ErrorSummary(errors, Modifier.weight(1f))
        CmpButton(
            text = stringResource(Strings.string.diagnostics_heater_btn_clear),
            onClick = onClear,
            enabled = enabled,
            type = CmpButtonType.TertiaryDanger,
            size = CmpButtonSize.S,
            loading = clearing,
            icon = CmpIcons.DeleteSweep,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ErrorSummary(errors: ImmutableList<Int>, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    CmpRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(
            icon = CmpIcons.AlertCircle,
            contentDescription = null,
            modifier = Modifier.size(28.dp),
            tint = colors.errorDefault,
        )
        CmpColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CmpText(
                text = if (errors.size == 1) {
                    stringResource(Strings.string.diagnostics_heater_title_error)
                } else {
                    pluralStringResource(Strings.plurals.diagnostics_heater_title_errors, errors.size, errors.size)
                },
                style = CmpTextStyle.Headline3,
                color = colors.foregroundOnDarkPrimaryDefault,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                errors.forEach { code -> ErrorCode(code) }
            }
        }
    }
}

@Composable
private fun ErrorCode(code: Int) {
    CmpBox(
        modifier = Modifier
            .height(CmpSize.tag)
            .background(CmpTheme.colors.backgroundPagePrimary, RoundedCornerShape(CmpRadius.tags))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        CmpText(
            text = stringResource(Strings.string.diagnostics_heater_format_error_code, code),
            style = CmpTextStyle.Mono1,
            color = CmpTheme.colors.foregroundOnDarkPrimaryDefault,
        )
    }
}

private class HeaterLastErrors(var value: ImmutableList<Int>)

private const val BORDER_ALPHA = 0.45f
