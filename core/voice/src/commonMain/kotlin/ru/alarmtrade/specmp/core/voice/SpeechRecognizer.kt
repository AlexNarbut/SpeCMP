package ru.alarmtrade.specmp.core.voice

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

enum class RecognitionMode { MANUAL, SINGLE, CONTINUOUS }

enum class RecognitionState { UNAVAILABLE, IDLE, LOADING, LISTENING, RECOGNIZING }

enum class RecognitionFailure { UNAVAILABLE, BUSY, INVALID_AUDIO, MICROPHONE, DECODING, CANCELLED }

sealed interface RecognitionEvent {
    data class Listening(val elapsedMs: Long) : RecognitionEvent
    data class Speech(val active: Boolean, val durationMs: Int) : RecognitionEvent
    data class Preview(val text: String) : RecognitionEvent
    data object Processing : RecognitionEvent
    data class Final(val text: String, val recognitionMs: Long) : RecognitionEvent
    data class Error(val reason: RecognitionFailure) : RecognitionEvent
}

interface SpeechRecognizer {
    val state: StateFlow<RecognitionState>
    val supportsEndpointDetection: Boolean

    fun recognize(mode: RecognitionMode = RecognitionMode.SINGLE, previewAfterMs: Int? = null): Flow<RecognitionEvent>

    /** PCM16 little-endian, mono, 16 kHz, без WAV-заголовка. */
    suspend fun transcribe(audio: ByteArray): RecognitionEvent

    suspend fun preload(): SpeechResult
    fun stop()
    fun cancel()
    fun unload()
}
