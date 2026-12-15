package ru.alarmtrade.specmp.voicelab

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import ru.alarmtrade.specmp.core.ai.AiClient
import ru.alarmtrade.specmp.core.ai.AiRequest
import ru.alarmtrade.specmp.core.ai.AiResult
import ru.alarmtrade.specmp.core.voice.RecognitionEvent
import ru.alarmtrade.specmp.core.voice.RecognitionMode
import ru.alarmtrade.specmp.core.voice.RecognitionState
import ru.alarmtrade.specmp.core.voice.SpeechRecognizer
import ru.alarmtrade.specmp.core.voice.SpeechResult
import ru.alarmtrade.specmp.core.voice.SpeechState
import ru.alarmtrade.specmp.core.voice.SpeechSynthesizer
import ru.alarmtrade.specmp.core.voice.SpeechVoice

internal class FakeLabServices :
    AiClient,
    LabDiagnostics {
    val spoken = mutableListOf<Pair<String, Boolean>>()
    val input = Channel<RecognitionEvent>(Channel.UNLIMITED)
    val requests = mutableListOf<AiRequest>()
    var response: AiResult = AiResult.Answer("В часе шестьдесят минут.")
    var listening = false

    fun say(text: String) {
        input.trySend(RecognitionEvent.Final(text, 1))
    }

    override suspend fun measure() = VoiceSample(0, null, null, app = Load(192, 8))
    override suspend fun samplePcm() = ByteArray(640)

    override suspend fun complete(request: AiRequest): AiResult {
        check(!listening)
        requests.add(request)
        delay(100)
        return response
    }

    private val recognizer = object : SpeechRecognizer {
        override val state = MutableStateFlow(RecognitionState.IDLE)
        override val supportsEndpointDetection = true

        override fun recognize(mode: RecognitionMode, previewAfterMs: Int?): Flow<RecognitionEvent> = flow {
            listening = true
            try {
                for (event in input) emit(event)
            } finally {
                listening = false
            }
        }

        override suspend fun transcribe(audio: ByteArray) = RecognitionEvent.Final("Тест", 1)
        override suspend fun preload() = SpeechResult.COMPLETED
        override fun stop() = Unit
        override fun cancel() = Unit
        override fun unload() = Unit
    }

    private val speaker = object : SpeechSynthesizer {
        override val state = MutableStateFlow(SpeechState.IDLE)

        override suspend fun speak(text: String, voice: SpeechVoice, onPlaybackStarted: () -> Unit): SpeechResult {
            check(!listening)
            onPlaybackStarted()
            spoken.add(text to (voice == SpeechVoice.FEMALE))
            return SpeechResult.COMPLETED
        }

        override suspend fun preload() = SpeechResult.COMPLETED
        override fun stop() = Unit
        override fun unload() = Unit
    }

    val services = VoiceLabServices(speaker, recognizer, this, this)
}
