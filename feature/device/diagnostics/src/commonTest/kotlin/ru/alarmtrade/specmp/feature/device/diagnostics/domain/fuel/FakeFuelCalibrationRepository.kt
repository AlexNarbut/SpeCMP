package ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel

import kotlinx.coroutines.CompletableDeferred
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.service.fuel.FuelCalibrationSessionController

internal val testFuelLevels = listOf(0, 10, 20, 25, 30, 40, 50, 60, 70, 75, 80, 90, 100)
    .mapIndexed { index, percent -> FuelLevel(index, percent) }

internal class FakeFuelCalibrationRepository : FuelCalibrationRepository {
    val calls = mutableListOf<String>()
    var readiness: Response<FuelCalibrationReadiness> = Response.Success(FuelCalibrationReadiness.READY)
    var reply: Response<FuelCalibrationReply> = Response.Success(FuelCalibrationReply.ACCEPTED)
    var reset: Response<Unit> = Response.Success(Unit)

    /** Не null — ответ блока задерживается до `complete()`. */
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun prepare(): Response<FuelCalibrationReadiness> {
        calls += "prepare"
        gate?.await()
        return readiness
    }

    override suspend fun calibrate(action: FuelCalibrationAction, level: FuelLevel): Response<FuelCalibrationReply> {
        calls += "calibrate:$action:${level.index}"
        gate?.await()
        return reply
    }

    override suspend fun resetProgrammingLevels(): Response<Unit> {
        calls += "reset"
        return reset
    }
}

internal class FakeFuelCalibrationSessionController : FuelCalibrationSessionController {
    var finished = 0

    override fun finish() {
        finished++
    }
}
