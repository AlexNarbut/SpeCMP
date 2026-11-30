package ru.alarmtrade.specmp.feature.communitymaps.domain.service

import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft

/**
 * Сохранение черновика в скоупе приложения: уход с экрана не обрывает начатое сохранение (иначе созданная на сервере
 * заявка потеряла бы id и следующее сохранение создало бы вторую). Сохранения идут по одному.
 */
interface MapRequestDraftController {
    suspend fun save(draft: MapRequestDraft): Response<MapRequest>

    /** Сохранить при уходе с экрана, не дожидаясь результата. */
    fun saveInBackground(draft: MapRequestDraft)
}
