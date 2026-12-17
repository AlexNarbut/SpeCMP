package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.subcomponents

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_active_security
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_alarm
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_all_closed
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_armed
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_brake_pressed
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_disarmed
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_engine_running
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_heater_on
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_ignition_on
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_lights_on
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_neutral
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_open
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_programming_mode
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_label_service_mode
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_value_door_front_left
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_value_door_front_right
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_value_door_rear_left
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_value_door_rear_right
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_value_hood
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_value_trunk
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistorySecurity
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.CarFact
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.CarMode
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.CarOpening
import ru.alarmtrade.specmp.feature.device.presentation.core.vehicle.VehicleTone

@Composable
internal fun CarFact.dotColor(): Color {
    val colors = CmpTheme.colors
    return when (tone) {
        VehicleTone.ALARM -> colors.errorDefault
        VehicleTone.ACTIVE -> colors.brandPrimaryDefault
        VehicleTone.REST, VehicleTone.MUTED -> colors.foregroundOnDarkSecondaryDefault
    }
}

@Composable
internal fun CarFact.text(): String = when (this) {
    is CarFact.Alarm -> stringResource(Strings.string.eventhistory_details_label_alarm, reason.inSentence())

    is CarFact.Security -> stringResource(
        when (security) {
            HistorySecurity.DISARMED -> Strings.string.eventhistory_details_label_disarmed
            HistorySecurity.ARMED -> Strings.string.eventhistory_details_label_armed
            HistorySecurity.ACTIVE_ARMED -> Strings.string.eventhistory_details_label_active_security
        },
    )

    is CarFact.Open -> stringResource(
        Strings.string.eventhistory_details_label_open,
        openings.map { stringResource(it.label) }.joinToString(),
    )

    CarFact.AllClosed -> stringResource(Strings.string.eventhistory_details_label_all_closed)

    is CarFact.Mode -> stringResource(mode.label)
}

// Подсобытие SDK начинается с заглавной («Открыта дверь»), после «Тревога:» — со строчной; аббревиатуры не трогаем.
private fun String.inSentence(): String =
    if (length > 1 && this[1].isLowerCase()) replaceFirstChar { it.lowercaseChar() } else this

private val CarOpening.label: StringResource
    get() = when (this) {
        CarOpening.DOOR_FRONT_LEFT -> Strings.string.eventhistory_details_value_door_front_left
        CarOpening.DOOR_FRONT_RIGHT -> Strings.string.eventhistory_details_value_door_front_right
        CarOpening.DOOR_REAR_LEFT -> Strings.string.eventhistory_details_value_door_rear_left
        CarOpening.DOOR_REAR_RIGHT -> Strings.string.eventhistory_details_value_door_rear_right
        CarOpening.HOOD -> Strings.string.eventhistory_details_value_hood
        CarOpening.TRUNK -> Strings.string.eventhistory_details_value_trunk
    }

private val CarMode.label: StringResource
    get() = when (this) {
        CarMode.ENGINE_RUNNING -> Strings.string.eventhistory_details_label_engine_running
        CarMode.IGNITION_ON -> Strings.string.eventhistory_details_label_ignition_on
        CarMode.HEATER_ON -> Strings.string.eventhistory_details_label_heater_on
        CarMode.LIGHTS_ON -> Strings.string.eventhistory_details_label_lights_on
        CarMode.BRAKE_PRESSED -> Strings.string.eventhistory_details_label_brake_pressed
        CarMode.NEUTRAL -> Strings.string.eventhistory_details_label_neutral
        CarMode.SERVICE -> Strings.string.eventhistory_details_label_service_mode
        CarMode.PROGRAMMING -> Strings.string.eventhistory_details_label_programming_mode
    }
