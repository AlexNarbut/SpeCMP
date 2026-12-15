package ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.can

import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.CanDiagnosticCode
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.CanDiagnosticCommand
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommandReply

internal fun CanCommand.toSdk(): CanDiagnosticCommand = CanDiagnosticCommand(SdkCodes.getValue(this))

private val SdkCodes = mapOf(
    CanCommand.ARM_ORIGINAL_ALARM to CanDiagnosticCode.ARM_ORIGINAL_ALARM,
    CanCommand.DISARM_ORIGINAL_ALARM to CanDiagnosticCode.DISARM_ORIGINAL_ALARM,
    CanCommand.LOCK_DOORS to CanDiagnosticCode.LOCK_DOORS,
    CanCommand.UNLOCK_DOORS to CanDiagnosticCode.UNLOCK_DOORS,
    CanCommand.OPEN_TRUNK to CanDiagnosticCode.UNLOCK_TRUNK,
    CanCommand.KEYLESS_ON to CanDiagnosticCode.ACTIVATE_KEYLESS,
    CanCommand.KEYLESS_OFF to CanDiagnosticCode.DEACTIVATE_KEYLESS,
    CanCommand.OPEN_WINDOWS to CanDiagnosticCode.OPEN_DOOR_WINDOWS,
    CanCommand.CLOSE_WINDOWS to CanDiagnosticCode.CLOSE_DOOR_WINDOWS,
    CanCommand.CLOSE_SUNROOF to CanDiagnosticCode.CLOSE_HATCH,
    CanCommand.FOLD_MIRRORS to CanDiagnosticCode.FOLD_MIRRORS,
    CanCommand.UNFOLD_MIRRORS to CanDiagnosticCode.UNFOLD_MIRRORS,
    CanCommand.BLINK_TURN_SIGNALS to CanDiagnosticCode.ACTIVATE_BLINKERS,
    CanCommand.HEADLIGHTS_ON to CanDiagnosticCode.ACTIVATE_LIGHTS,
    CanCommand.HEADLIGHTS_OFF to CanDiagnosticCode.DEACTIVATE_LIGHTS,
    CanCommand.HORN_100_MS to CanDiagnosticCode.ACTIVATE_SINGLE_HORN_BEEP_100MS,
    CanCommand.HORN_500_MS to CanDiagnosticCode.ACTIVATE_SINGLE_HORN_BEEP_500MS,
    CanCommand.LIGHT_INDICATION_1 to CanDiagnosticCode.LIGHT_INDICATION_1,
    CanCommand.LIGHT_INDICATION_2 to CanDiagnosticCode.LIGHT_INDICATION_2,
    CanCommand.SOUND_INDICATION_1 to CanDiagnosticCode.SOUND_INDICATION_1,
    CanCommand.SOUND_INDICATION_2 to CanDiagnosticCode.SOUND_INDICATION_2,
    CanCommand.BEFORE_REMOTE_START to CanDiagnosticCode.COMMAND_BEFORE_REMOTE_START,
    CanCommand.AFTER_REMOTE_START to CanDiagnosticCode.COMMAND_AFTER_REMOTE_START,
    CanCommand.CAN_BLOCK to CanDiagnosticCode.CAN_BLOCK,
    CanCommand.AUX_FUNCTION_1_ON to CanDiagnosticCode.ACTIVATE_FUNC_1,
    CanCommand.AUX_FUNCTION_1_OFF to CanDiagnosticCode.DEACTIVATE_FUNC_1,
)

internal fun DiagnosticCommandResult.toCanReply(): CanCommandReply = when (this) {
    DiagnosticCommandResult.SUPPORTED -> CanCommandReply.SUPPORTED
    DiagnosticCommandResult.UNSUPPORTED -> CanCommandReply.UNSUPPORTED
}
