package ru.alarmtrade.specmp.voicelab

import java.io.File
import javax.sound.sampled.AudioSystem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.voicelocal.DesktopVoicePlatform

internal class DesktopLabDiagnostics(private val io: CoroutineDispatcher, private val platform: DesktopVoicePlatform) :
    LabDiagnostics {
    private val metrics by lazy { DesktopVoiceMetrics() }

    override suspend fun measure(): VoiceSample = withContext(io) {
        metrics.sample(platform.synthesisPid, platform.recognitionPid)
    }

    override suspend fun samplePcm(): ByteArray = withContext(io) { labSamplePcm() }
}

internal fun labSamplePcm(): ByteArray {
    val root = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
        .first { it.resolve("tools/voice-test-backend").isDirectory }
    val sample = root.resolve("tools/voice-test-backend/samples/ru_warmup.wav")
    return AudioSystem.getAudioInputStream(sample).use { it.readAllBytes() }
}
