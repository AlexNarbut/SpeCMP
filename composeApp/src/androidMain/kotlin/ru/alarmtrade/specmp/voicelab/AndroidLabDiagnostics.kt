package ru.alarmtrade.specmp.voicelab

import android.content.Context
import android.os.Process
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import ru.alarmtrade.specmp.assistant.devvoice.androidDevVoiceEnabled
import ru.alarmtrade.specmp.core.voicelocal.AndroidVoicePlatform

@Composable
fun AndroidVoiceLabEntry() {
    if (!androidDevVoiceEnabled(LocalContext.current)) return
    if (koinInject<AndroidVoicePlatform>().installed) MobileVoiceLab()
}

internal class AndroidLabDiagnostics(
    private val context: Context,
    private val io: CoroutineDispatcher,
    private val platform: AndroidVoicePlatform,
) : LabDiagnostics {
    private var lastTime = 0L
    private var lastCpu = 0L

    override suspend fun samplePcm(): ByteArray = withContext(io) {
        context.assets.open("GigaEdge/ru_warmup.pcm").use { it.readBytes() }
    }

    override suspend fun measure(): VoiceSample = withContext(io) {
        val time = SystemClock.elapsedRealtime()
        val cpu = Process.getElapsedCpuTime()
        val percent = if (lastTime != 0L && time > lastTime) {
            (100.0 * (cpu - lastCpu) / (time - lastTime)).roundToInt()
        } else {
            0
        }
        lastTime = time
        lastCpu = cpu
        val memoryKiB = File("/proc/self/status").useLines { lines ->
            lines.first { it.startsWith("VmRSS:") }.substringAfter(':').trim().substringBefore(' ').toInt()
        }
        val load = Load(memoryKiB / 1024, percent)
        VoiceSample(0, null, null, load, platform.synthesisLoaded, platform.recognitionLoaded)
    }
}
