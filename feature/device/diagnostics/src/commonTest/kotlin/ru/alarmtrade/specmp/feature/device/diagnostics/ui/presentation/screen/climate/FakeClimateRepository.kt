package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate

import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunctionStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateSnapshot

/** Снимки шлёт тест ([emit]); команды отвечают [reply] (или ждут [gate]), запросы копятся в [sent]. */
internal class FakeClimateRepository : ClimateRepository {
    var subscriptions = 0
    var active = 0
    val sent = mutableListOf<ClimateCommand>()
    var reply: Response<ClimateCommandReply> = Response.Success(ClimateCommandReply.SUPPORTED)
    var gate: CompletableDeferred<Unit>? = null
    private var channel = Channel<Response<ClimateSnapshot>>(Channel.UNLIMITED)

    override fun statuses(): Flow<Response<ClimateSnapshot>> {
        subscriptions++
        channel = Channel(Channel.UNLIMITED)
        return channel.receiveAsFlow()
            .onStart { active++ }
            .onCompletion { active-- }
    }

    fun emit(snapshot: ClimateSnapshot) {
        channel.trySend(Response.Success(snapshot))
    }

    override suspend fun send(command: ClimateCommand): Response<ClimateCommandReply> {
        sent += command
        gate?.await()
        return reply
    }
}

internal fun snapshot(
    seatHeating: Int = 0,
    steering: Boolean = false,
    climateOn: Boolean = true,
    temperature: Int = 22,
): ClimateSnapshot = ClimateSnapshot(
    persistentMapOf(
        ClimateFunction.SEAT_HEATING to ClimateFunctionStatus.Level(seatHeating),
        ClimateFunction.SEAT_AERATION to ClimateFunctionStatus.Level(0),
        ClimateFunction.STEERING_HEATING to ClimateFunctionStatus.Switch(steering),
        ClimateFunction.GLASS_HEATING to ClimateFunctionStatus.Switch(false),
        ClimateFunction.DEFROSTER to ClimateFunctionStatus.Switch(false),
        ClimateFunction.CLIMATE to ClimateFunctionStatus.Climate(climateOn, temperature),
        ClimateFunction.AIR_CONDITIONER to ClimateFunctionStatus.Switch(true),
        ClimateFunction.HV_BAT_HEATING to ClimateFunctionStatus.Switch(false),
    ),
)
