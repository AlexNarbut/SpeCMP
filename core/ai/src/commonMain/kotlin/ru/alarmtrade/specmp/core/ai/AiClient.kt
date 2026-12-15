package ru.alarmtrade.specmp.core.ai

data class AiRequest(val text: String, val instruction: String = "")

enum class AiFailure { UNAVAILABLE, ACCESS, NETWORK, TLS, CERTIFICATE, DNS, INVALID_RESPONSE, INVALID_INPUT }

sealed interface AiResult {
    data class Answer(val text: String) : AiResult
    data class Error(val reason: AiFailure) : AiResult
}

fun interface AiClient {
    suspend fun complete(request: AiRequest): AiResult
}

class AiHttpReply(val status: Int, val body: String)

fun interface AiTransport {
    suspend fun post(body: String): AiHttpReply
}
