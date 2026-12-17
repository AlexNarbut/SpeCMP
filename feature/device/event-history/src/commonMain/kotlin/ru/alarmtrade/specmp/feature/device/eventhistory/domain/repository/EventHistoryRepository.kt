package ru.alarmtrade.specmp.feature.device.eventhistory.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPageItem

/** Журнал событий блока (только BLE, сигнализация). Курсор живёт в блоке: [fromStart] — читать с последнего события. */
interface EventHistoryRepository {
    /** Порция до [count] событий: события по одному, последним — `HistoryPageItem.End` или ошибка. */
    fun page(fromStart: Boolean, count: Int): Flow<Response<HistoryPageItem>>
}
