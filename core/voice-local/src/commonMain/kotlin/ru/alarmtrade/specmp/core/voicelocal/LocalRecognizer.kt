package ru.alarmtrade.specmp.core.voicelocal

import kotlin.time.TimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.update
import ru.alarmtrade.specmp.core.voice.RecognitionEvent
import ru.alarmtrade.specmp.core.voice.RecognitionFailure
import ru.alarmtrade.specmp.core.voice.RecognitionMode
import ru.alarmtrade.specmp.core.voice.RecognitionState
import ru.alarmtrade.specmp.core.voice.SpeechRecognizer
import ru.alarmtrade.specmp.core.voice.SpeechResult

internal class LocalRecognizer(private val slot: VoiceSlot<VoiceInput>) : SpeechRecognizer {
    private val status = MutableStateFlow(
        if (slot.model?.available == true) RecognitionState.IDLE else RecognitionState.UNAVAILABLE,
    )
    override val state = status.asStateFlow()
    override val supportsEndpointDetection get() = slot.model?.detection == true

    override suspend fun preload(): SpeechResult = slot.perform(this) { engine, _ ->
        try {
            status.update { RecognitionState.LOADING }
            engine.prepare()
        } finally {
            status.update { RecognitionState.IDLE }
        }
    }

    override fun stop() = slot.stop(this)
    override fun cancel() = slot.cancel(this)
    override fun unload() = slot.unload(this)

    override suspend fun transcribe(audio: ByteArray): RecognitionEvent {
        if (!validAudio(audio)) return RecognitionEvent.Error(RecognitionFailure.INVALID_AUDIO)
        var final: RecognitionEvent? = null
        val result = slot.perform(this) { engine, _ ->
            try {
                final = decode { engine.transcribe(audio) }
            } finally {
                status.update { RecognitionState.IDLE }
            }
        }
        return result.failure(RecognitionFailure.DECODING) ?: checkNotNull(final)
    }

    override fun recognize(mode: RecognitionMode, previewAfterMs: Int?): Flow<RecognitionEvent> = flow {
        var failure = RecognitionFailure.MICROPHONE
        val recording = flow<RecognitionEvent> {
            collectRecording(mode, previewAfterMs) { failure = RecognitionFailure.DECODING }
        }
        emitAll(recording.catch { emit(RecognitionEvent.Error(failure)) })
    }

    private suspend fun FlowCollector<RecognitionEvent>.collectRecording(
        mode: RecognitionMode,
        previewAfterMs: Int?,
        decoding: () -> Unit,
    ) {
        if (mode != RecognitionMode.MANUAL && !supportsEndpointDetection) {
            emit(RecognitionEvent.Error(RecognitionFailure.UNAVAILABLE))
            return
        }
        var final: RecognitionEvent? = null
        val result = slot.collectAudio(this@LocalRecognizer) { engine, operation ->
            try {
                status.update { RecognitionState.LISTENING }
                if (mode == RecognitionMode.MANUAL) {
                    final = manual(engine, operation)
                } else {
                    final = detect(engine, operation, mode, previewAfterMs)
                }
            } finally {
                if (status.value == RecognitionState.RECOGNIZING) decoding()
                status.update { RecognitionState.IDLE }
            }
        }
        (result.failure(RecognitionFailure.MICROPHONE) ?: final)?.let { emit(it) }
    }

    private suspend fun FlowCollector<RecognitionEvent>.manual(
        engine: VoiceInput,
        operation: VoiceOperation,
    ): RecognitionEvent {
        val audio = engine.record { elapsed ->
            emit(RecognitionEvent.Listening(elapsed))
            !operation.finish.value && elapsed < MAX_RECORD_MS
        }
        if (!validAudio(audio)) {
            return RecognitionEvent.Error(RecognitionFailure.INVALID_AUDIO)
        }
        emit(RecognitionEvent.Processing)
        return decode { engine.transcribe(audio) }
    }

    private suspend fun FlowCollector<RecognitionEvent>.detect(
        engine: VoiceInput,
        operation: VoiceOperation,
        mode: RecognitionMode,
        previewAfterMs: Int?,
    ): RecognitionEvent? {
        var final: RecognitionEvent? = null
        var speechMs = 0
        emit(RecognitionEvent.Listening(0))
        engine.pulses().takeWhile { pulse ->
            if (pulse == Pulse.COMPLETE || operation.finish.value) {
                emit(RecognitionEvent.Processing)
                val phrase = decode { engine.decode() }
                speechMs = 0
                val more = mode == RecognitionMode.CONTINUOUS && !operation.finish.value
                if (more) emit(phrase) else final = phrase
                status.update { RecognitionState.LISTENING }
                more
            } else {
                val speaking = pulse == Pulse.SPEAKING
                emit(RecognitionEvent.Speech(speaking, TICK_MS))
                if (speaking) {
                    speechMs += TICK_MS
                    if (previewAfterMs != null && previewAfterMs in (speechMs - TICK_MS + 1)..speechMs) {
                        emit(RecognitionEvent.Preview(engine.decode()))
                    }
                }
                true
            }
        }.collect {}
        return final
    }

    private suspend fun decode(block: suspend () -> String): RecognitionEvent.Final {
        status.update { RecognitionState.RECOGNIZING }
        val start = TimeSource.Monotonic.markNow()
        val text = block().trim()
        return RecognitionEvent.Final(text, start.elapsedNow().inWholeMilliseconds)
    }
}

private fun validAudio(bytes: ByteArray): Boolean =
    bytes.isNotEmpty() && bytes.size % 2 == 0 && bytes.size <= MAX_RECORD_MS * BYTES_PER_MS

private fun SpeechResult.failure(default: RecognitionFailure): RecognitionEvent.Error? = when (this) {
    SpeechResult.COMPLETED -> null
    SpeechResult.BUSY -> RecognitionEvent.Error(RecognitionFailure.BUSY)
    SpeechResult.UNAVAILABLE -> RecognitionEvent.Error(RecognitionFailure.UNAVAILABLE)
    SpeechResult.CANCELLED -> RecognitionEvent.Error(RecognitionFailure.CANCELLED)
    else -> RecognitionEvent.Error(default)
}
