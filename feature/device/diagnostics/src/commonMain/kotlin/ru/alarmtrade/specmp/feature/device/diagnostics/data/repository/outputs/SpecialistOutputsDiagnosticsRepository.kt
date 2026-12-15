package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.outputs

import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.OutputDiagnosticCommand
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.specialist.sdk.toResponseOrUnavailable
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.outputs.OutputsDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.outputs.toDomain
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.outputs.toOutputReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputChannel
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.outputs.OutputsDiagnosticsRepository

internal class SpecialistOutputsDiagnosticsRepository(private val dataSource: OutputsDataSource) :
    OutputsDiagnosticsRepository {

    override suspend fun outputs(): Response<List<OutputChannel>> =
        dataSource.outputs().toResponseOrUnavailable().map { outputs -> outputs.map { it.toDomain() } }

    override suspend fun pulse(position: Int, durationTenths: Int): Response<OutputCommandReply> {
        val command = safeRun { OutputDiagnosticCommand(position, durationTenths) }
        if (command is Response.Error) return command
        return dataSource.send((command as Response.Success).value).toResponseOrUnavailable().map { it.toOutputReply() }
    }
}
