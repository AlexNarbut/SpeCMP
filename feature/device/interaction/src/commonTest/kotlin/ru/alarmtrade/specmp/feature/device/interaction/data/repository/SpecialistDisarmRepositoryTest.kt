package ru.alarmtrade.specmp.feature.device.interaction.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.commands.ControlCommandResponse
import ru.alarmtrade.devices.domain.alarmDevice.commands.DisarmCommand
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DisarmRejectedException

class SpecialistDisarmRepositoryTest {
    private val dataSource = FakeProgramModeDataSource()
    private val repository = SpecialistDisarmRepository(dataSource)

    @Test
    fun `a confirmed disarm command succeeds`() = runTest {
        dataSource.command = SpecialistResponse.Success(reply(isSuccess = true))

        assertEquals(Response.Success(Unit), repository.disarm())
        assertIs<DisarmCommand>(dataSource.commands.single().command)
    }

    @Test
    fun `a command the unit did not confirm is an error`() = runTest {
        dataSource.command = SpecialistResponse.Success(reply(isSuccess = false))

        assertIs<DisarmRejectedException>(assertIs<Response.Error>(repository.disarm()).exception)
    }

    @Test
    fun `an SDK failure and an unavailable interactor are errors`() = runTest {
        val failure = IllegalStateException("no answer")
        dataSource.command = SpecialistResponse.Error.General(failure)
        assertSame(failure, assertIs<Response.Error>(repository.disarm()).exception)

        dataSource.command = null
        assertIs<Response.Error>(repository.disarm())
    }

    private fun reply(isSuccess: Boolean) =
        ControlCommandResponse(replyId = 1, deviceCommand = DisarmCommand(), isSuccess = isSuccess)
}
