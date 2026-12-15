package ru.alarmtrade.specmp.voicelab

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import ru.alarmtrade.specmp.core.ai.AiClient
import ru.alarmtrade.specmp.core.voice.RecognitionEvent
import ru.alarmtrade.specmp.core.voice.RecognitionMode
import ru.alarmtrade.specmp.core.voice.RecognitionState
import ru.alarmtrade.specmp.core.voice.SpeechRecognizer
import ru.alarmtrade.specmp.core.voice.SpeechState
import ru.alarmtrade.specmp.core.voice.SpeechSynthesizer

internal interface LabDiagnostics {
    suspend fun measure(): VoiceSample
    suspend fun samplePcm(): ByteArray
}

internal class VoiceLabServices(
    val output: SpeechSynthesizer,
    val input: SpeechRecognizer,
    val ai: AiClient,
    val diagnostics: LabDiagnostics,
) {
    fun ready(phase: LabPhase): Boolean = when (phase) {
        LabPhase.RECORDING, LabPhase.RECOGNITION -> input.state.value != RecognitionState.UNAVAILABLE
        LabPhase.WAITING -> input.supportsEndpointDetection && output.state.value != SpeechState.UNAVAILABLE
        LabPhase.SYNTHESIS -> output.state.value != SpeechState.UNAVAILABLE
        else -> true
    }

    fun recognize(sample: Boolean): Flow<RecognitionEvent> = if (sample) {
        flow { emit(input.transcribe(diagnostics.samplePcm())) }
    } else {
        input.recognize(RecognitionMode.MANUAL)
    }

    fun unload() {
        output.unload()
        input.unload()
    }
}
