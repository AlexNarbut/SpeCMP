package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.subcomponents

import org.jetbrains.compose.resources.StringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_after_start
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_arm
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_before_start
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_blink
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_can_block
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_close
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_close_sunroof
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_disarm
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_fold
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_horn_long
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_horn_short
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_lock
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_on
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_open
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_open_trunk
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_signal_1
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_signal_2
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_unfold
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_btn_unlock
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_after_remote_start
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_arm_original_alarm
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_aux_function_1_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_aux_function_1_on
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_before_remote_start
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_blink_turn_signals
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_can_block
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_close_sunroof
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_close_windows
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_disarm_original_alarm
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_fold_mirrors
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_headlights_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_headlights_on
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_horn_100_ms
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_horn_500_ms
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_keyless_off
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_keyless_on
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_light_indication_1
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_light_indication_2
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_lock_doors
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_open_trunk
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_open_windows
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_sound_indication_1
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_sound_indication_2
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_unfold_mirrors
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_item_unlock_doors
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_label_autostart
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_label_aux_function
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_label_headlights
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_label_horn
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_label_keyless
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_label_light_indication
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_label_locks
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_label_mirrors
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_label_oem_alarm
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_label_sound_indication
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_label_windows
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_title_group_access
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_title_group_autostart
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_title_group_light_sound
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_title_group_oem_alarm
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_title_group_other
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_can_title_group_windows
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanGroup
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanRow

/** Подпись на кнопке: в паре — короткая («Включить»), строку подписывает [rowTitle]. */
internal fun CanCommand.label(): StringResource = CanLabels.getValue(this)

private val CanLabels = mapOf(
    CanCommand.ARM_ORIGINAL_ALARM to Strings.string.diagnostics_can_btn_arm,
    CanCommand.DISARM_ORIGINAL_ALARM to Strings.string.diagnostics_can_btn_disarm,
    CanCommand.LOCK_DOORS to Strings.string.diagnostics_can_btn_lock,
    CanCommand.UNLOCK_DOORS to Strings.string.diagnostics_can_btn_unlock,
    CanCommand.OPEN_TRUNK to Strings.string.diagnostics_can_btn_open_trunk,
    CanCommand.KEYLESS_ON to Strings.string.diagnostics_can_btn_on,
    CanCommand.KEYLESS_OFF to Strings.string.diagnostics_can_btn_off,
    CanCommand.OPEN_WINDOWS to Strings.string.diagnostics_can_btn_open,
    CanCommand.CLOSE_WINDOWS to Strings.string.diagnostics_can_btn_close,
    CanCommand.CLOSE_SUNROOF to Strings.string.diagnostics_can_btn_close_sunroof,
    CanCommand.FOLD_MIRRORS to Strings.string.diagnostics_can_btn_fold,
    CanCommand.UNFOLD_MIRRORS to Strings.string.diagnostics_can_btn_unfold,
    CanCommand.BLINK_TURN_SIGNALS to Strings.string.diagnostics_can_btn_blink,
    CanCommand.HEADLIGHTS_ON to Strings.string.diagnostics_can_btn_on,
    CanCommand.HEADLIGHTS_OFF to Strings.string.diagnostics_can_btn_off,
    CanCommand.HORN_100_MS to Strings.string.diagnostics_can_btn_horn_short,
    CanCommand.HORN_500_MS to Strings.string.diagnostics_can_btn_horn_long,
    CanCommand.LIGHT_INDICATION_1 to Strings.string.diagnostics_can_btn_signal_1,
    CanCommand.LIGHT_INDICATION_2 to Strings.string.diagnostics_can_btn_signal_2,
    CanCommand.SOUND_INDICATION_1 to Strings.string.diagnostics_can_btn_signal_1,
    CanCommand.SOUND_INDICATION_2 to Strings.string.diagnostics_can_btn_signal_2,
    CanCommand.BEFORE_REMOTE_START to Strings.string.diagnostics_can_btn_before_start,
    CanCommand.AFTER_REMOTE_START to Strings.string.diagnostics_can_btn_after_start,
    CanCommand.CAN_BLOCK to Strings.string.diagnostics_can_btn_can_block,
    CanCommand.AUX_FUNCTION_1_ON to Strings.string.diagnostics_can_btn_on,
    CanCommand.AUX_FUNCTION_1_OFF to Strings.string.diagnostics_can_btn_off,
)

/** Полное название — для доступности, плашки ошибки и заголовка подтверждения. */
internal fun CanCommand.fullName(): StringResource = CanFullNames.getValue(this)

private val CanFullNames = mapOf(
    CanCommand.ARM_ORIGINAL_ALARM to Strings.string.diagnostics_can_item_arm_original_alarm,
    CanCommand.DISARM_ORIGINAL_ALARM to Strings.string.diagnostics_can_item_disarm_original_alarm,
    CanCommand.LOCK_DOORS to Strings.string.diagnostics_can_item_lock_doors,
    CanCommand.UNLOCK_DOORS to Strings.string.diagnostics_can_item_unlock_doors,
    CanCommand.OPEN_TRUNK to Strings.string.diagnostics_can_item_open_trunk,
    CanCommand.KEYLESS_ON to Strings.string.diagnostics_can_item_keyless_on,
    CanCommand.KEYLESS_OFF to Strings.string.diagnostics_can_item_keyless_off,
    CanCommand.OPEN_WINDOWS to Strings.string.diagnostics_can_item_open_windows,
    CanCommand.CLOSE_WINDOWS to Strings.string.diagnostics_can_item_close_windows,
    CanCommand.CLOSE_SUNROOF to Strings.string.diagnostics_can_item_close_sunroof,
    CanCommand.FOLD_MIRRORS to Strings.string.diagnostics_can_item_fold_mirrors,
    CanCommand.UNFOLD_MIRRORS to Strings.string.diagnostics_can_item_unfold_mirrors,
    CanCommand.BLINK_TURN_SIGNALS to Strings.string.diagnostics_can_item_blink_turn_signals,
    CanCommand.HEADLIGHTS_ON to Strings.string.diagnostics_can_item_headlights_on,
    CanCommand.HEADLIGHTS_OFF to Strings.string.diagnostics_can_item_headlights_off,
    CanCommand.HORN_100_MS to Strings.string.diagnostics_can_item_horn_100_ms,
    CanCommand.HORN_500_MS to Strings.string.diagnostics_can_item_horn_500_ms,
    CanCommand.LIGHT_INDICATION_1 to Strings.string.diagnostics_can_item_light_indication_1,
    CanCommand.LIGHT_INDICATION_2 to Strings.string.diagnostics_can_item_light_indication_2,
    CanCommand.SOUND_INDICATION_1 to Strings.string.diagnostics_can_item_sound_indication_1,
    CanCommand.SOUND_INDICATION_2 to Strings.string.diagnostics_can_item_sound_indication_2,
    CanCommand.BEFORE_REMOTE_START to Strings.string.diagnostics_can_item_before_remote_start,
    CanCommand.AFTER_REMOTE_START to Strings.string.diagnostics_can_item_after_remote_start,
    CanCommand.CAN_BLOCK to Strings.string.diagnostics_can_item_can_block,
    CanCommand.AUX_FUNCTION_1_ON to Strings.string.diagnostics_can_item_aux_function_1_on,
    CanCommand.AUX_FUNCTION_1_OFF to Strings.string.diagnostics_can_item_aux_function_1_off,
)

internal fun CanGroup.title(): StringResource = when (this) {
    CanGroup.OEM_ALARM -> Strings.string.diagnostics_can_title_group_oem_alarm
    CanGroup.ACCESS -> Strings.string.diagnostics_can_title_group_access
    CanGroup.WINDOWS -> Strings.string.diagnostics_can_title_group_windows
    CanGroup.LIGHT_SOUND -> Strings.string.diagnostics_can_title_group_light_sound
    CanGroup.AUTOSTART -> Strings.string.diagnostics_can_title_group_autostart
    CanGroup.OTHER -> Strings.string.diagnostics_can_title_group_other
}

internal fun CanRow.rowTitle(): StringResource? = when (this) {
    CanRow.OEM_ALARM -> Strings.string.diagnostics_can_label_oem_alarm
    CanRow.LOCKS -> Strings.string.diagnostics_can_label_locks
    CanRow.KEYLESS -> Strings.string.diagnostics_can_label_keyless
    CanRow.WINDOWS -> Strings.string.diagnostics_can_label_windows
    CanRow.MIRRORS -> Strings.string.diagnostics_can_label_mirrors
    CanRow.HEADLIGHTS -> Strings.string.diagnostics_can_label_headlights
    CanRow.HORN -> Strings.string.diagnostics_can_label_horn
    CanRow.LIGHT_INDICATION -> Strings.string.diagnostics_can_label_light_indication
    CanRow.SOUND_INDICATION -> Strings.string.diagnostics_can_label_sound_indication
    CanRow.AUTOSTART -> Strings.string.diagnostics_can_label_autostart
    CanRow.AUX_FUNCTION -> Strings.string.diagnostics_can_label_aux_function
    CanRow.TRUNK, CanRow.SUNROOF, CanRow.TURN_SIGNALS, CanRow.CAN_BLOCK -> null
}
