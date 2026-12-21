package ru.alarmtrade.specmp.feature.device.state.ui.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.devicestate_progsheet_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.devicestate_progsheet_btn_exit
import ru.alarmtrade.specmp.core.localization.resources.devicestate_progsheet_msg
import ru.alarmtrade.specmp.core.localization.resources.devicestate_progsheet_msg_error
import ru.alarmtrade.specmp.core.localization.resources.devicestate_progsheet_title
import ru.alarmtrade.specmp.core.localization.resources.devicestate_servicesheet_btn_off
import ru.alarmtrade.specmp.core.localization.resources.devicestate_servicesheet_hint
import ru.alarmtrade.specmp.core.localization.resources.devicestate_servicesheet_msg
import ru.alarmtrade.specmp.core.localization.resources.devicestate_servicesheet_msg_busy
import ru.alarmtrade.specmp.core.localization.resources.devicestate_servicesheet_msg_wait
import ru.alarmtrade.specmp.core.localization.resources.devicestate_servicesheet_title
import ru.alarmtrade.specmp.core.localization.resources.devicestate_stalesheet_btn_ok
import ru.alarmtrade.specmp.core.localization.resources.devicestate_stalesheet_msg
import ru.alarmtrade.specmp.core.localization.resources.devicestate_stalesheet_title
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.sheet.CmpBottomSheet
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand

internal const val PROGRAM_SHEET_EXIT_TAG = "devicestate_progsheet_exit"
internal const val PROGRAM_SHEET_CANCEL_TAG = "devicestate_progsheet_cancel"
internal const val STALE_SHEET_OK_TAG = "devicestate_stalesheet_ok"
private val ModeTileSize = 48.dp
private val SpinnerStroke = 2.5.dp

/** [row] — низкое окно: кнопки в ряд, главная справа под большим пальцем. */
@Composable
internal fun ProgramModeSheet(error: Boolean, row: Boolean, onExit: () -> Unit, onDismiss: () -> Unit) {
    val colors = CmpTheme.colors
    CmpBottomSheet(onDismissRequest = onDismiss) {
        CmpColumn(
            modifier = Modifier.fillMaxWidth().padding(
                start = CmpSpacing.screenPaddingH,
                end = CmpSpacing.screenPaddingH,
                bottom = CmpSpacing.space24,
            ),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
        ) {
            CmpRow(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
            ) {
                CmpBox(
                    modifier = Modifier
                        .size(CmpSize.iconXxl)
                        .background(colors.warningHighlight, RoundedCornerShape(CmpRadius.cardSmall)),
                    contentAlignment = Alignment.Center,
                ) {
                    CmpIcon(
                        icon = CmpIcons.Warning,
                        contentDescription = null,
                        tint = colors.warningDefault,
                        modifier = Modifier.size(CmpSize.iconL),
                    )
                }
                CmpText(
                    text = stringResource(Strings.string.devicestate_progsheet_title),
                    style = CmpTextStyle.Headline2,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
            }
            CmpText(
                text = stringResource(
                    if (error) {
                        Strings.string.devicestate_progsheet_msg_error
                    } else {
                        Strings.string.devicestate_progsheet_msg
                    },
                ),
                style = CmpTextStyle.Paragraph1,
            )
            val exit: @Composable (Modifier) -> Unit = { modifier ->
                CmpButton(
                    text = stringResource(Strings.string.devicestate_progsheet_btn_exit),
                    onClick = onExit,
                    type = CmpButtonType.Accent,
                    fullWidth = true,
                    maxLines = 2,
                    modifier = modifier.testTag(PROGRAM_SHEET_EXIT_TAG),
                )
            }
            val cancel: @Composable (Modifier) -> Unit = { modifier ->
                CmpButton(
                    text = stringResource(Strings.string.devicestate_progsheet_btn_cancel),
                    onClick = onDismiss,
                    type = CmpButtonType.Secondary,
                    fullWidth = true,
                    modifier = modifier.testTag(PROGRAM_SHEET_CANCEL_TAG),
                )
            }
            if (row) {
                CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
                    cancel(Modifier.weight(1f))
                    exit(Modifier.weight(2f))
                }
            } else {
                CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
                    exit(Modifier)
                    cancel(Modifier)
                }
            }
        }
    }
}

/** [busy] — «Выключить» отправлено: кнопки нет, ждём снимка без ТО. */
@Composable
internal fun ServiceModeSheet(
    busy: Boolean,
    holdDuration: HoldDuration,
    onTurnOff: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CmpTheme.colors
    PanelSheet(title = stringResource(Strings.string.devicestate_servicesheet_title), onDismiss = onDismiss) {
        CmpRow(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.infoHighlight, RoundedCornerShape(CmpRadius.cardMedium))
                .padding(CmpSpacing.space12),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            CmpBox(
                modifier = Modifier
                    .size(ModeTileSize)
                    .background(colors.backgroundSurfaceCard, RoundedCornerShape(CmpRadius.cardSmall)),
                contentAlignment = Alignment.Center,
            ) {
                if (busy) {
                    CmpCircularProgressIndicator(
                        modifier = Modifier.size(CmpSize.iconM),
                        strokeWidth = SpinnerStroke,
                        trackColor = Color.Transparent,
                    )
                } else {
                    // info-default на info-highlight в светлой теме ниже 3:1 — значок чернилами, тон держит подложка.
                    CmpIcon(
                        painter = commandPainter(StateCommand.SERVICE_MODE_ON),
                        contentDescription = null,
                        tint = colors.foregroundOnDarkPrimaryDefault,
                        modifier = Modifier.size(CmpSize.iconL),
                    )
                }
            }
            CmpColumn(modifier = Modifier.weight(1f)) {
                CmpText(
                    text = stringResource(
                        if (busy) {
                            Strings.string.devicestate_servicesheet_msg_busy
                        } else {
                            Strings.string.devicestate_servicesheet_msg
                        },
                    ),
                    style = CmpTextStyle.Paragraph1,
                )
                if (busy) {
                    CmpText(
                        text = stringResource(Strings.string.devicestate_servicesheet_msg_wait),
                        style = CmpTextStyle.Paragraph2,
                        color = colors.foregroundOnDarkSecondaryDefault,
                    )
                }
            }
        }
        CmpText(
            text = stringResource(Strings.string.devicestate_servicesheet_hint),
            style = CmpTextStyle.Paragraph2,
            color = colors.foregroundOnDarkSecondaryDefault,
        )
        if (!busy) {
            HoldActionButton(
                text = stringResource(Strings.string.devicestate_servicesheet_btn_off),
                holdDuration = holdDuration,
                onFire = onTurnOff,
                fullWidth = true,
            )
        }
    }
}

@Composable
internal fun StaleSheet(seconds: Int, onDismiss: () -> Unit) {
    PanelSheet(title = stringResource(Strings.string.devicestate_stalesheet_title, seconds), onDismiss = onDismiss) {
        CmpText(text = stringResource(Strings.string.devicestate_stalesheet_msg), style = CmpTextStyle.Paragraph1)
        CmpButton(
            text = stringResource(Strings.string.devicestate_stalesheet_btn_ok),
            onClick = onDismiss,
            type = CmpButtonType.Secondary,
            fullWidth = true,
            modifier = Modifier.testTag(STALE_SHEET_OK_TAG),
        )
    }
}
