package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.can

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.common.core.response.Response as SdkResponse
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandType
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.SendDiagnosticCommandRequest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.can.CanDiagnosticsDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommandReply

class SpecialistCanDiagnosticsRepositoryTest {

    private val dataSource = FakeCanDiagnosticsDataSource()
    private val repository = SpecialistCanDiagnosticsRepository(dataSource)

    @Test
    fun `sends the CAN code of the command`() = runTest {
        repository.send(CanCommand.OPEN_WINDOWS)

        val command = dataSource.requests.single().command
        assertEquals(DiagnosticCommandType.CAN, command.type)
        assertContentEquals(byteArrayOf(0x06), command.payload())
    }

    @Test
    fun `close windows goes as 0x07`() = runTest {
        repository.send(CanCommand.CLOSE_WINDOWS)

        assertContentEquals(byteArrayOf(0x07), dataSource.requests.single().command.payload())
    }

    @Test
    fun `every command has its own code`() = runTest {
        CanCommand.entries.forEach { repository.send(it) }

        assertEquals(CanCommand.entries.size, dataSource.requests.map { it.command.payload().single() }.toSet().size)
    }

    @Test
    fun `maps supported and unsupported replies`() = runTest {
        dataSource.reply = SdkResponse.Success(DiagnosticCommandResult.SUPPORTED)
        assertEquals(Response.Success(CanCommandReply.SUPPORTED), repository.send(CanCommand.LOCK_DOORS))

        dataSource.reply = SdkResponse.Success(DiagnosticCommandResult.UNSUPPORTED)
        assertEquals(Response.Success(CanCommandReply.UNSUPPORTED), repository.send(CanCommand.LOCK_DOORS))
    }

    @Test
    fun `sdk error and missing interactor are errors`() = runTest {
        dataSource.reply = SdkResponse.Error.Bluetooth(IllegalStateException("timeout"))
        assertIs<Response.Error>(repository.send(CanCommand.LOCK_DOORS))

        dataSource.reply = null
        assertIs<Response.Error>(repository.send(CanCommand.LOCK_DOORS))
    }
}

private class FakeCanDiagnosticsDataSource : CanDiagnosticsDataSource {
    val requests = mutableListOf<SendDiagnosticCommandRequest>()
    var reply: SdkResponse<DiagnosticCommandResult>? = SdkResponse.Success(DiagnosticCommandResult.SUPPORTED)

    override suspend fun send(request: SendDiagnosticCommandRequest): SdkResponse<DiagnosticCommandResult>? {
        requests += request
        return reply
    }
}
