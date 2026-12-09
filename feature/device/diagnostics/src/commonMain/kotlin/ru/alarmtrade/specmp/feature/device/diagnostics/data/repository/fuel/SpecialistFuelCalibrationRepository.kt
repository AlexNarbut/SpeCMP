package ru.alarmtrade.specmp.feature.device.diagnostics.data.repository.fuel

import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.CalibrateFuelRequest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.specialist.sdk.toResponseOrUnavailable
import ru.alarmtrade.specmp.feature.device.diagnostics.data.datasource.fuel.FuelCalibrationDataSource
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.fuel.toDomain
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.fuel.toFuelReply
import ru.alarmtrade.specmp.feature.device.diagnostics.data.mapper.fuel.toSdk
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationReadiness
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelLevel

internal class SpecialistFuelCalibrationRepository(private val dataSource: FuelCalibrationDataSource) :
    FuelCalibrationRepository {

    override suspend fun prepare(): Response<FuelCalibrationReadiness> =
        dataSource.prepare().toResponseOrUnavailable().map { it.toDomain() }

    override suspend fun calibrate(action: FuelCalibrationAction, level: FuelLevel): Response<FuelCalibrationReply> =
        dataSource.calibrate(CalibrateFuelRequest(action.toSdk(), level.index)).toResponseOrUnavailable()
            .map { it.toFuelReply() }

    override suspend fun resetProgrammingLevels(): Response<Unit> =
        dataSource.resetProgrammingLevels().toResponseOrUnavailable()
}
