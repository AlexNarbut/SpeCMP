package ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel

import ru.alarmtrade.specmp.core.common.Response

interface FuelCalibrationRepository {
    suspend fun prepare(): Response<FuelCalibrationReadiness>

    suspend fun calibrate(action: FuelCalibrationAction, level: FuelLevel): Response<FuelCalibrationReply>

    suspend fun resetProgrammingLevels(): Response<Unit>
}
