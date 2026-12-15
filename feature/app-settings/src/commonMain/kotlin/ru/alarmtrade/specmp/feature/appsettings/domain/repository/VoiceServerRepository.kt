package ru.alarmtrade.specmp.feature.appsettings.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerChoice
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerKind

/**
 * Отладочный выбор сервера голоса ассистента (адаптер — в `composeApp`). Временный: уйдёт вместе с прямым
 * клиентом тестового бэкенда, когда протокол переедет в SDK.
 */
interface VoiceServerRepository {
    /** `null` — выбора нет (релизная сборка, iOS): раздел не показывается. */
    fun choice(): Flow<Response<VoiceServerChoice?>>

    suspend fun selectKind(kind: VoiceServerKind): Response<Unit>

    suspend fun saveBaseUrl(url: String): Response<Unit>
}
