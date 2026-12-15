package ru.alarmtrade.specmp.core.ai

import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

interface IosAiRequest {
    fun send(body: String, completion: (AiHttpReply) -> Unit)
    fun cancel()
}

class IosAiTransport(private val io: CoroutineDispatcher, private val createRequest: () -> IosAiRequest) :
    AiTransport {
    override suspend fun post(body: String): AiHttpReply = withContext(io) {
        suspendCancellableCoroutine { continuation ->
            val request = createRequest()
            continuation.invokeOnCancellation { request.cancel() }
            if (continuation.isActive) request.send(body) { continuation.resume(it) }
        }
    }
}
