package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.outputs

import ru.alarmtrade.common.core.response.Response as SdkResponse
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.OutputDiagnosticCommand
import ru.alarmtrade.specialist.domain.alarmDevice.diagnostics.DiagnosticOutput
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.outputs.OutputsDataSource

internal class FakeOutputsDataSource : OutputsDataSource {
    var outputs: SdkResponse<List<DiagnosticOutput>>? = SdkResponse.Success(emptyList())
    var reply: SdkResponse<DiagnosticCommandResult>? = SdkResponse.Success(DiagnosticCommandResult.SUPPORTED)
    val commands = mutableListOf<OutputDiagnosticCommand>()

    override suspend fun outputs(): SdkResponse<List<DiagnosticOutput>>? = outputs

    override suspend fun send(command: OutputDiagnosticCommand): SdkResponse<DiagnosticCommandResult>? {
        commands += command
        return reply
    }
}
