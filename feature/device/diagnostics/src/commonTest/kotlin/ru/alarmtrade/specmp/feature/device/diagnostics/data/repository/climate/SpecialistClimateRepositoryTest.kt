package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.climate

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.common.core.response.Response as SdkResponse
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.ClimateDiagnosticCode
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.ClimateDiagnosticCommand
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.ClimateTemperatureDiagnosticCommand
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.devices.domain.alarmDevice.state.DeviceState
import ru.alarmtrade.devices.domain.alarmDevice.state.status.ClimateAdvanceHeaterStatus
import ru.alarmtrade.devices.domain.alarmDevice.state.status.ClimateInfo
import ru.alarmtrade.devices.domain.alarmDevice.state.status.ClimateParam
import ru.alarmtrade.devices.domain.alarmDevice.state.status.ClimateParamStatus
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateCommand
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateCommandReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateControl
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateFunctionStatus
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.climate.ClimateSnapshot

class SpecialistClimateRepositoryTest {
    private val dataSource = FakeClimateDataSource()
    private val repository = SpecialistClimateRepository(dataSource)

    @Test
    fun `statuses start polling, skip empty snapshots and stop polling at the end`() = runTest {
        val failure = IllegalStateException("timeout")
        dataSource.states = flowOf(
            SdkResponse.Success(DeviceState.Empty),
            SdkResponse.Success(state(ClimateInfo.Undef)),
            SdkResponse.Error.General(failure),
        )

        val values = repository.statuses().toList()

        assertEquals(2, values.size)
        assertIs<ClimateSnapshot>(assertIs<Response.Success<ClimateSnapshot>>(values[0]).value)
        assertSame(failure, assertIs<Response.Error>(values[1]).exception)
        assertEquals(listOf("start", "stop"), dataSource.calls)
    }

    @Test
    fun `maps every climate field of the telemetry`() = runTest {
        val climate = ClimateInfo.Undef.copy(
            seatHeating = ClimateParam.HeaterStatus(ClimateAdvanceHeaterStatus.LEVEL_2),
            seatAeration = ClimateParam.HeaterStatus(ClimateAdvanceHeaterStatus.LEVEL_3),
            glassHeating = ClimateParam.OnlyStatus(ClimateParamStatus.ENABLE),
            steeringWheelHeating = ClimateParam.OnlyStatus(ClimateParamStatus.DISABLE),
            airConditioner = ClimateParam.OnlyStatus(ClimateParamStatus.ENABLE),
            climate = ClimateParam.StatusWithIntValue(ClimateParamStatus.ENABLE, -5),
            defroster = ClimateParam.OnlyStatus(ClimateParamStatus.ENABLE),
            hvBatHeating = ClimateParam.OnlyStatus(ClimateParamStatus.DISABLE),
        )
        dataSource.states = flowOf(SdkResponse.Success(state(climate)))

        val statuses = assertIs<Response.Success<ClimateSnapshot>>(repository.statuses().first()).value.statuses

        assertEquals(
            mapOf(
                ClimateFunction.SEAT_HEATING to ClimateFunctionStatus.Level(2),
                ClimateFunction.SEAT_AERATION to ClimateFunctionStatus.Level(3),
                ClimateFunction.STEERING_HEATING to ClimateFunctionStatus.Switch(false),
                ClimateFunction.GLASS_HEATING to ClimateFunctionStatus.Switch(true),
                ClimateFunction.DEFROSTER to ClimateFunctionStatus.Switch(true),
                ClimateFunction.CLIMATE to ClimateFunctionStatus.Climate(on = true, temperature = -5),
                ClimateFunction.AIR_CONDITIONER to ClimateFunctionStatus.Switch(true),
                ClimateFunction.HV_BAT_HEATING to ClimateFunctionStatus.Switch(false),
            ),
            statuses.toMap(),
        )
        assertEquals(ClimateFunction.entries.filter { it.hasStatus }.toSet(), statuses.keys)
    }

    @Test
    fun `cancelled collection stops polling`() = runTest {
        dataSource.states =
            flowOf(SdkResponse.Success(state(ClimateInfo.Undef)), SdkResponse.Success(state(ClimateInfo.Undef)))

        repository.statuses().first()

        assertEquals(listOf("start", "stop"), dataSource.calls)
    }

    @Test
    fun `failed start does not poll`() = runTest {
        val failure = IllegalStateException("no link")
        dataSource.start = SdkResponse.Error.General(failure)

        assertSame(failure, assertIs<Response.Error>(repository.statuses().toList().single()).exception)
        assertEquals(listOf("start"), dataSource.calls)

        dataSource.start = null
        assertIs<Response.Error>(repository.statuses().toList().single())
    }

    @Test
    fun `broken telemetry ends with an error and stops polling`() = runTest {
        val failure = IllegalStateException("parse")
        dataSource.states = flow { throw failure }

        assertSame(failure, assertIs<Response.Error>(repository.statuses().toList().single()).exception)
        assertEquals(listOf("start", "stop"), dataSource.calls)
    }

    @Test
    fun `commands map to the legacy codes and replies to supported or unsupported`() = runTest {
        dataSource.reply = SdkResponse.Success(DiagnosticCommandResult.SUPPORTED)
        val sent = ClimateFunction.entries.flatMap { function ->
            function.actions.map { action ->
                val reply = repository.send(ClimateCommand.Switch(ClimateControl(function, action)))
                assertEquals(Response.Success(ClimateCommandReply.SUPPORTED), reply)
                assertIs<ClimateDiagnosticCommand>(dataSource.commands.last()).code
            }
        }
        assertEquals(
            ClimateDiagnosticCode.entries - setOf(
                ClimateDiagnosticCode.NONE,
                ClimateDiagnosticCode.SET_CLIMATE,
                ClimateDiagnosticCode.ALL,
            ),
            sent.sortedBy { it.code },
        )

        dataSource.reply = SdkResponse.Success(DiagnosticCommandResult.UNSUPPORTED)
        assertEquals(
            Response.Success(ClimateCommandReply.UNSUPPORTED),
            repository.send(ClimateCommand.SetTemperature(-128)),
        )
        assertEquals(ClimateTemperatureDiagnosticCommand(-128), dataSource.commands.last())
    }

    @Test
    fun `action of another function is not sent`() = runTest {
        val wrong = ClimateCommand.Switch(ClimateControl(ClimateFunction.COMFORT, ClimateAction.ON))

        assertIs<Response.Error>(repository.send(wrong))
        assertTrue(dataSource.commands.isEmpty())
    }

    @Test
    fun `no answer is an error`() = runTest {
        dataSource.reply = null
        assertIs<Response.Error>(repository.send(ClimateCommand.SetTemperature(20)))
    }

    private fun state(climate: ClimateInfo): DeviceState {
        val base = DeviceState.getDefault(DEVICE_ID).copy(isValid = true)
        return base.copy(carState = base.carState.copy(climateInfo = climate))
    }

    private companion object {
        const val DEVICE_ID = 77L
    }
}
