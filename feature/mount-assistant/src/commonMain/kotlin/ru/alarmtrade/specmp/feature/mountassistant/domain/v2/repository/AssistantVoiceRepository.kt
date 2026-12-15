package ru.alarmtrade.specmp.feature.mountassistant.domain.v2.repository

import kotlinx.coroutines.flow.Flow
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceRequest

/**
 * Распознавание речи (голосовой модуль SDK): адаптер — в `composeApp`. Повторы, паузы и перепроверку доступности
 * решает ViewModel.
 */
interface AssistantVoiceRepository {
    /** Работает ли голосовой ввод и его пределы; меняется при пропаже сети и после [refreshAvailability]. */
    fun availability(): Flow<Response<VoiceAvailability>>

    /** Спросить сервер заново; итог приходит в [availability]. */
    suspend fun refreshAvailability(): Response<Unit>

    /**
     * Одна фраза: подписка начинает запись, отмена подписки — отмена без результата. Поток завершается после
     * `VoiceEvent.Final` либо ошибкой `AssistantVoiceException`; перед `Final` может прийти `VoiceEvent.Processing`.
     */
    fun recognize(request: VoiceRequest): Flow<Response<VoiceEvent>>

    /** Закончить идущую фразу на том, что получено: итог придёт в поток [recognize]. */
    suspend fun stop(): Response<Unit>
}
