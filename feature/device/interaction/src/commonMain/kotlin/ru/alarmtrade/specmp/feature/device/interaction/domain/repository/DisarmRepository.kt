package ru.alarmtrade.specmp.feature.device.interaction.domain.repository

import ru.alarmtrade.specmp.core.common.Response

interface DisarmRepository {
    /** Снять блок с охраны (BLE). Блок не подтвердил команду, в том числе по тайм-ауту, — ошибка. */
    suspend fun disarm(): Response<Unit>
}
