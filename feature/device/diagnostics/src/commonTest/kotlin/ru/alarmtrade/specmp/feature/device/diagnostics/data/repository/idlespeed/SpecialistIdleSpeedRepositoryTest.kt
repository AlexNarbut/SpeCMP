package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.idlespeed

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
import ru.alarmtrade.devices.domain.alarmDevice.commands.CalibrateIdleSpeedCommand
import ru.alarmtrade.devices.domain.alarmDevice.commands.ControlCommandResponse
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.idlespeed.IdleSpeedSaveResult

class SpecialistIdleSpeedRepositoryTest {
    private val dataSource = FakeIdleSpeedDataSource()
    private val repository = SpecialistIdleSpeedRepository(dataSource)

    @Test
    fun `rpm starts polling once a second, skips empty snapshots and stops polling at the end`() = runTest {
        val failure = IllegalStateException("timeout")
        dataSource.states = flowOf(
            SpecialistResponse.Success(DeviceState.Empty),
            SpecialistResponse.Success(snapshot(rpm = 780)),
            SpecialistResponse.Error.General(failure),
        )

        val values = repository.rpm().toList()

        assertEquals(Response.Success(780), values[0])
        assertSame(failure, assertIs<Response.Error>(values[1]).exception)
        assertEquals(2, values.size)
        assertEquals(listOf("start:1000", "stop"), dataSource.calls)
    }

    @Test
    fun `missing rpm reads as zero`() = runTest {
        dataSource.states = flowOf(SpecialistResponse.Success(snapshot(rpm = -1)))

        assertEquals(Response.Success(0), repository.rpm().first())
    }

    @Test
    fun `cancelled collection stops polling`() = runTest {
        dataSource.states = flowOf(
            SpecialistResponse.Success(snapshot(rpm = 800)),
            SpecialistResponse.Success(snapshot(rpm = 810)),
        )

        repository.rpm().first()

        assertEquals(listOf("start:1000", "stop"), dataSource.calls)
    }

    @Test
    fun `failed start does not poll`() = runTest {
        val failure = IllegalStateException("no link")
        dataSource.start = SpecialistResponse.Error.General(failure)

        assertSame(failure, assertIs<Response.Error>(repository.rpm().toList().single()).exception)
        assertEquals(listOf("start:1000"), dataSource.calls)

        dataSource.start = null
        assertIs<Response.Error>(repository.rpm().toList().single())
    }

    @Test
    fun `broken telemetry ends with an error and stops polling`() = runTest {
        dataSource.states = flow { throw IllegalStateException("parse") }

        assertIs<Response.Error>(repository.rpm().toList().single())
        assertEquals(listOf("start:1000", "stop"), dataSource.calls)
    }

    @Test
    fun `save maps the unit reply`() = runTest {
        dataSource.reply = SpecialistResponse.Success(reply(isSuccess = true))
        assertEquals(Response.Success(IdleSpeedSaveResult.SAVED), repository.saveIdleSpeed())

        dataSource.reply = SpecialistResponse.Success(reply(isSuccess = false))
        assertEquals(Response.Success(IdleSpeedSaveResult.REJECTED), repository.saveIdleSpeed())

        dataSource.reply = null
        assertIs<Response.Error>(repository.saveIdleSpeed())
    }

    private fun snapshot(rpm: Int): DeviceState {
        val base = DeviceState.getDefault(DEVICE_ID).copy(isValid = true)
        return base.copy(carState = base.carState.copy(engineState = base.carState.engineState.copy(rpm = rpm)))
    }

    private fun reply(isSuccess: Boolean) = ControlCommandResponse(0, CalibrateIdleSpeedCommand(), isSuccess)

    private companion object {
        const val DEVICE_ID = 77L
    }
}
