package ru.alarmtrade.specmp.assistant.devvoice

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerChoice
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerKind
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceRequest
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.repository.AssistantVoiceRepository

/**
 * Отладочная сборка: порт голоса идёт в SDK или в тестовый бэкенд по выбору в «Настройках». Фраза остаётся у того,
 * кто её начал; новый выбор действует со следующей фразы и перепроверки доступности.
 */
internal class SwitchableAssistantVoiceRepository(
    private val sdk: AssistantVoiceRepository,
    private val testBackend: AssistantVoiceRepository,
    private val choice: StateFlow<VoiceServerChoice>,
) : AssistantVoiceRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun availability(): Flow<Response<VoiceAvailability>> =
        choice.map { it.kind }.distinctUntilChanged().flatMapLatest { pick(it).availability() }

    override suspend fun refreshAvailability(): Response<Unit> = pick(choice.value.kind).refreshAvailability()

    override fun recognize(request: VoiceRequest): Flow<Response<VoiceEvent>> =
        flow { emitAll(pick(choice.value.kind).recognize(request)) }

    override suspend fun stop(): Response<Unit> = pick(choice.value.kind).stop()

    private fun pick(kind: VoiceServerKind): AssistantVoiceRepository = when (kind) {
        VoiceServerKind.SDK_STUB -> sdk
        VoiceServerKind.TEST_BACKEND -> testBackend
    }
}
