package ru.alarmtrade.specmp.feature.device.interaction.data.repository

import ru.alarmtrade.devices.domain.alarmDevice.commands.DisarmCommand
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.SendControlCommandRequest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.specialist.sdk.toResponseOrUnavailable
import ru.alarmtrade.specmp.feature.device.interaction.data.datasource.ProgramModeDataSource
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DisarmRejectedException
import ru.alarmtrade.specmp.feature.device.interaction.domain.repository.DisarmRepository

internal class SpecialistDisarmRepository(private val dataSource: ProgramModeDataSource) : DisarmRepository {

    override suspend fun disarm(): Response<Unit> {
        val request = SendControlCommandRequest(DisarmCommand())
        return when (val response = dataSource.sendCommand(request).toResponseOrUnavailable()) {
            // Тайм-аут команды SDK отдаёт успехом с isSuccess = false.
            is Response.Success ->
                if (response.value.isSuccess) Response.Success(Unit) else Response.Error(DisarmRejectedException())

            is Response.Error -> response
        }
    }
}
