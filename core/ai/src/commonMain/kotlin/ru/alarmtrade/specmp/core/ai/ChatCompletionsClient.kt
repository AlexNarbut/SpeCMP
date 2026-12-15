package ru.alarmtrade.specmp.core.ai

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

internal class ChatCompletionsClient(private val transport: AiTransport?) : AiClient {
    override suspend fun complete(request: AiRequest): AiResult {
        if (request.text.isBlank()) return AiResult.Error(AiFailure.INVALID_INPUT)
        val client = transport ?: return AiResult.Error(AiFailure.UNAVAILABLE)
        val reply = client.post(ChatCompletions.body(request))
        ChatCompletions.failure(reply.status)?.let { return AiResult.Error(it) }
        val text = ChatCompletions.answer(reply.body) ?: return AiResult.Error(AiFailure.INVALID_RESPONSE)
        return AiResult.Answer(text)
    }
}

internal object ChatCompletions {
    private const val MODEL = "Qwen3.8-Flash-Next"
    private const val MAX_TOKENS = 512
    private const val TEMPERATURE = 0.2
    private const val VALIDITY_TOO_LONG = -67901
    private const val HOST_NOT_FOUND = -1003
    private const val DNS_LOOKUP_FAILED = -1006
    private const val SECURE_CONNECTION_FAILED = -1200
    private const val CLIENT_CERTIFICATE_REQUIRED = -1206
    private const val OK = 200
    private const val UNAUTHORIZED = 401
    private const val FORBIDDEN = 403
    fun body(request: AiRequest): String = buildJsonObject {
        put("model", MODEL)
        put("temperature", TEMPERATURE)
        put("max_tokens", MAX_TOKENS)
        putJsonArray("messages") {
            if (request.instruction.isNotBlank()) {
                addJsonObject {
                    put("role", "system")
                    put("content", request.instruction)
                }
            }
            addJsonObject {
                put("role", "user")
                put("content", request.text)
            }
        }
    }.toString()

    fun failure(status: Int): AiFailure? = when (status) {
        OK -> null
        UNAUTHORIZED, FORBIDDEN -> AiFailure.ACCESS
        VALIDITY_TOO_LONG -> AiFailure.CERTIFICATE
        HOST_NOT_FOUND, DNS_LOOKUP_FAILED -> AiFailure.DNS
        in CLIENT_CERTIFICATE_REQUIRED..SECURE_CONNECTION_FAILED -> AiFailure.TLS
        in Int.MIN_VALUE..0 -> AiFailure.NETWORK
        else -> AiFailure.INVALID_RESPONSE
    }

    fun answer(body: String): String? {
        val root = try {
            Json.parseToJsonElement(body) as? JsonObject
        } catch (_: SerializationException) {
            null
        }
        val choices = root?.get("choices") as? JsonArray
        val choice = choices?.firstOrNull() as? JsonObject
        val message = choice?.get("message") as? JsonObject
        val text = message?.get("content") as? JsonPrimitive ?: return null
        return text.takeIf { it.isString }?.contentOrNull?.substringAfterLast("</think>")?.trim()
            ?.takeIf { it.isNotBlank() && !it.contains("<think>") }
    }
}
