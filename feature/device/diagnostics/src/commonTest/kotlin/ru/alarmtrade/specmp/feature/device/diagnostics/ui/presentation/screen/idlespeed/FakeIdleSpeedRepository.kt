package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.idlespeed

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.idlespeed.IdleSpeedRepository
import ru.alarmtrade.specmp.feature.device.diagnostics.domain.idlespeed.IdleSpeedSaveResult

/** Обороты шлёт тест ([emit]); запись отвечает [reply] или ждёт [pendingReply]. */
internal class FakeIdleSpeedRepository : IdleSpeedRepository {
    var active = 0
    var subscriptions = 0
    var saves = 0
    var reply: Response<IdleSpeedSaveResult> = Response.Success(IdleSpeedSaveResult.SAVED)
    var pendingReply: CompletableDeferred<Response<IdleSpeedSaveResult>>? = null
    private var channel = Channel<Response<Int>>(Channel.UNLIMITED)

    override fun rpm(): Flow<Response<Int>> {
        subscriptions++
        channel = Channel(Channel.UNLIMITED)
        return channel.receiveAsFlow()
            .onStart { active++ }
            .onCompletion { active-- }
    }

    fun emit(rpm: Int) {
        channel.trySend(Response.Success(rpm))
    }

    fun fail() {
        channel.trySend(Response.Error(IllegalStateException("timeout")))
    }

    override suspend fun saveIdleSpeed(): Response<IdleSpeedSaveResult> {
        saves++
        return pendingReply?.await() ?: reply
    }
}
