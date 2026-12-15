package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed

import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.idlespeed.IdleSpeedRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.idlespeed.IdleSpeedSaveResult
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components.toDiagnosticsDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel

/** Опрос — в `repeatOnSubscription`: экран в фоне блок не опрашивает; потеря связи отменяет опрос и запись. */
@OptIn(ExperimentalCoroutinesApi::class)
class IdleSpeedViewModel(
    deviceSession: DeviceSession,
    private val repository: IdleSpeedRepository,
    private val dispatchers: AppDispatchers,
) : BaseDeviceViewModel<IdleSpeedState, Nothing>(deviceSession, IdleSpeedState()) {

    override suspend fun IntentScope.onStart() {
        onEachDeviceReady(::onDeviceReady)
        onDeviceLost(::onConnectionLost)
        intent { repeatOnSubscription { poll() } }
    }

    private suspend fun poll() = subIntent {
        connectedDevice
            .flatMapLatest { device -> if (device == null) emptyFlow() else repository.rpm().flowOn(dispatchers.io) }
            .collect { response ->
                // Ошибка одного опроса экран не сбрасывает: остаются последние обороты.
                if (response is Response.Success) reduce { copy(rpm = response.value) }
            }
    }

    private suspend fun onDeviceReady(device: AlarmDevice) = subIntent {
        reduce { copy(device = device.toDiagnosticsDevice()) }
    }

    private suspend fun onConnectionLost() = subIntent {
        reduce { copy(rpm = null, saving = false, confirmRpm = null) }
    }

    fun onSave() {
        intent { reduce { if (canSave && !saving) copy(confirmRpm = rpm) else this } }
    }

    fun onConfirm() {
        intent {
            val rpm = currentState.confirmRpm ?: return@intent
            reduce { copy(confirmRpm = null) }
            if (!currentState.saving) save(rpm)
        }
    }

    fun onDismissConfirm() {
        intent { reduce { copy(confirmRpm = null) } }
    }

    private fun save(rpm: Int) {
        val job = launchOnDevice(SAVE_KEY) {
            reduce { copy(saving = true, result = null) }
            val reply = withTimeoutOrNull(SAVE_TIMEOUT) { withContext(dispatchers.io) { repository.saveIdleSpeed() } }
            val saved = reply is Response.Success && reply.value == IdleSpeedSaveResult.SAVED
            reduce {
                if (saved) {
                    copy(saving = false, savedRpm = rpm, result = IdleSpeedResult.Saved(rpm))
                } else {
                    copy(saving = false, result = IdleSpeedResult.Failed)
                }
            }
        }
        if (job == null) intent { reduce { copy(result = IdleSpeedResult.Failed) } }
    }

    private companion object {
        const val SAVE_KEY = "idlespeed.save"
        val SAVE_TIMEOUT = 15.seconds
    }
}
