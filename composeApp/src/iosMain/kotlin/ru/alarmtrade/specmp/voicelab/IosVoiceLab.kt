package ru.alarmtrade.specmp.voicelab

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import ru.alarmtrade.specmp.core.voicelocal.IosVoiceBridge
import ru.alarmtrade.specmp.core.voicelocal.pcmBytes

interface IosVoiceEngine : IosVoiceBridge {
    fun samplePcm(): NSData?
    fun memoryMiB(): Int
    fun cpuPercent(): Int
    fun ttsLoaded(): Boolean
    fun asrLoaded(): Boolean
}

internal class AppleLabDiagnostics(private val io: CoroutineDispatcher, private val engine: IosVoiceEngine) :
    LabDiagnostics {
    override suspend fun samplePcm(): ByteArray = withContext(io) { checkNotNull(engine.samplePcm()).pcmBytes() }

    override suspend fun measure(): VoiceSample {
        val memory = engine.memoryMiB()
        val cpu = engine.cpuPercent()
        check(memory >= 0 && cpu >= 0)
        return VoiceSample(0, null, null, Load(memory, cpu), engine.ttsLoaded(), engine.asrLoaded())
    }
}
