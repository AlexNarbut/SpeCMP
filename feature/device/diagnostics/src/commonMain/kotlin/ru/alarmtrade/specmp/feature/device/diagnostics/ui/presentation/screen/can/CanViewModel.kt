package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanDiagnosticsRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.toDiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel

class CanViewModel(
    deviceSession: DeviceSession,
    private val repository: CanDiagnosticsRepository,
    private val dispatchers: AppDispatchers,
) : BaseDeviceViewModel<CanState, Nothing>(deviceSession, CanState()) {

    override suspend fun IntentScope.onStart() {
        onDeviceLost(::onConnectionLost)
        onEachDeviceReady(::onDeviceReady)
    }

    private suspend fun onDeviceReady(device: AlarmDevice) = subIntent {
        reduce { copy(device = device.toDiagnosticsDevice()) }
    }

    fun onCommand(command: CanCommand) {
        intent {
            if (currentState.status(command) == DiagnosticsCommandStatus.SENDING) return@intent
            if (command.caution() != null) {
                reduce { copy(confirm = command) }
            } else {
                send(command)
            }
        }
    }

    fun onConfirm() {
        intent {
            val command = currentState.confirm ?: return@intent
            reduce { copy(confirm = null) }
            send(command)
        }
    }

    fun onConfirmDismiss() {
        intent { reduce { copy(confirm = null) } }
    }

    // Отправка, оборванная потерей связи, итога не получит — кнопка возвращается в покой.
    private suspend fun onConnectionLost() = subIntent {
        reduce {
            copy(
                statuses = statuses.filterValues { it != DiagnosticsCommandStatus.SENDING }.toPersistentMap(),
                confirm = null,
            )
        }
    }

    private fun send(command: CanCommand) {
        launchOnDevice(command) {
            setStatus(command, DiagnosticsCommandStatus.SENDING)
            val reply = withTimeoutOrNull(COMMAND_TIMEOUT) {
                withContext(dispatchers.io) { repository.send(command) }
            }
            val status = reply.toStatus()
            setStatus(command, status)
            // «Отправлено» гаснет само; ошибка остаётся до следующего нажатия — у неё есть действие.
            if (status == DiagnosticsCommandStatus.SENT) {
                delay(RESULT_VISIBLE)
                setStatus(command, DiagnosticsCommandStatus.IDLE)
            }
        }
    }

    private suspend fun setStatus(command: CanCommand, status: DiagnosticsCommandStatus) = subIntent {
        reduce {
            val idle = status == DiagnosticsCommandStatus.IDLE
            copy(statuses = (if (idle) statuses - command else statuses + (command to status)).toPersistentMap())
        }
    }

    private fun Response<CanCommandReply>?.toStatus(): DiagnosticsCommandStatus = when (this) {
        is Response.Success -> when (value) {
            CanCommandReply.SUPPORTED -> DiagnosticsCommandStatus.SENT
            CanCommandReply.UNSUPPORTED -> DiagnosticsCommandStatus.UNSUPPORTED
        }

        is Response.Error, null -> DiagnosticsCommandStatus.FAILED
    }

    private companion object {
        val COMMAND_TIMEOUT = 15.seconds
        val RESULT_VISIBLE = 3500.milliseconds
    }
}
