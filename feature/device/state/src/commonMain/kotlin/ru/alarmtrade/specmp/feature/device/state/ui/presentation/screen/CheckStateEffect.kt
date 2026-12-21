package ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen

import ru.alarmtrade.specmp.feature.device.state.domain.model.StateCommand

sealed interface CheckStateEffect {
    data class CommandFinished(val command: StateCommand, val outcome: CommandOutcome) : CheckStateEffect

    data class CommandBlocked(val reason: CommandBlocker) : CheckStateEffect

    data object ProgramModeOff : CheckStateEffect

    data object Close : CheckStateEffect

    data object Next : CheckStateEffect
}
