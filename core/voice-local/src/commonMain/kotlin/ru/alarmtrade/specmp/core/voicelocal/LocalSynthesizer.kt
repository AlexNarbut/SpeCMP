package ru.alarmtrade.specmp.core.voicelocal

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.alarmtrade.specmp.core.voice.SpeechResult
import ru.alarmtrade.specmp.core.voice.SpeechState
import ru.alarmtrade.specmp.core.voice.SpeechSynthesizer
import ru.alarmtrade.specmp.core.voice.SpeechVoice

internal class LocalSynthesizer(private val slot: VoiceSlot<VoiceOutput>) : SpeechSynthesizer {
    private val status = MutableStateFlow(
        if (slot.model?.available == true) SpeechState.IDLE else SpeechState.UNAVAILABLE,
    )
    override val state = status.asStateFlow()

    override suspend fun speak(text: String, voice: SpeechVoice, onPlaybackStarted: () -> Unit): SpeechResult {
        if (text.isBlank()) return SpeechResult.INVALID_INPUT
        return slot.perform(this) { engine, _ ->
            try {
                status.update { SpeechState.SYNTHESIZING }
                engine.play(text, voice) {
                    status.update { SpeechState.PLAYING }
                    onPlaybackStarted()
                }
            } finally {
                status.update { SpeechState.IDLE }
            }
        }
    }

    override suspend fun preload(): SpeechResult = slot.perform(this) { engine, _ ->
        try {
            status.update { SpeechState.LOADING }
            engine.prepare()
        } finally {
            status.update { SpeechState.IDLE }
        }
    }

    override fun stop() = slot.cancel(this)
    override fun unload() = slot.unload(this)
}
