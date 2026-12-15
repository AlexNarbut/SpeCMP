package ru.alarmtrade.specmp.feature.device.diagnostics.domain.can

import ru.alarmtrade.specmp.core.common.Response

interface CanDiagnosticsRepository {
    suspend fun send(command: CanCommand): Response<CanCommandReply>
}
