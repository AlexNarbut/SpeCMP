package ru.alarmtrade.specmp.assistant

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import ru.alarmtrade.specialist.voice.VoiceContext
import ru.alarmtrade.specialist.voice.VoiceEvent as SdkVoiceEvent
import ru.alarmtrade.specialist.voice.VoiceInteractor
import ru.alarmtrade.specialist.voice.VoiceState
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceRequest
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.repository.AssistantVoiceRepository

/** Голосовой модуль SDK как порт ассистента: одна подписка [recognize] — одна фраза интерактора. */
internal class AppAssistantVoiceRepository(private val interactor: VoiceInteractor) : AssistantVoiceRepository {

    override fun availability(): Flow<Response<VoiceAvailability>> =
        interactor.availability.mapNotNull { it.toAssistantAvailability()?.let { value -> Response.Success(value) } }

    override suspend fun refreshAvailability(): Response<Unit> {
        interactor.refreshAvailability()
        return Response.Success(Unit)
    }

    override fun recognize(request: VoiceRequest): Flow<Response<VoiceEvent>> = channelFlow {
        // Отмена прошлой фразы в SDK асинхронна: её состояние и события не должны попасть в новую.
        interactor.state.first { !it.inPhrase }
        launch(start = CoroutineStart.UNDISPATCHED) {
            interactor.events.collect { event ->
                send(event.toAssistantResponse())
                if (event is SdkVoiceEvent.Final || event is SdkVoiceEvent.Error) close()
            }
        }
        launch(start = CoroutineStart.UNDISPATCHED) {
            var ready = false
            interactor.state.collect { state ->
                val hearing = when (state) {
                    VoiceState.Listening -> false
                    VoiceState.Hearing -> true
                    else -> return@collect
                }
                if (!ready) {
                    ready = true
                    send(Response.Success(VoiceEvent.Listening))
                    if (hearing) send(Response.Success(VoiceEvent.Speech(active = true)))
                } else {
                    send(Response.Success(VoiceEvent.Speech(hearing)))
                }
            }
        }
        interactor.startRecording(VoiceContext(request.language, request.conversationId))
        awaitClose { interactor.cancel() }
    }

    override suspend fun stop(): Response<Unit> {
        interactor.stopRecording()
        return Response.Success(Unit)
    }
}

private val VoiceState.inPhrase: Boolean
    get() = this == VoiceState.Connecting || this == VoiceState.Listening || this == VoiceState.Hearing ||
        this == VoiceState.Processing
