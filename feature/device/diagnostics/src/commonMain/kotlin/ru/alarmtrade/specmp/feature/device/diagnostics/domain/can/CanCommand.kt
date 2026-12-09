package ru.alarmtrade.specmp.feature.device.diagnostics.domain.can

enum class CanCommand {
    ARM_ORIGINAL_ALARM,
    DISARM_ORIGINAL_ALARM,
    LOCK_DOORS,
    UNLOCK_DOORS,
    OPEN_TRUNK,
    KEYLESS_ON,
    KEYLESS_OFF,
    OPEN_WINDOWS,
    CLOSE_WINDOWS,
    CLOSE_SUNROOF,
    FOLD_MIRRORS,
    UNFOLD_MIRRORS,
    BLINK_TURN_SIGNALS,
    HEADLIGHTS_ON,
    HEADLIGHTS_OFF,
    HORN_100_MS,
    HORN_500_MS,
    LIGHT_INDICATION_1,
    LIGHT_INDICATION_2,
    SOUND_INDICATION_1,
    SOUND_INDICATION_2,
    BEFORE_REMOTE_START,
    AFTER_REMOTE_START,
    CAN_BLOCK,
    AUX_FUNCTION_1_ON,
    AUX_FUNCTION_1_OFF,
}

/** Ответ блока: команду он либо поддерживает, либо нет; выполнила ли её машина — видно только на машине. */
enum class CanCommandReply { SUPPORTED, UNSUPPORTED }
