package ru.alarmtrade.specmp.feature.device.interaction.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.commands.SetProgramModeResponse
import ru.alarmtrade.devices.domain.errors.IncorrectServicePinException
import ru.alarmtrade.devices.domain.errors.ProgramModeBlockedException
import ru.alarmtrade.devices.domain.errors.ProgramModeBlocker as SdkProgramModeBlocker
import ru.alarmtrade.devices.domain.errors.SetProgramModeException
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlocker
import ru.alarmtrade.specmp.core.common.device.programModeBlockers
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ProgramModeResult

class SpecialistProgramModeRepositoryTest {
    private val dataSource = FakeProgramModeDataSource()
    private val repository = SpecialistProgramModeRepository(dataSource)

    @Test
    fun `entering program mode succeeds or reports a wrong pin as an outcome`() = runTest {
        assertEquals(Response.Success(ProgramModeResult.ENTERED), repository.enter())

        dataSource.enter = SpecialistResponse.Error.General(IncorrectServicePinException())
        assertEquals(Response.Success(ProgramModeResult.WRONG_PIN), repository.enter())
    }

    @Test
    fun `a pin rejected by the unit is a wrong pin outcome, not an entry`() = runTest {
        dataSource.enter = SpecialistResponse.Success(SetProgramModeResponse.PIN_IS_NOT_CORRECT)

        assertEquals(Response.Success(ProgramModeResult.WRONG_PIN), repository.enter())
    }

    @Test
    fun `no answer from the unit to the entry command is an error`() = runTest {
        dataSource.enter = SpecialistResponse.Success(SetProgramModeResponse.ERROR)

        assertIs<SetProgramModeException>(assertIs<Response.Error>(repository.enter()).exception)
    }

    @Test
    fun `a unit state that blocks program mode is an error with the blockers`() = runTest {
        val blocked = ProgramModeBlockedException(setOf(SdkProgramModeBlocker.ARMED, SdkProgramModeBlocker.IGNITION_ON))
        dataSource.enter = SpecialistResponse.Error.Bluetooth(blocked)

        val error = assertIs<Response.Error>(repository.enter())

        assertEquals(
            setOf(ProgramModeBlocker.ARMED, ProgramModeBlocker.IGNITION_ON),
            error.exception.programModeBlockers,
        )
    }

    @Test
    fun `other failures stay errors`() = runTest {
        val failure = IllegalStateException("no answer")
        dataSource.enter = SpecialistResponse.Error.General(failure)
        assertSame(failure, assertIs<Response.Error>(repository.enter()).exception)

        dataSource.exit = SpecialistResponse.Error.General(failure)
        assertSame(failure, assertIs<Response.Error>(repository.exit()).exception)
    }

    @Test
    fun `unavailable interactor is an error`() = runTest {
        dataSource.enter = null
        dataSource.exit = null

        assertIs<Response.Error>(repository.enter())
        assertIs<Response.Error>(repository.exit())
    }
}
