package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.subcomponents

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import org.jetbrains.compose.resources.painterResource
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import specmp.feature.device.diagnostics.generated.resources.Res
import specmp.feature.device.diagnostics.generated.resources.diagnostics_can_headlights
import specmp.feature.device.diagnostics.generated.resources.diagnostics_can_horn

@Composable
internal fun canCommandPainter(command: CanCommand): Painter = when (command) {
    CanCommand.HEADLIGHTS_ON, CanCommand.HEADLIGHTS_OFF -> painterResource(Res.drawable.diagnostics_can_headlights)
    CanCommand.HORN_100_MS, CanCommand.HORN_500_MS -> painterResource(Res.drawable.diagnostics_can_horn)
    else -> rememberVectorPainter(KitIcons.getValue(command).imageVector())
}

private val KitIcons = mapOf(
    CanCommand.ARM_ORIGINAL_ALARM to CmpIcons.ShieldOn,
    CanCommand.DISARM_ORIGINAL_ALARM to CmpIcons.ShieldOff,
    CanCommand.OPEN_TRUNK to CmpIcons.Trunk,
    CanCommand.SOUND_INDICATION_1 to CmpIcons.Siren,
    CanCommand.SOUND_INDICATION_2 to CmpIcons.Siren,
    CanCommand.BEFORE_REMOTE_START to CmpIcons.Autostart,
    CanCommand.AFTER_REMOTE_START to CmpIcons.Autostart,
    CanCommand.LOCK_DOORS to CmpIcons.ArmLock,
    CanCommand.UNLOCK_DOORS to CmpIcons.DisarmLock,
    CanCommand.KEYLESS_ON to CmpIcons.Key,
    CanCommand.KEYLESS_OFF to CmpIcons.KeyOff,
    CanCommand.OPEN_WINDOWS to CmpIcons.KeyboardDoubleArrowDown,
    CanCommand.CLOSE_WINDOWS to CmpIcons.KeyboardDoubleArrowUp,
    CanCommand.CLOSE_SUNROOF to CmpIcons.KeyboardDoubleArrowUp,
    CanCommand.FOLD_MIRRORS to CmpIcons.UnfoldLess,
    CanCommand.UNFOLD_MIRRORS to CmpIcons.UnfoldMore,
    CanCommand.BLINK_TURN_SIGNALS to CmpIcons.ChangeHistory,
    CanCommand.LIGHT_INDICATION_1 to CmpIcons.Lightbulb,
    CanCommand.LIGHT_INDICATION_2 to CmpIcons.Lightbulb,
    CanCommand.CAN_BLOCK to CmpIcons.Block,
    CanCommand.AUX_FUNCTION_1_ON to CmpIcons.ToggleOn,
    CanCommand.AUX_FUNCTION_1_OFF to CmpIcons.ToggleOff,
)
