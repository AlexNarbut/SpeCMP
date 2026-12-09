package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateControl
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunctionStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateSnapshot
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.toDiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel

/** Опрос — в `repeatOnSubscription`: экран в фоне блок не опрашивает; потеря связи отменяет опрос. */
@OptIn(ExperimentalCoroutinesApi::class)
class ClimateViewModel(
    deviceSession: DeviceSession,
    private val repository: ClimateRepository,
    private val dispatchers: AppDispatchers,
    temperatureRange: IntRange,
    private val timeSource: TimeSource = TimeSource.Monotonic,
) : BaseDeviceViewModel<ClimateState, Nothing>(
    deviceSession,
    ClimateState(temperatureRange = temperatureRange),
) {

    override suspend fun IntentScope.onStart() {
        onEachDeviceReady(::onDeviceReady)
        onDeviceLost(::onConnectionLost)
        intent { repeatOnSubscription { poll() } }
        select { lastSnapshot }
            .flatMapLatest { mark -> if (mark == null) flowOf(0) else secondsSince(mark) }
            .distinctUntilChanged()
            .collectIntoState { seconds -> copy(receivedSecondsAgo = seconds) }
    }

    private suspend fun poll() = subIntent {
        connectedDevice
            .flatMapLatest { device ->
                if (device == null) {
                    emptyFlow()
                } else {
                    repository.statuses().flowOn(dispatchers.io)
                        .onStart { reduce { copy(lastSnapshot = lastSnapshot ?: timeSource.markNow()) } }
                }
            }
            .collect { onResponse(it) }
    }

    private suspend fun onDeviceReady(device: AlarmDevice) = subIntent {
        reduce { copy(device = device.toDiagnosticsDevice()) }
    }

    private fun secondsSince(mark: TimeMark): Flow<Int> = flow {
        while (currentCoroutineContext().isActive) {
            emit(mark.elapsedNow().inWholeSeconds.toInt())
            delay(TICK)
        }
    }

    // Ошибка одного опроса не обрывает экран: остаётся последний снимок, через порог — «Не обновляется N с».
    private suspend fun onResponse(response: Response<ClimateSnapshot>) = subIntent {
        if (response !is Response.Success) return@subIntent
        val before = currentState.highlighted
        reduce { received(response.value).copy(lastSnapshot = timeSource.markNow()) }
        (currentState.highlighted - before).forEach(::unhighlightLater)
    }

    // Работа с блоком уже отменена; итог отправленных команд неизвестен — кнопки в покой, к первому снимку заново.
    private suspend fun onConnectionLost() = subIntent {
        reduce {
            copy(
                snapshot = null,
                lastSnapshot = null,
                commands = commands.filterValues { it != DiagnosticsCommandStatus.SENDING }.toImmutableMap(),
                awaiting = persistentMapOf(),
                highlighted = persistentSetOf(),
            )
        }
    }

    fun onCommand(control: ClimateControl) {
        intent { send(ClimateCommand.Switch(control)) }
    }

    fun onTemperatureOpen() {
        intent {
            val current = currentState.status(ClimateFunction.CLIMATE) as? ClimateFunctionStatus.Climate
            val text = current?.temperature?.toString().orEmpty()
            reduce { copy(temperatureInput = TemperatureInput(text)) }
        }
    }

    fun onTemperatureChange(text: String) {
        intent {
            reduce { copy(temperatureInput = temperatureInput?.copy(text = filterTemperature(text), error = false)) }
        }
    }

    fun onTemperatureSubmit() {
        intent {
            val input = currentState.temperatureInput ?: return@intent
            val celsius = parseTemperature(input.text, currentState.temperatureRange)
            if (celsius == null) {
                reduce { copy(temperatureInput = input.copy(error = true)) }
                return@intent
            }
            reduce { copy(temperatureInput = null) }
            send(ClimateCommand.SetTemperature(celsius))
        }
    }

    fun onTemperatureDismiss() {
        intent { reduce { copy(temperatureInput = null) } }
    }

    private fun send(command: ClimateCommand) {
        val control = command.control
        if (currentState.command(control) == DiagnosticsCommandStatus.SENDING) return
        val job = launchOnDevice {
            reduce { sending(control) }
            val reply = withTimeoutOrNull(COMMAND_TIMEOUT) { withContext(dispatchers.io) { repository.send(command) } }
            val status = reply.toCommandStatus()
            reduce { finished(control, status) }
            if (status == DiagnosticsCommandStatus.SENT) settleLater(control)
        }
        if (job == null) intent { reduce { finished(control, DiagnosticsCommandStatus.FAILED) } }
    }

    // «Отправлено» на кнопке — несколько секунд; статус не сменился за отведённое время — перестаём ждать.
    private fun settleLater(control: ClimateControl) {
        val wait = currentState.awaiting[control.function]
        intent {
            delay(SENT_VISIBLE)
            reduce {
                if (commands[control] == DiagnosticsCommandStatus.SENT) {
                    copy(commands = (commands - control).toImmutableMap())
                } else {
                    this
                }
            }
        }
        if (wait == null) return
        intent {
            delay(AWAIT_STATUS)
            reduce {
                if (awaiting[control.function] == wait) {
                    copy(awaiting = (awaiting - control.function).toImmutableMap())
                } else {
                    this
                }
            }
        }
    }

    private fun unhighlightLater(function: ClimateFunction) {
        intent {
            delay(HIGHLIGHT)
            reduce { copy(highlighted = (highlighted - function).toImmutableSet()) }
        }
    }

    private companion object {
        val TICK = 1.seconds
        val COMMAND_TIMEOUT = 15.seconds
        val SENT_VISIBLE = 3500.milliseconds
        val AWAIT_STATUS = 10.seconds
        val HIGHLIGHT = 1800.milliseconds
    }
}
