package ru.alarmtrade.specmp.feature.device.eventhistory.domain.repository

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.HistoryPage

/** Журнал событий блока (только BLE, сигнализация). Курсор живёт в блоке: [fromStart] — читать с последнего события. */
interface EventHistoryRepository {
    suspend fun page(fromStart: Boolean, count: Int): Response<HistoryPage>
}
