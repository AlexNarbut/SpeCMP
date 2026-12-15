package ru.alarmtrade.specmp.core.common.device

enum class ProgramModeBlocker { ARMED, IGNITION_ON, ENGINE_RUNNING, SERVICE_MODE }

/** Блок по BLE не пускает в режим программирования из-за своего состояния: команда входа и PIN не отправлялись. */
class ProgramModeBlockedException(val blockers: Set<ProgramModeBlocker>, cause: Throwable? = null) :
    Exception("Program mode is blocked by device state: ${blockers.joinToString()}", cause)

val Throwable.programModeBlockers: Set<ProgramModeBlocker>?
    get() = (this as? ProgramModeBlockedException)?.blockers
