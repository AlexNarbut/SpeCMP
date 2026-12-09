package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.heater

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.commands.ClearHeaterErrorsCommand
import ru.alarmtrade.devices.domain.alarmDevice.commands.ControlCommandResponse
import ru.alarmtrade.devices.domain.alarmDevice.commands.TurnOffHeaterCommand
import ru.alarmtrade.devices.domain.alarmDevice.commands.TurnOnHeaterCommand
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.HeaterState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.HeaterType as SdkHeaterType
import ru.alarmtrade.devices.domain.alarmDevice.state.status.ServiceZoneStatus
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterPhase
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.heater.HeaterType

class SpecialistHeaterRepositoryTest {
    private val dataSource = FakeHeaterDataSource()
    private val repository = SpecialistHeaterRepository(dataSource)

    private fun snapshot(heater: HeaterState): DeviceState {
        val base = DeviceState.getDefault(77).copy(isValid = true)
        return base.copy(carState = base.carState.copy(heaterState = heater))
    }

    private val burning = HeaterState(
        heaterType = SdkHeaterType.EBERRSPACHER,
        heaterStatus = ServiceZoneStatus.ON,
        temp = 64,
        voltage = 12.4f,
        flame = true,
        power = 60,
        errors = listOf(12, 34),
    )

    @Test
    fun `statuses start polling, skip empty snapshots, map the heater and stop polling at the end`() = runTest {
        val failure = IllegalStateException("timeout")
        dataSource.states = flowOf(
            SpecialistResponse.Success(DeviceState.Empty),
            SpecialistResponse.Success(snapshot(burning)),
            SpecialistResponse.Error.General(failure),
        )

        val values = repository.statuses().toList()

        assertEquals(2, values.size)
        assertEquals(
            HeaterStatus(HeaterType.EBERSPACHER, HeaterPhase.FLAME, 64, 12.4f, 60, listOf(12, 34)),
            assertIs<Response.Success<HeaterStatus>>(values[0]).value,
        )
        assertSame(failure, assertIs<Response.Error>(values[1]).exception)
        assertEquals(listOf("start", "stop"), dataSource.calls)
    }

    @Test
    fun `invalid snapshot is skipped`() = runTest {
        dataSource.states = flowOf(
            SpecialistResponse.Success(snapshot(burning).copy(isValid = false)),
            SpecialistResponse.Success(snapshot(HeaterState.Undef)),
        )

        val status = assertIs<Response.Success<HeaterStatus>>(repository.statuses().toList().single()).value
        assertEquals(HeaterPhase.OFF, status.phase)
        assertEquals(HeaterType.UNKNOWN, status.type)
    }

    @Test
    fun `heater on without flame is ignition`() = runTest {
        dataSource.states = flowOf(SpecialistResponse.Success(snapshot(burning.copy(flame = false))))
        val status = assertIs<Response.Success<HeaterStatus>>(repository.statuses().first()).value
        assertEquals(HeaterPhase.IGNITION, status.phase)
    }

    @Test
    fun `cancelled collection stops polling`() = runTest {
        dataSource.states = flowOf(
            SpecialistResponse.Success(snapshot(burning)),
            SpecialistResponse.Success(snapshot(burning)),
        )

        repository.statuses().first()

        assertEquals(listOf("start", "stop"), dataSource.calls)
    }

    @Test
    fun `failed start does not poll`() = runTest {
        val failure = IllegalStateException("no link")
        dataSource.start = SpecialistResponse.Error.General(failure)

        assertSame(failure, assertIs<Response.Error>(repository.statuses().toList().single()).exception)
        assertEquals(listOf("start"), dataSource.calls)
    }

    @Test
    fun `broken telemetry ends with an error and stops polling`() = runTest {
        dataSource.states = flow { throw IllegalStateException("parse") }

        assertIs<Response.Error>(repository.statuses().toList().single())
        assertEquals(listOf("start", "stop"), dataSource.calls)
    }

    @Test
    fun `commands go to the unit as heater on, off and clear errors`() = runTest {
        dataSource.reply = SpecialistResponse.Success(ControlCommandResponse(1, TurnOnHeaterCommand()))

        repository.send(HeaterCommand.START)
        repository.send(HeaterCommand.STOP)
        repository.send(HeaterCommand.CLEAR_ERRORS)

        val sent = dataSource.commands.map { it.command }
        assertIs<TurnOnHeaterCommand>(sent[0])
        assertIs<TurnOffHeaterCommand>(sent[1])
        assertIs<ClearHeaterErrorsCommand>(sent[2])
    }

    @Test
    fun `reply maps to accepted or rejected, no interactor is an error`() = runTest {
        dataSource.reply =
            SpecialistResponse.Success(ControlCommandResponse(1, TurnOnHeaterCommand(), isSuccess = true))
        assertEquals(Response.Success(HeaterCommandReply.ACCEPTED), repository.send(HeaterCommand.START))

        dataSource.reply =
            SpecialistResponse.Success(ControlCommandResponse(1, TurnOnHeaterCommand(), isSuccess = false))
        assertEquals(Response.Success(HeaterCommandReply.REJECTED), repository.send(HeaterCommand.START))

        dataSource.reply = null
        assertIs<Response.Error>(repository.send(HeaterCommand.START))
    }
}
