package ru.alarmtrade.specmp.feature.device.state.ui.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_a11y_gauge
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_btn_done
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_btn_save
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_btn_save_rpm
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_error_no_link
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_error_no_reply
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_error_rejected
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_format_rpm
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_hint_high
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_hint_low
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_hint_steady
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_msg_saved
import ru.alarmtrade.specmp.core.localization.resources.devicestate_idlespeed_title_sheet
import ru.alarmtrade.specmp.core.localization.resources.devicestate_unit_label_rpm
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpAdaptiveBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpTachometer
import ru.alarmtrade.specmp.core.ui.view.progress.CmpTachometerDefaults
import ru.alarmtrade.specmp.core.ui.view.sheet.CmpBottomSheet
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.core.ui.view.text.cmpTextLinesHeight
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CommandOutcome
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.IdleSpeedBlocker

internal const val IDLE_SPEED_SAVE_TAG = "devicestate_idlespeed_save"

/** Запись холостого хода: живые обороты, подсказка или итог записи; низкое окно — тахометр слева, кнопки справа. */
@Composable
internal fun IdleSpeedSheet(
    rpm: Int,
    savedRpm: Int?,
    blocker: IdleSpeedBlocker?,
    saving: Boolean,
    result: CommandOutcome?,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val status = idleSpeedStatus(rpm, savedRpm, blocker, result)
    val actions: @Composable () -> Unit = {
        IdleSpeedActions(
            rpm = rpm.takeIf { blocker == null },
            saving = saving,
            saved = result == CommandOutcome.DONE,
            onSave = onSave,
            onDismiss = onDismiss,
        )
    }
    CmpBottomSheet(onDismissRequest = onDismiss) {
        CmpAdaptiveBox { window ->
            CmpColumn(
                modifier = Modifier.fillMaxWidth().padding(
                    start = CmpSpacing.screenPaddingH,
                    end = CmpSpacing.screenPaddingH,
                    bottom = CmpSpacing.space24,
                ),
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
            ) {
                CmpText(
                    text = stringResource(Strings.string.devicestate_idlespeed_title_sheet),
                    style = CmpTextStyle.Headline1,
                )
                if (window.isLowHeight) {
                    CmpRow(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space24),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IdleSpeedGauge(rpm, savedRpm, CmpTachometerDefaults.LowHeightMaxWidth)
                        CmpColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
                        ) {
                            IdleSpeedStatusRow(status)
                            actions()
                        }
                    }
                } else {
                    CmpColumn(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
                    ) {
                        IdleSpeedGauge(rpm, savedRpm)
                        IdleSpeedStatusRow(status)
                        actions()
                    }
                }
            }
        }
    }
}

@Composable
private fun IdleSpeedGauge(rpm: Int, savedRpm: Int?, maxWidth: Dp = CmpTachometerDefaults.PhoneMaxWidth) {
    CmpTachometer(
        value = rpm,
        unit = stringResource(Strings.string.devicestate_unit_label_rpm),
        contentDescription = stringResource(Strings.string.devicestate_idlespeed_a11y_gauge),
        valueDescription = stringResource(Strings.string.devicestate_idlespeed_format_rpm, rpm),
        marker = savedRpm,
        maxWidth = maxWidth,
    )
}

@Immutable
private class IdleSpeedStatus(val icon: CmpIcons, val tint: Color, val text: String)

@Composable
private fun idleSpeedStatus(
    rpm: Int,
    savedRpm: Int?,
    blocker: IdleSpeedBlocker?,
    result: CommandOutcome?,
): IdleSpeedStatus {
    val colors = CmpTheme.colors
    val zone = CmpTachometerDefaults.IdleZone
    return when {
        result == CommandOutcome.DONE -> IdleSpeedStatus(
            icon = CmpIcons.CheckCircle,
            tint = colors.successDefault,
            text = stringResource(Strings.string.devicestate_idlespeed_msg_saved, savedRpm ?: rpm),
        )

        result != null -> IdleSpeedStatus(CmpIcons.ErrorOutline, colors.errorDefault, stringResource(result.idleError))

        blocker != null -> IdleSpeedStatus(
            icon = CmpIcons.Info,
            tint = colors.foregroundOnDarkSecondaryDefault,
            text = stringResource(blocker.text),
        )

        rpm in zone.from..zone.to -> IdleSpeedStatus(
            icon = CmpIcons.Info,
            tint = colors.brandPrimaryDefault,
            text = stringResource(Strings.string.devicestate_idlespeed_hint_steady),
        )

        else -> IdleSpeedStatus(
            icon = CmpIcons.Warning,
            tint = colors.foregroundOnDarkPrimaryDefault,
            text = stringResource(
                if (rpm > zone.to) {
                    Strings.string.devicestate_idlespeed_hint_high
                } else {
                    Strings.string.devicestate_idlespeed_hint_low
                },
                zone.from,
                zone.to,
            ),
        )
    }
}

private val CommandOutcome.idleError: StringResource
    get() = when (this) {
        CommandOutcome.REJECTED -> Strings.string.devicestate_idlespeed_error_rejected
        CommandOutcome.NO_LINK -> Strings.string.devicestate_idlespeed_error_no_link
        CommandOutcome.NO_REPLY, CommandOutcome.DONE -> Strings.string.devicestate_idlespeed_error_no_reply
    }

/** Место под три строки держится всегда: смена текста не двигает кнопки. */
@Composable
private fun IdleSpeedStatusRow(status: IdleSpeedStatus) {
    CmpRow(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = cmpTextLinesHeight(CmpTextStyle.Paragraph2, STATUS_LINES))
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(
            icon = status.icon,
            contentDescription = null,
            tint = status.tint,
            modifier = Modifier.size(CmpSize.iconM),
        )
        CmpText(text = status.text, style = CmpTextStyle.Paragraph2, modifier = Modifier.weight(1f))
    }
}

/** [rpm] `null` — записать сейчас нельзя. */
@Composable
private fun IdleSpeedActions(rpm: Int?, saving: Boolean, saved: Boolean, onSave: () -> Unit, onDismiss: () -> Unit) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        if (saved) {
            CmpButton(
                text = stringResource(Strings.string.devicestate_idlespeed_btn_done),
                onClick = onDismiss,
                type = CmpButtonType.Accent,
                fullWidth = true,
            )
        } else {
            CmpButton(
                text = if (rpm != null) {
                    stringResource(Strings.string.devicestate_idlespeed_btn_save_rpm, rpm)
                } else {
                    stringResource(Strings.string.devicestate_idlespeed_btn_save)
                },
                onClick = onSave,
                type = CmpButtonType.Accent,
                enabled = rpm != null,
                loading = saving,
                fullWidth = true,
                modifier = Modifier.testTag(IDLE_SPEED_SAVE_TAG),
            )
            CmpButton(
                text = stringResource(Strings.string.devicestate_idlespeed_btn_cancel),
                onClick = onDismiss,
                type = CmpButtonType.Secondary,
                fullWidth = true,
            )
        }
    }
}

private const val STATUS_LINES = 3
