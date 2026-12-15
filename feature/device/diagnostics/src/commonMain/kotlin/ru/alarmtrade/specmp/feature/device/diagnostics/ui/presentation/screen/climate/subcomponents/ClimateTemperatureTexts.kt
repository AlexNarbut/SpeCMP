package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.subcomponents

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_btn_send
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_error_temperature
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_hint_temperature
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_temperature
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_subtitle_temperature
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_title_temperature
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsInputTexts

@Composable
internal fun temperatureInputTexts(range: IntRange) = DiagnosticsInputTexts(
    title = stringResource(Strings.string.diagnostics_climate_title_temperature),
    subtitle = stringResource(Strings.string.diagnostics_climate_subtitle_temperature),
    label = stringResource(Strings.string.diagnostics_climate_label_temperature),
    unit = null,
    hint = stringResource(
        Strings.string.diagnostics_climate_hint_temperature,
        range.first.signed(),
        range.last.signed(),
    ),
    error = stringResource(
        Strings.string.diagnostics_climate_error_temperature,
        range.first.signed(),
        range.last.signed(),
    ),
    cancel = stringResource(Strings.string.diagnostics_climate_btn_cancel),
    confirm = stringResource(Strings.string.diagnostics_climate_btn_send),
)

/** Типографский минус (U+2212) вместо дефиса. */
private fun Int.signed(): String = toString().replace('-', '\u2212')
