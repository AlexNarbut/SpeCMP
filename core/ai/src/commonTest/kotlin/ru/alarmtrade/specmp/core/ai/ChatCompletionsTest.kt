package ru.alarmtrade.specmp.core.ai

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class ChatCompletionsTest {
    @Test
    fun requestUsesOnlyTheProvidedInstructionAndText() = runTest {
        val bodies = mutableListOf<String>()
        val client = ChatCompletionsClient { body ->
            bodies.add(body)
            AiHttpReply(200, """{"choices":[{"message":{"content":"готово"}}]}""")
        }
        assertEquals(AiResult.Answer("готово"), client.complete(AiRequest("вопрос", "инструкция")))
        assertTrue(bodies.single().contains("инструкция"))
        client.complete(AiRequest("другая фраза"))
        assertFalse(bodies.last().contains("вопрос"))
        assertFalse(bodies.last().contains("system"))
    }

    @Test
    fun missingTransportAndEmptyQuestionAreExplicit() = runTest {
        val client = ChatCompletionsClient(null)
        assertEquals(AiResult.Error(AiFailure.INVALID_INPUT), client.complete(AiRequest(" ")))
        assertEquals(AiResult.Error(AiFailure.UNAVAILABLE), client.complete(AiRequest("текст")))
    }

    @Test
    fun appleTrustRejectionIsSeparateFromDnsAndHttp() {
        assertEquals(AiFailure.CERTIFICATE, ChatCompletions.failure(-67901))
        assertEquals(AiFailure.TLS, ChatCompletions.failure(-1202))
        assertEquals(AiFailure.DNS, ChatCompletions.failure(-1003))
        assertEquals(AiFailure.NETWORK, ChatCompletions.failure(-1001))
        assertEquals(AiFailure.ACCESS, ChatCompletions.failure(401))
        assertEquals(AiFailure.INVALID_RESPONSE, ChatCompletions.failure(500))
        assertNull(ChatCompletions.failure(200))
    }

    @Test
    fun responseExcludesReasoningAndErrors() {
        assertNull(ChatCompletions.answer("not json"))
        assertNull(ChatCompletions.answer("""{"choices":[{"message":{"content":null}}]}"""))
        assertNull(ChatCompletions.answer("""{"choices":[{"message":{"content":"<think>private"}}]}"""))
        val json = """{"choices":[{"message":{"content":"<think>private</think> Добрый день!"}}]}"""
        assertEquals("Добрый день!", ChatCompletions.answer(json))
    }
}
