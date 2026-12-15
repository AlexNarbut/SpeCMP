package ru.alarmtrade.specmp.core.voice

import kotlinx.coroutines.flow.StateFlow

enum class SpeechVoice {
    FEMALE,
    MALE,
    ;

    companion object {
        val Default = MALE
    }
}

enum class SpeechState { UNAVAILABLE, IDLE, LOADING, SYNTHESIZING, PLAYING }

enum class SpeechResult { COMPLETED, UNAVAILABLE, BUSY, INVALID_INPUT, CANCELLED, FAILED }

interface SpeechSynthesizer {
    val state: StateFlow<SpeechState>

    suspend fun speak(
        text: String,
        voice: SpeechVoice = SpeechVoice.Default,
        onPlaybackStarted: () -> Unit = {},
    ): SpeechResult

    suspend fun preload(): SpeechResult
    fun stop()
    fun unload()
}
