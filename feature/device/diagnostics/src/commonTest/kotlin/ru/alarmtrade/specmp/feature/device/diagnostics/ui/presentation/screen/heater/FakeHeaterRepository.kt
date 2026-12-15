package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterPhase
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterType

internal class FakeHeaterRepository : HeaterRepository {
    var active = 0
    val sent = mutableListOf<HeaterCommand>()
    var reply: Response<HeaterCommandReply> = Response.Success(HeaterCommandReply.ACCEPTED)
    private var channel = Channel<Response<HeaterStatus>>(Channel.UNLIMITED)

    override fun statuses(): Flow<Response<HeaterStatus>> {
        channel = Channel(Channel.UNLIMITED)
        return channel.receiveAsFlow()
            .onStart { active++ }
            .onCompletion { active-- }
    }

    fun emit(status: HeaterStatus) {
        channel.trySend(Response.Success(status))
    }

    fun fail() {
        channel.trySend(Response.Error(IllegalStateException("timeout")))
    }

    override suspend fun send(command: HeaterCommand): Response<HeaterCommandReply> {
        sent += command
        return reply
    }
}

internal fun heater(phase: HeaterPhase = HeaterPhase.OFF, errors: List<Int> = emptyList()) = HeaterStatus(
    type = HeaterType.WEBASTO,
    phase = phase,
    temperature = if (phase == HeaterPhase.OFF) 0 else 64,
    voltage = 12.4f,
    powerPercent = if (phase == HeaterPhase.FLAME) 60 else 0,
    errors = errors,
)
