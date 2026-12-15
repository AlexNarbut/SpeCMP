package ru.alarmtrade.specmp.voicelab

import androidx.compose.runtime.Immutable

internal const val SAMPLE_MS = 250L
internal const val HISTORY_MS = 60_000L

@Immutable
internal data class Load(val memory: Int = 0, val cpu: Int = 0) {
    operator fun plus(other: Load) = Load(memory + other.memory, cpu + other.cpu)
}

@Immutable
internal data class VoiceSample(
    val time: Long,
    val tts: Load?,
    val asr: Load?,
    val app: Load? = null,
    val ttsLoaded: Boolean = tts != null,
    val asrLoaded: Boolean = asr != null,
) {
    val total = app ?: ((tts ?: Load()) + (asr ?: Load()))
}

@Immutable
internal data class Trace(val samples: List<VoiceSample> = emptyList(), val peak: Load = Load()) {
    fun append(point: VoiceSample): Trace = Trace(
        samples.dropWhile { point.time - it.time > HISTORY_MS } + point,
        Load(maxOf(peak.memory, point.total.memory), maxOf(peak.cpu, point.total.cpu)),
    )
}
