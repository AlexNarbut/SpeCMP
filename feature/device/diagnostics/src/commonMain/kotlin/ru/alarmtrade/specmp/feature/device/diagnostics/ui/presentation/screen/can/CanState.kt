package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsDevice

/** [confirm] — опасная команда ждёт подтверждения диалогом. */
@Immutable
data class CanState(
    val statuses: ImmutableMap<CanCommand, DiagnosticsCommandStatus> = persistentMapOf(),
    val confirm: CanCommand? = null,
    val device: DiagnosticsDevice? = null,
) {
    fun status(command: CanCommand): DiagnosticsCommandStatus = statuses[command] ?: DiagnosticsCommandStatus.IDLE
}

/** Чем опасна команда: [MOVE] — двигает стёкла, люк или зеркала, [NOISE] — громкий звук. */
enum class CanCaution { MOVE, NOISE }

enum class CanGroup { OEM_ALARM, ACCESS, WINDOWS, LIGHT_SOUND, AUTOSTART, OTHER }

/** Строка экрана: пара команд — две кнопки под общей подписью, одиночная команда подписана самой кнопкой. */
enum class CanRow(val group: CanGroup, val commands: ImmutableList<CanCommand>, val caution: CanCaution? = null) {
    OEM_ALARM(
        CanGroup.OEM_ALARM,
        persistentListOf(CanCommand.ARM_ORIGINAL_ALARM, CanCommand.DISARM_ORIGINAL_ALARM),
    ),
    LOCKS(CanGroup.ACCESS, persistentListOf(CanCommand.LOCK_DOORS, CanCommand.UNLOCK_DOORS)),
    TRUNK(CanGroup.ACCESS, persistentListOf(CanCommand.OPEN_TRUNK)),
    KEYLESS(CanGroup.ACCESS, persistentListOf(CanCommand.KEYLESS_ON, CanCommand.KEYLESS_OFF)),
    WINDOWS(
        CanGroup.WINDOWS,
        persistentListOf(CanCommand.OPEN_WINDOWS, CanCommand.CLOSE_WINDOWS),
        CanCaution.MOVE,
    ),
    SUNROOF(CanGroup.WINDOWS, persistentListOf(CanCommand.CLOSE_SUNROOF), CanCaution.MOVE),
    MIRRORS(
        CanGroup.WINDOWS,
        persistentListOf(CanCommand.FOLD_MIRRORS, CanCommand.UNFOLD_MIRRORS),
        CanCaution.MOVE,
    ),
    TURN_SIGNALS(CanGroup.LIGHT_SOUND, persistentListOf(CanCommand.BLINK_TURN_SIGNALS)),
    HEADLIGHTS(CanGroup.LIGHT_SOUND, persistentListOf(CanCommand.HEADLIGHTS_ON, CanCommand.HEADLIGHTS_OFF)),
    HORN(
        CanGroup.LIGHT_SOUND,
        persistentListOf(CanCommand.HORN_100_MS, CanCommand.HORN_500_MS),
        CanCaution.NOISE,
    ),
    LIGHT_INDICATION(
        CanGroup.LIGHT_SOUND,
        persistentListOf(CanCommand.LIGHT_INDICATION_1, CanCommand.LIGHT_INDICATION_2),
    ),
    SOUND_INDICATION(
        CanGroup.LIGHT_SOUND,
        persistentListOf(CanCommand.SOUND_INDICATION_1, CanCommand.SOUND_INDICATION_2),
        CanCaution.NOISE,
    ),
    AUTOSTART(
        CanGroup.AUTOSTART,
        persistentListOf(CanCommand.BEFORE_REMOTE_START, CanCommand.AFTER_REMOTE_START),
    ),
    CAN_BLOCK(CanGroup.OTHER, persistentListOf(CanCommand.CAN_BLOCK)),
    AUX_FUNCTION(CanGroup.OTHER, persistentListOf(CanCommand.AUX_FUNCTION_1_ON, CanCommand.AUX_FUNCTION_1_OFF)),
}

fun CanCommand.row(): CanRow = CanRow.entries.first { this in it.commands }

fun CanCommand.caution(): CanCaution? = row().caution
