package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel

import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationAction
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationReadiness
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationReply
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelCalibrationRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.fuel.FuelLevel
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.service.fuel.FuelCalibrationSessionController
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.toDiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel

internal class FuelViewModel(
    deviceSession: DeviceSession,
    private val repository: FuelCalibrationRepository,
    private val session: FuelCalibrationSessionController,
    private val dispatchers: AppDispatchers,
    levels: List<FuelLevel>,
) : BaseDeviceViewModel<FuelState, Nothing>(deviceSession, FuelState(levels = levels.toImmutableList())) {

    override suspend fun IntentScope.onStart() {
        onEachDeviceReady(::onDeviceReady)
        onDeviceLost(::onConnectionLost)
    }

    private suspend fun onDeviceReady(device: AlarmDevice) = subIntent {
        reduce { copy(device = device.toDiagnosticsDevice()) }
    }

    // Работа с блоком уже отменена (launchOnDevice): снимаем «Проверяем…» и отправку, выбор уровня оставляем.
    private suspend fun onConnectionLost() = subIntent {
        reduce { copy(checking = false, sending = null) }
    }

    fun onStartCalibration() {
        val state = currentState
        if (state.checking || state.active) return
        launchOnDevice {
            reduce { copy(checking = true, notice = null) }
            val response = withContext(dispatchers.io) { repository.prepare() }
            reduce {
                when (response) {
                    is Response.Success -> when (response.value) {
                        FuelCalibrationReadiness.READY -> copy(checking = false, active = true)

                        FuelCalibrationReadiness.PROGRAM_MODE_EXITED ->
                            copy(checking = false, notice = FuelNotice.ProgramModeExited)

                        FuelCalibrationReadiness.ENGINE_NOT_STARTED ->
                            copy(checking = false, notice = FuelNotice.EngineNotStarted)
                    }

                    is Response.Error -> copy(checking = false, notice = FuelNotice.Failed)
                }
            }
        }
    }

    fun onLevelSelect(index: Int) {
        val state = currentState
        if (state.sending != null) return
        val level = state.levels.firstOrNull { it.index == index } ?: return
        intent { reduce { copy(selected = level) } }
    }

    fun onAdd() = calibrate(FuelCalibrationAction.ADD)

    fun onDelete() = calibrate(FuelCalibrationAction.DELETE)

    private fun calibrate(action: FuelCalibrationAction) {
        val state = currentState
        val level = state.selected ?: return
        if (!state.active || state.sending != null) return
        launchOnDevice {
            reduce { copy(sending = action, notice = null) }
            val response = withContext(dispatchers.io) { repository.calibrate(action, level) }
            val notice = when (response) {
                is Response.Success -> when (response.value) {
                    FuelCalibrationReply.ACCEPTED -> FuelNotice.Saved(action, level.percent)
                    FuelCalibrationReply.UNSUPPORTED -> FuelNotice.Unsupported
                }

                is Response.Error -> FuelNotice.Failed
            }
            reduce { copy(sending = null, notice = notice) }
        }
    }

    override fun onCleared() {
        session.finish()
        super.onCleared()
    }
}
