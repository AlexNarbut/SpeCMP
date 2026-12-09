package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.subcomponents

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_btn_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_btn_on
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_btn_set_temperature
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_btn_windows_down
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_btn_windows_up
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_format_command
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_air_conditioner
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_climate
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_comfort
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_command_1
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_command_2
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_command_3
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_defroster
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_glass_heating
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_hv_bat_heating
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_seat_aeration
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_seat_heating
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_label_steering_heating
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_title_group_climate
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_title_group_extra
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_title_group_hybrid
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_title_group_seats
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_title_group_windows
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_value_action_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_value_action_on
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_value_action_set_temperature
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_value_action_windows_down
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_climate_value_action_windows_up
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateControl
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunction
import specmp.feature.device.diagnostics.generated.resources.Res
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_ac_unit
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_air
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_arrow_down
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_arrow_up
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_climate
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_comfort
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_command_1
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_command_2
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_command_3
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_defroster
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_glass_heating
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_hv_battery
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_power_off
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_seat_heating
import specmp.feature.device.diagnostics.generated.resources.diagnostics_climate_steering_heating

/** Группа карточек экрана: заголовок и функции в порядке макета. */
internal enum class ClimateGroup(val title: StringResource, val functions: List<ClimateFunction>) {
    SEATS(
        Strings.string.diagnostics_climate_title_group_seats,
        listOf(ClimateFunction.SEAT_HEATING, ClimateFunction.SEAT_AERATION, ClimateFunction.STEERING_HEATING),
    ),
    WINDOWS(
        Strings.string.diagnostics_climate_title_group_windows,
        listOf(ClimateFunction.GLASS_HEATING, ClimateFunction.DEFROSTER, ClimateFunction.COMFORT),
    ),
    CLIMATE(
        Strings.string.diagnostics_climate_title_group_climate,
        listOf(ClimateFunction.CLIMATE, ClimateFunction.AIR_CONDITIONER),
    ),
    HYBRID(Strings.string.diagnostics_climate_title_group_hybrid, listOf(ClimateFunction.HV_BAT_HEATING)),
    EXTRA(
        Strings.string.diagnostics_climate_title_group_extra,
        listOf(ClimateFunction.COMMAND_1, ClimateFunction.COMMAND_2, ClimateFunction.COMMAND_3),
    ),
}

internal fun ClimateFunction.label(): StringResource = when (this) {
    ClimateFunction.SEAT_HEATING -> Strings.string.diagnostics_climate_label_seat_heating
    ClimateFunction.SEAT_AERATION -> Strings.string.diagnostics_climate_label_seat_aeration
    ClimateFunction.STEERING_HEATING -> Strings.string.diagnostics_climate_label_steering_heating
    ClimateFunction.GLASS_HEATING -> Strings.string.diagnostics_climate_label_glass_heating
    ClimateFunction.DEFROSTER -> Strings.string.diagnostics_climate_label_defroster
    ClimateFunction.COMFORT -> Strings.string.diagnostics_climate_label_comfort
    ClimateFunction.CLIMATE -> Strings.string.diagnostics_climate_label_climate
    ClimateFunction.AIR_CONDITIONER -> Strings.string.diagnostics_climate_label_air_conditioner
    ClimateFunction.HV_BAT_HEATING -> Strings.string.diagnostics_climate_label_hv_bat_heating
    ClimateFunction.COMMAND_1 -> Strings.string.diagnostics_climate_label_command_1
    ClimateFunction.COMMAND_2 -> Strings.string.diagnostics_climate_label_command_2
    ClimateFunction.COMMAND_3 -> Strings.string.diagnostics_climate_label_command_3
}

/** Иконки Pandora (подогревы, климат) — крупнее Material в той же плашке, как в макете. */
internal val ClimateFunction.pandoraIcon: Boolean
    get() = this in PANDORA_ICONS

internal fun ClimateFunction.icon(): DrawableResource = when (this) {
    ClimateFunction.SEAT_HEATING -> Res.drawable.diagnostics_climate_seat_heating
    ClimateFunction.SEAT_AERATION -> Res.drawable.diagnostics_climate_air
    ClimateFunction.STEERING_HEATING -> Res.drawable.diagnostics_climate_steering_heating
    ClimateFunction.GLASS_HEATING -> Res.drawable.diagnostics_climate_glass_heating
    ClimateFunction.DEFROSTER -> Res.drawable.diagnostics_climate_defroster
    ClimateFunction.COMFORT -> Res.drawable.diagnostics_climate_comfort
    ClimateFunction.CLIMATE -> Res.drawable.diagnostics_climate_climate
    ClimateFunction.AIR_CONDITIONER -> Res.drawable.diagnostics_climate_ac_unit
    ClimateFunction.HV_BAT_HEATING -> Res.drawable.diagnostics_climate_hv_battery
    ClimateFunction.COMMAND_1 -> Res.drawable.diagnostics_climate_command_1
    ClimateFunction.COMMAND_2 -> Res.drawable.diagnostics_climate_command_2
    ClimateFunction.COMMAND_3 -> Res.drawable.diagnostics_climate_command_3
}

internal fun ClimateAction.label(): StringResource = when (this) {
    ClimateAction.ON -> Strings.string.diagnostics_climate_btn_on
    ClimateAction.OFF -> Strings.string.diagnostics_climate_btn_off
    ClimateAction.WINDOWS_UP -> Strings.string.diagnostics_climate_btn_windows_up
    ClimateAction.WINDOWS_DOWN -> Strings.string.diagnostics_climate_btn_windows_down
    ClimateAction.SET_TEMPERATURE -> Strings.string.diagnostics_climate_btn_set_temperature
}

private fun ClimateAction.verb(): StringResource = when (this) {
    ClimateAction.ON -> Strings.string.diagnostics_climate_value_action_on
    ClimateAction.OFF -> Strings.string.diagnostics_climate_value_action_off
    ClimateAction.WINDOWS_UP -> Strings.string.diagnostics_climate_value_action_windows_up
    ClimateAction.WINDOWS_DOWN -> Strings.string.diagnostics_climate_value_action_windows_down
    ClimateAction.SET_TEMPERATURE -> Strings.string.diagnostics_climate_value_action_set_temperature
}

@Composable
internal fun ClimateAction.painter(): Painter = when (this) {
    ClimateAction.ON -> rememberVectorPainter(CmpIcons.PowerSettingsNew.imageVector())
    ClimateAction.OFF -> painterResource(Res.drawable.diagnostics_climate_power_off)
    ClimateAction.WINDOWS_UP -> painterResource(Res.drawable.diagnostics_climate_arrow_up)
    ClimateAction.WINDOWS_DOWN -> painterResource(Res.drawable.diagnostics_climate_arrow_down)
    ClimateAction.SET_TEMPERATURE -> rememberVectorPainter(CmpIcons.Tune.imageVector())
}

/** Полное имя команды для плашки ошибки: «Подогрев сидений: включить». */
@Composable
internal fun ClimateControl.fullName(): String = stringResource(
    Strings.string.diagnostics_climate_format_command,
    stringResource(function.label()),
    stringResource(action.verb()),
)

private val PANDORA_ICONS = setOf(
    ClimateFunction.SEAT_HEATING,
    ClimateFunction.STEERING_HEATING,
    ClimateFunction.GLASS_HEATING,
    ClimateFunction.DEFROSTER,
    ClimateFunction.CLIMATE,
)
