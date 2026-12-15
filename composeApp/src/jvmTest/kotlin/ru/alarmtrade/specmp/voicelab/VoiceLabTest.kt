package ru.alarmtrade.specmp.voicelab

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.jetbrains.skia.EncodedImageFormat
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import ru.alarmtrade.specmp.core.ai.AiClient
import ru.alarmtrade.specmp.core.common.di.commonModule
import ru.alarmtrade.specmp.core.lifecycle.di.appLifecycleModule
import ru.alarmtrade.specmp.core.ui.theme.AppTheme
import ru.alarmtrade.specmp.core.voice.RecognitionEvent
import ru.alarmtrade.specmp.core.voice.SpeechRecognizer
import ru.alarmtrade.specmp.core.voice.SpeechResult
import ru.alarmtrade.specmp.core.voice.SpeechSynthesizer
import ru.alarmtrade.specmp.core.voicelocal.DesktopVoicePlatform
import ru.alarmtrade.specmp.core.voicelocal.EdgeFiles
import ru.alarmtrade.specmp.core.voicelocal.LocalVoicePlatform
import ru.alarmtrade.specmp.core.voicelocal.di.localVoiceModule

class VoiceLabTest {
    private var application: KoinApplication? = null

    @AfterTest
    fun closeGraph() {
        application?.close()
    }

    @Test
    fun rollingWindowDropsOldPointsAndRetainsSimultaneousPeak() {
        val trace = Trace()
            .append(VoiceSample(0, Load(200, 125), null))
            .append(VoiceSample(1, Load(90, 0), Load(150, 100)))
            .append(VoiceSample(HISTORY_MS + 1, null, null))
        assertEquals(2, trace.samples.size)
        assertEquals(Load(240, 125), trace.peak)
        assertEquals(Load(), trace.samples.last().total)
    }

    @Test
    fun missingInstallationDoesNotStartCapture() = runTest {
        val platform = DesktopVoicePlatform(Dispatchers.IO, EdgeFiles(File("missing"))) { error("no mic") }
        val lab = VoiceLabSession(this, desktopServices(platform))
        lab.record()
        assertEquals(LabError.SETUP, lab.error)
        assertFalse(lab.busy)
        lab.close()
    }

    @Test
    fun localModelsAndMonitor() = runBlocking {
        if (System.getenv("SPECMP_GIGAEDGE_TEST") != "1") return@runBlocking
        val platform = DesktopVoicePlatform(Dispatchers.IO, EdgeFiles.locate()) { error("No mic") }
        val metrics = DesktopVoiceMetrics()
        val pids = mutableListOf<Long>()
        val graph = localGraph(platform)
        val output = graph.koin.get<SpeechSynthesizer>()
        val input = graph.koin.get<SpeechRecognizer>()
        try {
            assertEquals(SpeechResult.COMPLETED, output.preload())
            assertNull(platform.recognitionPid)
            assertEquals(SpeechResult.COMPLETED, input.preload())
            val ttsPid = assertNotNull(platform.synthesisPid)
            val asrPid = assertNotNull(platform.recognitionPid)
            pids += listOf(ttsPid, asrPid)
            val first = metrics.sample(ttsPid, asrPid)
            assertTrue(assertNotNull(first.asr).memory > 0)
            assertTrue(assertNotNull(first.tts).memory > 0)
            val text = input.transcribe(labSamplePcm()) as RecognitionEvent.Final
            assertTrue(text.text.contains("20"))
            assertTrue(metrics.sample(ttsPid, asrPid).total.cpu > 0)
            output.unload()
            assertNull(platform.synthesisPid)
            assertEquals(asrPid, platform.recognitionPid)
        } finally {
            output.unload()
            input.unload()
        }
        withTimeout(5_000) {
            while (pids.any { ProcessHandle.of(it).map(ProcessHandle::isAlive).orElse(false) }) delay(20)
        }
    }

    @Test
    fun automaticEndOfPhraseRecognizesSampleWithoutTts() = runBlocking {
        if (System.getenv("SPECMP_GIGAEDGE_TEST") != "1") return@runBlocking
        val platform = DesktopVoicePlatform(Dispatchers.IO, EdgeFiles.locate()) {
            flow {
                emit(labSamplePcm())
                emit(ByteArray(64_000))
            }
        }
        val recognizer = localGraph(platform).koin.get<SpeechRecognizer>()
        try {
            val result = withTimeout(15_000) { recognizer.recognize().last() }
            assertTrue(result is RecognitionEvent.Final && result.text.isNotBlank())
            assertNull(platform.synthesisPid)
            assertNotNull(platform.recognitionPid)
        } finally {
            recognizer.unload()
        }
    }

    @Test
    fun recordUnloadAndRepeatWithSample() = runBlocking {
        if (System.getenv("SPECMP_GIGAEDGE_TEST") != "1") return@runBlocking
        val platform = DesktopVoicePlatform(Dispatchers.IO, EdgeFiles.locate()) { flow { emit(labSamplePcm()) } }
        val lab = VoiceLabSession(this, desktopServices(platform))
        val monitor = launch { lab.monitor() }
        try {
            lab.record()
            withTimeout(15_000) { while (lab.busy) delay(50) }
            assertTrue(lab.transcript.contains("20"))
            withTimeout(5_000) { while (lab.trace.samples.lastOrNull()?.asr == null) delay(50) }
            lab.unload()
            delay(SAMPLE_MS * 2)
            assertNull(lab.trace.samples.last().asr)
            lab.sample()
            withTimeout(15_000) { while (lab.busy) delay(50) }
            assertTrue(lab.transcript.contains("20"))
            assertNull(lab.error)
            assertFalse(lab.metricsFailed)
            render(lab, "recognized")
        } finally {
            lab.close()
            monitor.cancel()
        }
    }

    @Test
    fun renderEmptyWindow() = runBlocking {
        if (System.getenv("SPECMP_GIGAEDGE_TEST") != "1") return@runBlocking
        val platform = DesktopVoicePlatform(Dispatchers.IO, EdgeFiles.locate()) { emptyFlow() }
        VoiceLabSession(this, desktopServices(platform)).use { render(it, "idle") }
    }

    @Test
    fun phoneMetricsIncludeWholeAppAndSurviveUnload() = runBlocking {
        val lab = VoiceLabSession(this, FakeLabServices().services)
        val monitor = launch { lab.monitor() }
        try {
            withTimeout(1_000) { while (lab.trace.samples.isEmpty()) delay(10) }
            lab.sample()
            withTimeout(1_000) { while (lab.busy) delay(10) }
            assertEquals("Тест", lab.transcript)
            lab.unload()
            delay(SAMPLE_MS * 2)
            assertEquals(Load(192, 8), lab.trace.samples.last().total)
            render(lab, "phone", mobile = true)
        } finally {
            lab.close()
            monitor.cancel()
        }
    }

    private fun localGraph(platform: DesktopVoicePlatform): KoinApplication = application ?: koinApplication {
        modules(commonModule, appLifecycleModule, localVoiceModule, module { single<LocalVoicePlatform> { platform } })
    }.also { application = it }

    private fun desktopServices(platform: DesktopVoicePlatform): VoiceLabServices {
        val graph = localGraph(platform)
        val diagnostics = DesktopLabDiagnostics(Dispatchers.IO, platform)
        return VoiceLabServices(graph.koin.get(), graph.koin.get(), AiClient { error("No network") }, diagnostics)
    }

    private fun render(lab: VoiceLabSession, name: String, mobile: Boolean = false) {
        val scene = ImageComposeScene(if (mobile) 402 else 1040, if (mobile) 790 else 750, Density(1f)) {
            AppTheme(onThemeChange = {}) { VoiceLabScreen(lab, onBack = if (mobile) ({}) else null) }
        }
        try {
            var image = scene.render(0)
            for (i in 1..12) image = scene.render(i * 100_000_000L)
            val dir = File("build/voicelab").apply { mkdirs() }
            dir.resolve("$name.png").writeBytes(checkNotNull(image.encodeToData(EncodedImageFormat.PNG)).bytes)
        } finally {
            scene.close()
        }
    }
}
