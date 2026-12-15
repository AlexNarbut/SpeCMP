package ru.alarmtrade.specmp.core.voicelocal

import kotlinx.coroutines.flow.Flow
import ru.alarmtrade.specmp.core.voice.SpeechVoice

abstract class LocalVoicePlatform internal constructor() {
    internal abstract val output: VoiceOutput?
    internal abstract val input: VoiceInput?
}

internal interface VoiceModel {
    val available: Boolean
    suspend fun prepare()
    fun unload()
}

internal interface VoiceOutput : VoiceModel {
    suspend fun play(text: String, voice: SpeechVoice, started: () -> Unit)
}

internal const val TICK_MS = 100
internal const val MAX_RECORD_MS = 25_000
internal const val BYTES_PER_MS = 32
internal enum class Pulse { QUIET, SPEAKING, COMPLETE }

internal interface VoiceInput : VoiceModel {
    val detection: Boolean
    suspend fun record(keepRecording: suspend (Long) -> Boolean): ByteArray
    suspend fun transcribe(pcm: ByteArray): String
    fun pulses(): Flow<Pulse>
    suspend fun decode(): String
}
