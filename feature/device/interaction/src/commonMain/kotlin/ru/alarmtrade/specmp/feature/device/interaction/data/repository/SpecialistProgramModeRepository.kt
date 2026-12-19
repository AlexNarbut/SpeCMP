package ru.alarmtrade.specmp.feature.device.interaction.data.repository

import ru.alarmtrade.devices.domain.alarmDevice.commands.SetProgramModeResponse
import ru.alarmtrade.specialist.domain.errors.IncorrectServicePinException
import ru.alarmtrade.specialist.domain.errors.SetProgramModeException
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.specialist.sdk.toResponseOrUnavailable
import ru.alarmtrade.specmp.feature.device.interaction.data.datasource.ProgramModeDataSource
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ProgramModeResult
import ru.alarmtrade.specmp.feature.device.interaction.domain.repository.ProgramModeRepository

internal class SpecialistProgramModeRepository(private val dataSource: ProgramModeDataSource) : ProgramModeRepository {

    // SDK отдаёт отказ PIN и молчание блока как Success: ошибкой их делает только ExecuteInProgrammingMode.
    override suspend fun enter(): Response<ProgramModeResult> =
        when (val response = dataSource.setProgramMode().toResponseOrUnavailable()) {
            is Response.Success -> when (response.value) {
                SetProgramModeResponse.SUCCESS -> Response.Success(ProgramModeResult.ENTERED)
                SetProgramModeResponse.PIN_IS_NOT_CORRECT -> Response.Success(ProgramModeResult.WRONG_PIN)
                SetProgramModeResponse.ERROR -> Response.Error(SetProgramModeException())
            }

            is Response.Error ->
                if (response.exception is IncorrectServicePinException) {
                    Response.Success(ProgramModeResult.WRONG_PIN)
                } else {
                    response
                }
        }

    override suspend fun exit(): Response<Unit> = dataSource.exitProgramMode().toResponseOrUnavailable()
}
