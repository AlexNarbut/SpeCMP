package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.fuel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.common.core.response.Response as SdkResponse
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.DiagnosticCommandResult
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.FuelCalibrationAction as SdkAction
import ru.alarmtrade.devices.domain.alarmDevice.diagnostics.FuelCalibrationReadiness as SdkReadiness
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.CalibrateFuelRequest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.fuel.FuelCalibrationDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.fuel.fuelLevels
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationReadiness
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelLevel

class SpecialistFuelCalibrationRepositoryTest {

    private class FakeDataSource : FuelCalibrationDataSource {
        var available = true
        var readiness: SdkResponse<SdkReadiness> = SdkResponse.Success(SdkReadiness.READY)
        var result: SdkResponse<DiagnosticCommandResult> = SdkResponse.Success(DiagnosticCommandResult.SUPPORTED)
        val requests = mutableListOf<CalibrateFuelRequest>()

        override suspend fun prepare() = readiness.takeIf { available }

        override suspend fun calibrate(request: CalibrateFuelRequest): SdkResponse<DiagnosticCommandResult>? {
            requests += request
            return result.takeIf { available }
        }

        override suspend fun resetProgrammingLevels(): SdkResponse<Unit>? = SdkResponse.Success(Unit).takeIf {
            available
        }
    }

    private val dataSource = FakeDataSource()
    private val repository = SpecialistFuelCalibrationRepository(dataSource)

    @Test
    fun `levels come from the sdk - thirteen, block index by order`() {
        assertEquals(
            listOf(0, 10, 20, 25, 30, 40, 50, 60, 70, 75, 80, 90, 100),
            fuelLevels().map { it.percent },
        )
        assertEquals((0..12).toList(), fuelLevels().map { it.index })
    }

    @Test
    fun `readiness maps one to one`() = runTest {
        val expected = mapOf(
            SdkReadiness.READY to FuelCalibrationReadiness.READY,
            SdkReadiness.PROGRAM_MODE_EXITED to FuelCalibrationReadiness.PROGRAM_MODE_EXITED,
            SdkReadiness.ENGINE_NOT_STARTED to FuelCalibrationReadiness.ENGINE_NOT_STARTED,
        )
        expected.forEach { (sdk, domain) ->
            dataSource.readiness = SdkResponse.Success(sdk)
            assertEquals(domain, assertIs<Response.Success<FuelCalibrationReadiness>>(repository.prepare()).value)
        }
    }

    @Test
    fun `calibrate sends action and level index`() = runTest {
        repository.calibrate(FuelCalibrationAction.ADD, FuelLevel(index = 9, percent = 75))
        repository.calibrate(FuelCalibrationAction.DELETE, FuelLevel(index = 0, percent = 0))

        assertEquals(
            listOf(CalibrateFuelRequest(SdkAction.ADD, 9), CalibrateFuelRequest(SdkAction.DELETE, 0)),
            dataSource.requests,
        )
    }

    @Test
    fun `block answers map to reply`() = runTest {
        val level = FuelLevel(index = 6, percent = 50)
        assertEquals(
            FuelCalibrationReply.ACCEPTED,
            assertIs<Response.Success<FuelCalibrationReply>>(
                repository.calibrate(FuelCalibrationAction.ADD, level),
            ).value,
        )
        dataSource.result = SdkResponse.Success(DiagnosticCommandResult.UNSUPPORTED)
        assertEquals(
            FuelCalibrationReply.UNSUPPORTED,
            assertIs<Response.Success<FuelCalibrationReply>>(
                repository.calibrate(FuelCalibrationAction.ADD, level),
            ).value,
        )
    }

    @Test
    fun `sdk error and missing interactor are errors`() = runTest {
        dataSource.readiness = SdkResponse.Error.General(IllegalStateException("no telemetry"))
        assertIs<Response.Error>(repository.prepare())

        dataSource.available = false
        assertIs<Response.Error>(repository.prepare())
        assertIs<Response.Error>(repository.calibrate(FuelCalibrationAction.ADD, FuelLevel(0, 0)))
        assertIs<Response.Error>(repository.resetProgrammingLevels())
    }
}
