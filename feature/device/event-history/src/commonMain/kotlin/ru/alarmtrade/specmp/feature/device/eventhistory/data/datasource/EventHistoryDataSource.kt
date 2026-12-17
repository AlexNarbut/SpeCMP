package ru.alarmtrade.specmp.feature.device.eventhistory.data.datasource

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.event.EventsHistoryPageItem
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.ReadEventsHistoryPageRequest
import ru.alarmtrade.specialist.interactors.bluetoothAlarmDevice.BluetoothAlarmDeviceInteractor
import ru.alarmtrade.specmp.core.specialist.sdk.resolveOrNull

// Ответ null — интерактор недоступен на платформе.
internal interface EventHistoryDataSource {
    fun page(request: ReadEventsHistoryPageRequest): Flow<SpecialistResponse<EventsHistoryPageItem>>?
}

internal class SpecialistEventHistoryDataSource(private val alarmDevice: () -> BluetoothAlarmDeviceInteractor) :
    EventHistoryDataSource {
    override fun page(request: ReadEventsHistoryPageRequest): Flow<SpecialistResponse<EventsHistoryPageItem>>? =
        alarmDevice.resolveOrNull()?.let { interactor ->
            flow { emitAll(interactor.readEventsHistoryPageFlowUseCase.execute(request)) }
        }
}
