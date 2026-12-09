package ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs

import ru.alarmtrade.specmp.core.common.Response

interface OutputsDiagnosticsRepository {
    /** Выходы подключённого блока; пустой список — у модели нет описания выходов. */
    suspend fun outputs(): Response<List<OutputChannel>>

    suspend fun pulse(position: Int, durationTenths: Int): Response<OutputCommandReply>
}
