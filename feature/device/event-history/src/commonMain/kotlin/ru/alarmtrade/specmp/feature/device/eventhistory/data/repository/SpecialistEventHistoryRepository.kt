package ru.alarmtrade.specmp.feature.device.eventhistory.data.repository

import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.ReadEventsHistoryPageRequest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.specialist.sdk.toResponseOrUnavailable
import ru.alarmtrade.specmp.feature.device.eventhistory.data.datasource.EventHistoryDataSource
import ru.alarmtrade.specmp.feature.device.eventhistory.data.mapper.toHistoryPage
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPage
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.repository.EventHistoryRepository

internal class SpecialistEventHistoryRepository(private val dataSource: EventHistoryDataSource) :
    EventHistoryRepository {

    override suspend fun page(fromStart: Boolean, count: Int): Response<HistoryPage> =
        dataSource.page(ReadEventsHistoryPageRequest(fromStart = fromStart, count = count))
            .toResponseOrUnavailable()
            .map { it.toHistoryPage() }
}
