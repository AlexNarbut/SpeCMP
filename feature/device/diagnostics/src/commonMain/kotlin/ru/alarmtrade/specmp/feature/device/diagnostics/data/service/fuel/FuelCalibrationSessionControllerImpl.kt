package ru.alarmtrade.specmp.feature.device.diagnostics.data.service.fuel

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.onError
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.service.fuel.FuelCalibrationSessionController

internal class FuelCalibrationSessionControllerImpl(
    private val repository: FuelCalibrationRepository,
    private val appScope: CoroutineScope,
    private val dispatchers: AppDispatchers,
) : FuelCalibrationSessionController {

    private val logger = Logger.withTag(this::class.simpleName.orEmpty())

    override fun finish() {
        appScope.launch(dispatchers.io) {
            repository.resetProgrammingLevels().onError { logger.w(it) { "Failed to reset programming levels" } }
        }
    }
}
