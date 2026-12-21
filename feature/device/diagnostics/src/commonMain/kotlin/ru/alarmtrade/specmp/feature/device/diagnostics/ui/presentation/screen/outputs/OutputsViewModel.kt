package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputChannel
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputPulse
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputsDiagnosticsRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.DiagnosticsCommandStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.toDiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel

class OutputsViewModel(
    deviceSession: DeviceSession,
    private val repository: OutputsDiagnosticsRepository,
    private val dispatchers: AppDispatchers,
) : BaseDeviceViewModel<OutputsState, Nothing>(deviceSession, OutputsState()) {

    // Настройки читаются, только пока экран подписан: вкладка «Проверки состояния» за кадром блок не нагружает.
    override suspend fun IntentScope.onStart() {
        onDeviceLost(::onConnectionLost)
        onEachDeviceReady { device ->
            reduce { copy(device = device.toDiagnosticsDevice(), loadedForConnection = false) }
        }
        intent { repeatOnSubscription { loadWhenNeeded() } }
    }

    fun onRetry() {
        val device = currentDevice ?: return
        launchOnDevice(LoadKey) { load(device.systemName) }
    }

    fun onPulseStep(deltaTenths: Int) {
        intent { reduce { copy(pulseTenths = (pulseTenths + deltaTenths).coerceIn(OutputPulse.MIN, OutputPulse.MAX)) } }
    }

    fun onPulsePreset(tenths: Int) {
        intent { reduce { copy(pulseTenths = tenths.coerceIn(OutputPulse.MIN, OutputPulse.MAX)) } }
    }

    fun onUnlimitedChange(unlimited: Boolean) {
        intent { reduce { copy(unlimited = unlimited) } }
    }

    /** [text] — текущее время, записанное экраном с десятичным разделителем языка. */
    fun onTimeEdit(text: String) {
        intent { if (!currentState.unlimited) reduce { copy(timeInput = TimeInput(text)) } }
    }

    fun onTimeTextChange(text: String) {
        intent { reduce { copy(timeInput = timeInput?.let { TimeInput(text) }) } }
    }

    fun onTimeConfirm() {
        intent {
            val input = currentState.timeInput ?: return@intent
            val tenths = parseTenths(input.text)
            reduce {
                if (tenths ==
                    null
                ) {
                    copy(timeInput = input.copy(error = true))
                } else {
                    copy(pulseTenths = tenths, timeInput = null)
                }
            }
        }
    }

    fun onTimeDismiss() {
        intent { reduce { copy(timeInput = null) } }
    }

    fun onOutput(position: Int) {
        intent {
            val row = currentState.row(position)
            if (row.status == DiagnosticsCommandStatus.SENDING || row.run is OutputRun.Timed) return@intent
            val turnOff = row.run == OutputRun.Unlimited
            val duration = if (turnOff || currentState.unlimited) OutputPulse.UNLIMITED else currentState.pulseTenths
            send(position, duration, turnOff)
        }
    }

    private suspend fun loadWhenNeeded() = subIntent {
        connectedDevice
            .combine(select { loadedForConnection }) { device, loaded -> device?.takeUnless { loaded } }
            .distinctUntilChanged()
            .collectLatest { device -> if (device != null) load(device.systemName) }
    }

    private suspend fun load(deviceName: String) = subIntent {
        if (currentState.content !is OutputsContent.Loaded) reduce { copy(content = OutputsContent.Loading) }
        val response = withContext(dispatchers.io) { repository.outputs() }
        reduce {
            when (response) {
                is Response.Error -> copy(content = OutputsContent.Failed)

                is Response.Success -> {
                    val content = response.value.toContent(deviceName)
                    // Другой блок — прежние импульсы и ошибки к его выходам не относятся.
                    if (content ==
                        this.content
                    ) {
                        copy(content = content)
                    } else {
                        copy(content = content, rows = persistentMapOf())
                    }
                }
            }
        }
        reduce { copy(loadedForConnection = content is OutputsContent.Loaded || content is OutputsContent.Empty) }
    }

    // Отправка, оборванная потерей связи, итога не получит — кнопка возвращается в покой.
    private suspend fun onConnectionLost() = subIntent {
        reduce {
            copy(
                rows = rows.mapValues { (_, row) ->
                    if (row.status ==
                        DiagnosticsCommandStatus.SENDING
                    ) {
                        row.copy(status = DiagnosticsCommandStatus.IDLE)
                    } else {
                        row
                    }
                }.toPersistentMap(),
            )
        }
    }

    private fun send(position: Int, duration: Int, turnOff: Boolean) {
        launchOnDevice(CommandKey(position)) {
            updateRow(position) { copy(status = DiagnosticsCommandStatus.SENDING) }
            val reply = withTimeoutOrNull(COMMAND_TIMEOUT) {
                withContext(dispatchers.io) { repository.pulse(position, duration) }
            }
            when (val status = reply.toStatus()) {
                DiagnosticsCommandStatus.SENT -> when {
                    turnOff -> updateRow(position) { OutputRowState() }

                    duration == OutputPulse.UNLIMITED -> updateRow(position) {
                        OutputRowState(run = OutputRun.Unlimited)
                    }

                    else -> startCountdown(position, duration)
                }

                else -> updateRow(position) { copy(status = status) }
            }
        }
    }

    // Отсчёт ведёт приложение: блок о конце импульса не сообщает. Связь не нужна — выход выключит сам блок.
    private suspend fun startCountdown(position: Int, duration: Int) {
        updateRow(position) { OutputRowState(run = OutputRun.Timed(duration, duration)) }
        launchReplacing(RunKey(position)) {
            var remaining = duration
            while (remaining > 0) {
                delay(TICK)
                remaining--
                val left = remaining
                updateRow(position) {
                    if (run is OutputRun.Timed) {
                        copy(
                            run = if (left >
                                0
                            ) {
                                run.copy(remainingTenths = left)
                            } else {
                                null
                            },
                        )
                    } else {
                        this
                    }
                }
            }
        }
    }

    private suspend fun updateRow(position: Int, transform: OutputRowState.() -> OutputRowState) = subIntent {
        reduce { copy(rows = (rows + (position to row(position).transform())).toPersistentMap()) }
    }

    private fun Response<OutputCommandReply>?.toStatus(): DiagnosticsCommandStatus = when (this) {
        is Response.Success -> when (value) {
            OutputCommandReply.SUPPORTED -> DiagnosticsCommandStatus.SENT
            OutputCommandReply.UNSUPPORTED -> DiagnosticsCommandStatus.UNSUPPORTED
        }

        is Response.Error, null -> DiagnosticsCommandStatus.FAILED
    }

    private data object LoadKey

    private data class CommandKey(val position: Int)

    private data class RunKey(val position: Int)

    private companion object {
        val COMMAND_TIMEOUT = 15.seconds
        val TICK = 100.milliseconds
    }
}

internal fun List<OutputChannel>.toContent(deviceName: String?): OutputsContent = if (isEmpty()) {
    OutputsContent.Empty(deviceName)
} else {
    OutputsContent.Loaded(
        map { channel ->
            OutputItem(
                position = channel.position,
                name = channel.name,
                technical = isTechnicalName(channel.name),
                isWireless = channel.isWireless,
                wires = channel.wires.map { OutputWireItem(it.name, it.colors.toImmutableList(), it.pin) }
                    .toImmutableList(),
                functions = channel.functions?.toImmutableList(),
                timerChannels = channel.timerChannels?.toImmutableList(),
            )
        }.toImmutableList(),
    )
}
