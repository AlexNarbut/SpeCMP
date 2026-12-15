package ru.alarmtrade.specmp.feature.device.interaction.data.repository

import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.commands.ControlCommandResponse
import ru.alarmtrade.devices.domain.alarmDevice.commands.SetProgramModeResponse
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.SendControlCommandRequest
import ru.alarmtrade.specmp.feature.device.interaction.data.datasource.ProgramModeDataSource

internal class FakeProgramModeDataSource : ProgramModeDataSource {
    var enter: SpecialistResponse<SetProgramModeResponse>? = SpecialistResponse.Success(SetProgramModeResponse.SUCCESS)
    var exit: SpecialistResponse<Unit>? = SpecialistResponse.Success(Unit)
    var command: SpecialistResponse<ControlCommandResponse>? = null
    val commands = mutableListOf<SendControlCommandRequest>()

    override suspend fun setProgramMode(): SpecialistResponse<SetProgramModeResponse>? = enter

    override suspend fun exitProgramMode(): SpecialistResponse<Unit>? = exit

    override suspend fun sendCommand(request: SendControlCommandRequest): SpecialistResponse<ControlCommandResponse>? {
        commands += request
        return command
    }
}
