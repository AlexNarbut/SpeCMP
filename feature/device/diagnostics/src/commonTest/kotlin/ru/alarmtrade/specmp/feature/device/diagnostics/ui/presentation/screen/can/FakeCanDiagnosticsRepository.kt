package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can

import kotlinx.coroutines.CompletableDeferred
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanDiagnosticsRepository

/** Команды копятся в [sent]; ответ — [reply], пока не задан [gate] (тогда ответ ждёт его завершения). */
internal class FakeCanDiagnosticsRepository : CanDiagnosticsRepository {
    val sent = mutableListOf<CanCommand>()
    var reply: Response<CanCommandReply> = Response.Success(CanCommandReply.SUPPORTED)
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun send(command: CanCommand): Response<CanCommandReply> {
        sent += command
        gate?.await()
        return reply
    }
}
