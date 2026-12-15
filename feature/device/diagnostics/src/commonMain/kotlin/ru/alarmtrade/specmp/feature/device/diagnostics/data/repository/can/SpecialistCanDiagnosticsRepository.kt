package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.can

import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.SendDiagnosticCommandRequest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.specialist.sdk.toResponseOrUnavailable
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.can.CanDiagnosticsDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.can.toCanReply
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.can.toSdk
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.can.CanDiagnosticsRepository

internal class SpecialistCanDiagnosticsRepository(private val dataSource: CanDiagnosticsDataSource) :
    CanDiagnosticsRepository {
    override suspend fun send(command: CanCommand): Response<CanCommandReply> =
        dataSource.send(SendDiagnosticCommandRequest(command.toSdk())).toResponseOrUnavailable().map { it.toCanReply() }
}
