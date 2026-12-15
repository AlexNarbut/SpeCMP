package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.toDiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel

@OptIn(ExperimentalCoroutinesApi::class)
internal class HeaterViewModel(
    deviceSession: DeviceSession,
    private val repository: HeaterRepository,
    private val dispatchers: AppDispatchers,
) : BaseDeviceViewModel<HeaterState, Nothing>(deviceSession, HeaterState()) {

    override suspend fun IntentScope.onStart() {
        onEachDeviceReady(::onDeviceReady)
        onDeviceLost(::onConnectionLost)
        intent { repeatOnSubscription { poll() } }
    }

    fun onToggle() {
        intent {
            val heater = currentState.heater ?: return@intent
            if (currentState.toggleBlocked) return@intent
            execute(if (heater.isOn) HeaterCommand.STOP else HeaterCommand.START)
        }
    }

    fun onClearErrors() {
        intent {
            val heater = currentState.heater ?: return@intent
            if (currentState.pending != null || heater.errors.isEmpty()) return@intent
            execute(HeaterCommand.CLEAR_ERRORS)
        }
    }

    private suspend fun poll() = subIntent {
        connectedDevice
            .flatMapLatest { device ->
                if (device == null) emptyFlow() else repository.statuses().flowOn(dispatchers.io)
            }
            .collect { response -> if (response is Response.Success) onStatus(response.value) }
    }

    // Ошибка одного опроса экран не трогает: остаётся последний статус.
    private suspend fun onStatus(status: HeaterStatus) = subIntent {
        val waiting = currentState.notice as? HeaterNotice.Waiting
        val reached = waiting != null && status.isOn == waiting.on
        reduce { copy(heater = status.toView(), notice = if (reached) null else notice) }
        if (reached) cancelLaunched(WAIT_KEY)
    }

    private suspend fun onDeviceReady(device: AlarmDevice) = subIntent {
        reduce { copy(device = device.toDiagnosticsDevice()) }
    }

    private suspend fun onConnectionLost() = subIntent {
        cancelLaunched(WAIT_KEY)
        cancelLaunched(HIDE_KEY)
        reduce { copy(heater = null, pending = null, notice = null) }
    }

    private suspend fun execute(command: HeaterCommand) = subIntent {
        cancelLaunched(WAIT_KEY)
        cancelLaunched(HIDE_KEY)
        reduce { copy(pending = command, notice = null) }
        val job = launchOnDevice(COMMAND_KEY) {
            val reply = withTimeoutOrNull(COMMAND_TIMEOUT) {
                withContext(dispatchers.io) { repository.send(command) }
            }
            val accepted = reply is Response.Success && reply.value == HeaterCommandReply.ACCEPTED
            when {
                !accepted -> reduce { copy(pending = null, notice = HeaterNotice.Failed) }
                command == HeaterCommand.CLEAR_ERRORS -> showCleared()
                else -> awaitStatus(on = command == HeaterCommand.START)
            }
        }
        if (job == null) reduce { copy(pending = null, notice = HeaterNotice.Failed) }
    }

    private suspend fun showCleared() = subIntent {
        reduce { copy(pending = null, notice = HeaterNotice.Cleared) }
        launchReplacing(HIDE_KEY) {
            delay(CLEARED_SHOWN)
            reduce { if (notice == HeaterNotice.Cleared) copy(notice = null) else this }
        }
    }

    // Блок подтверждает только приём команды — итог виден по следующему статусу.
    private suspend fun awaitStatus(on: Boolean) = subIntent {
        if (currentState.heater?.isOn == on) {
            reduce { copy(pending = null) }
            return@subIntent
        }
        reduce { copy(pending = null, notice = HeaterNotice.Waiting(on)) }
        launchReplacing(WAIT_KEY) {
            delay(STATUS_TIMEOUT)
            reduce { if (notice is HeaterNotice.Waiting) copy(notice = HeaterNotice.Failed) else this }
        }
    }

    private companion object {
        const val COMMAND_KEY = "command"
        const val WAIT_KEY = "wait"
        const val HIDE_KEY = "hide"
        val COMMAND_TIMEOUT = 15.seconds
        val STATUS_TIMEOUT = 30.seconds
        val CLEARED_SHOWN = 3500.milliseconds
    }
}
