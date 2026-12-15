package ru.alarmtrade.specmp.core.voicelocal

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking

class EdgeWorkerTest {
    @Test
    fun voicesReuseProcessAndProducePcmWithoutRecognition() = runBlocking {
        if (System.getenv("SPECMP_GIGAEDGE_TEST") != "1") return@runBlocking
        val files = EdgeFiles.locate()
        assertTrue(files.ready(EdgeModel.TTS))
        EdgeWorker(EdgeModel.TTS, files).use { tts ->
            var first = 0
            tts.synthesize("Время прогрева 20 минут", true) { first += it.size }
            assertTrue(first > 24000)
            val pid = assertNotNull(tts.pid)
            var second = 0
            tts.synthesize("Проверьте шину CAN", false) { second += it.size }
            assertTrue(second > 24000)
            assertEquals(pid, tts.pid)
        }
    }

    @Test
    fun voicePacksAreIndependent() {
        val home = kotlin.io.path.createTempDirectory().toFile()
        try {
            val files = EdgeFiles(home)
            files.executable.parentFile.mkdirs()
            files.executable.createNewFile()
            files.executable.setExecutable(true)
            config(files.directory(EdgeModel.TTS))
            assertTrue(files.ready(EdgeModel.TTS))
            assertFalse(files.ready(EdgeModel.ASR))
            config(files.directory(EdgeModel.ASR))
            assertTrue(files.ready(EdgeModel.ASR))
            assertFalse(files.detectionReady())
            config(home.resolve(".cache/models/eou/model"))
            assertTrue(files.detectionReady())
        } finally {
            home.deleteRecursively()
        }
    }

    @Test
    fun packagedVoiceUsesOnlyTheBundledResources() {
        val root = kotlin.io.path.createTempDirectory().toFile()
        try {
            val files = EdgeFiles(root, packaged = true)
            files.executable.parentFile.mkdirs()
            files.executable.createNewFile()
            files.executable.setExecutable(true)
            config(root.resolve("GigaEdge/models/tts/model"))
            assertTrue(files.ready(EdgeModel.TTS))
            assertFalse(files.ready(EdgeModel.ASR))
            assertFalse(EdgeFiles(root).ready(EdgeModel.TTS))
        } finally {
            root.deleteRecursively()
        }
    }

    private fun config(dir: File) {
        dir.mkdirs()
        dir.resolve("standalone.yaml").createNewFile()
    }
}
