package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.outputs

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.common.core.response.Response as SdkResponse
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.OutputDiagnosticCommand
import ru.alarmtrade.specialist.domain.alarmDevice.diagnostics.DiagnosticOutput
import ru.alarmtrade.specialist.domain.alarmDevice.diagnostics.DiagnosticOutputWire
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputChannel
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputWire

class SpecialistOutputsDiagnosticsRepositoryTest {
    private val dataSource = FakeOutputsDataSource()
    private val repository = SpecialistOutputsDiagnosticsRepository(dataSource)

    @Test
    fun `maps outputs with wires, colors and pins`() = runTest {
        val orange = 0xFFF28C28.toInt()
        dataSource.outputs = SdkResponse.Success(
            listOf(
                DiagnosticOutput(0, "CH1", false, listOf(DiagnosticOutputWire("XP6, Оранжевый", listOf(orange), 5))),
                DiagnosticOutput(11, "R1", true, emptyList()),
            ),
        )

        val result = assertIs<Response.Success<List<OutputChannel>>>(repository.outputs()).value

        assertEquals(
            listOf(
                OutputChannel(0, "CH1", false, listOf(OutputWire("XP6, Оранжевый", listOf(orange), 5))),
                OutputChannel(11, "R1", true, emptyList()),
            ),
            result,
        )
    }

    @Test
    fun `assigned functions are passed as is - list, empty, absent`() = runTest {
        dataSource.outputs = SdkResponse.Success(
            listOf(
                DiagnosticOutput(0, "CH1", false, emptyList(), functions = listOf("Сирена", "Выход Бипер")),
                DiagnosticOutput(1, "CH2", false, emptyList(), functions = emptyList()),
                DiagnosticOutput(11, "R1", true, emptyList()),
            ),
        )

        val result = assertIs<Response.Success<List<OutputChannel>>>(repository.outputs()).value

        assertEquals(listOf(listOf("Сирена", "Выход Бипер"), emptyList(), null), result.map { it.functions })
    }

    @Test
    fun `timer channels are passed as is - list, empty, absent`() = runTest {
        dataSource.outputs = SdkResponse.Success(
            listOf(
                DiagnosticOutput(0, "CH1", false, emptyList(), timerChannels = listOf(1, 3)),
                DiagnosticOutput(1, "CH2", false, emptyList(), timerChannels = emptyList()),
                DiagnosticOutput(11, "R1", true, emptyList()),
            ),
        )

        val result = assertIs<Response.Success<List<OutputChannel>>>(repository.outputs()).value

        assertEquals(listOf(listOf(1, 3), emptyList(), null), result.map { it.timerChannels })
    }

    @Test
    fun `missing interactor is an error`() = runTest {
        dataSource.outputs = null

        assertIs<Response.Error>(repository.outputs())
    }

    @Test
    fun `pulse sends position and duration and maps the reply`() = runTest {
        dataSource.reply = SdkResponse.Success(DiagnosticCommandResult.UNSUPPORTED)

        val reply = repository.pulse(position = 5, durationTenths = 8)

        assertEquals(OutputCommandReply.UNSUPPORTED, assertIs<Response.Success<OutputCommandReply>>(reply).value)
        assertEquals(listOf(OutputDiagnosticCommand(5, 8)), dataSource.commands)
    }

    @Test
    fun `out of range duration is an error without sending`() = runTest {
        assertIs<Response.Error>(repository.pulse(position = 5, durationTenths = 201))
        assertTrue(dataSource.commands.isEmpty())
    }
}
