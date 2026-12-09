package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_btn_check_firmware
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_error_no_response
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_error_unsupported
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_hint_firmware
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_hint_retry
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.effect.CmpAnimatedVisibility
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpFlowRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/**
 * Плашка ошибки под строкой команды: видна при [status] `UNSUPPORTED` или `FAILED`, скрывается плавно с прежним
 * текстом. `UNSUPPORTED` — «[command]» не поддерживается + совет про прошивку и «Проверить прошивку»; `FAILED` —
 * «Блок не ответил. Попробуйте ещё раз» без кнопки. При узкой строке кнопка уходит под текст.
 */
@Composable
internal fun CommandErrorNotice(
    status: DiagnosticsCommandStatus,
    command: String,
    onOpenFirmware: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visible = status.isError()
    var last by remember { mutableStateOf(status.takeIf { visible }) }
    SideEffect { if (visible) last = status }
    CmpAnimatedVisibility(visible = visible, modifier = modifier) {
        when (if (visible) status else last) {
            DiagnosticsCommandStatus.UNSUPPORTED -> NoticeBody(
                title = stringResource(Strings.string.diagnostics_common_error_unsupported, command),
                hint = stringResource(Strings.string.diagnostics_common_hint_firmware),
                onOpenFirmware = onOpenFirmware,
            )

            DiagnosticsCommandStatus.FAILED -> NoticeBody(
                title = stringResource(Strings.string.diagnostics_common_error_no_response),
                hint = stringResource(Strings.string.diagnostics_common_hint_retry),
                onOpenFirmware = null,
            )

            else -> Unit
        }
    }
}

private fun DiagnosticsCommandStatus.isError() =
    this == DiagnosticsCommandStatus.UNSUPPORTED || this == DiagnosticsCommandStatus.FAILED

@Composable
private fun NoticeBody(title: String, hint: String, onOpenFirmware: (() -> Unit)?) {
    val colors = CmpTheme.colors
    CmpFlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.errorHighlight, RoundedCornerShape(CmpRadius.cardSmall))
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(
                start = CmpSpacing.space12,
                end = CmpSpacing.space8,
                top = CmpSpacing.space8,
                bottom = CmpSpacing.space8,
            ),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(icon = CmpIcons.AlertCircle, contentDescription = null, tint = colors.errorDefault)
        CmpText(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(title) }
                append(' ')
                append(hint)
            },
            style = CmpTextStyle.Paragraph3,
            color = colors.foregroundOnDarkPrimaryDefault,
            modifier = Modifier.weight(1f).widthIn(min = TextMinWidth),
        )
        onOpenFirmware?.let {
            CmpButton(
                text = stringResource(Strings.string.diagnostics_common_btn_check_firmware),
                onClick = it,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
                uppercase = false,
            )
        }
    }
}

private val TextMinWidth = 200.dp
