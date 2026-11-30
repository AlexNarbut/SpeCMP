package ru.alarmtrade.specmp.feature.communitymaps.domain.service

import ru.alarmtrade.specmp.core.common.Response

/** Код модели из настроек подключённого блока (`VEHICLE_CODE`) — для подстановки в форму заявки. */
interface MapRequestBlockCodeController {
    /** `null` — блок не подключён или кода в его настройках нет. */
    suspend fun read(): Response<String?>

    /** Закрыть сессию настроек блока, открытую [read], — при уходе с формы. */
    fun release()
}
