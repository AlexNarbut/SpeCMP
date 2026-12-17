package ru.alarmtrade.specmp.feature.device.eventhistory.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import ru.alarmtrade.devices.interactors.alarmDeviceInteractor.requests.ReadEventsHistoryPageRequest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.common.safeFlowRun
import ru.alarmtrade.specmp.core.specialist.sdk.interactorUnavailable
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse
import ru.alarmtrade.specmp.feature.device.eventhistory.data.datasource.EventHistoryDataSource
import ru.alarmtrade.specmp.feature.device.eventhistory.data.mapper.toHistoryPageItem
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageItem
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.repository.EventHistoryRepository

internal class SpecialistEventHistoryRepository(private val dataSource: EventHistoryDataSource) :
    EventHistoryRepository {

    override fun page(fromStart: Boolean, count: Int): Flow<Response<HistoryPageItem>> = flow {
        safeFlowRun {
            dataSource.page(ReadEventsHistoryPageRequest(fromStart = fromStart, count = count))
                ?.map { response -> response.toResponse().map { it.toHistoryPageItem() } }
                ?: flowOf(interactorUnavailable())
        }.collect { emit(it) }
    }
}
