package ru.alarmtrade.specmp.feature.device.state.domain.model

enum class StateCommand {
    ARM,
    DISARM,
    START_ENGINE,
    EXTEND_AUTOSTART,
    STOP_ENGINE,
    SAVE_IDLE_SPEED,
    OPEN_TRUNK,
    HEATER_ON,
    HEATER_OFF,

    /** Переключатель: SDK шлёт одну команду и на включение, и на выключение. */
    SERVICE_MODE_ON,
    SERVICE_MODE_OFF,
    PROGRAM_MODE_ON,
    PROGRAM_MODE_OFF,
    PANIC,
    LIGHT_WAY,

    /** Номер SIM выбирают в листе — команда уходит через `DeviceStateRepository.setActiveSim`. */
    SELECT_SIM,
    REQUEST_SIM_BALANCE,
}

enum class CommandReply {
    DONE,

    REJECTED,
}
