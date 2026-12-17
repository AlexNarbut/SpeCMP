package ru.alarmtrade.specmp.feature.device.eventhistory.data.datasource

import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.devices.domain.alarmDevice.event.EventsHistoryPage
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.ReadEventsHistoryPageRequest
import ru.alarmtrade.specialist.interactors.bluetoothAlarmDevice.BluetoothAlarmDeviceInteractor
import ru.alarmtrade.specmp.core.specialist.sdk.resolveOrNull

// Ответ null — интерактор недоступен на платформе.
internal interface EventHistoryDataSource {
    suspend fun page(request: ReadEventsHistoryPageRequest): SpecialistResponse<EventsHistoryPage>?
}

internal class SpecialistEventHistoryDataSource(private val alarmDevice: () -> BluetoothAlarmDeviceInteractor) :
    EventHistoryDataSource {
    override suspend fun page(request: ReadEventsHistoryPageRequest): SpecialistResponse<EventsHistoryPage>? =
        alarmDevice.resolveOrNull()?.readEventsHistoryPageUseCase?.execute(request)
}
