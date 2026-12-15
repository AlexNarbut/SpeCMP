package ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs

import kotlinx.coroutines.CompletableDeferred
import ru.alarmtrade.specmp.core.common.Response

internal class FakeOutputsDiagnosticsRepository(
    var outputs: Response<List<OutputChannel>> = Response.Success(testOutputs),
) : OutputsDiagnosticsRepository {
    var reply: Response<OutputCommandReply> = Response.Success(OutputCommandReply.SUPPORTED)

    /** Не null — команда ждёт, пока тест его не завершит. */
    var gate: CompletableDeferred<Unit>? = null
    val pulses = mutableListOf<Pair<Int, Int>>()
    var loads = 0
        private set

    override suspend fun outputs(): Response<List<OutputChannel>> {
        loads++
        return outputs
    }

    override suspend fun pulse(position: Int, durationTenths: Int): Response<OutputCommandReply> {
        pulses += position to durationTenths
        gate?.await()
        return reply
    }
}

internal val testOutputs = listOf(
    OutputChannel(0, "CH1", isWireless = false, wires = listOf(OutputWire("Серый", listOf(0xFF666666.toInt()), 5))),
    OutputChannel(
        5,
        "Замок капота",
        isWireless = false,
        wires = listOf(OutputWire("RMD разъем, Красно/черный", listOf(0xFFFF0000.toInt(), 0xFF000000.toInt()), 2)),
    ),
    OutputChannel(11, "R1", isWireless = true, wires = listOf(OutputWire("R1", emptyList(), null))),
)
