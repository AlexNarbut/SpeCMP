package ru.alarmtrade.specmp.core.voicelocal

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive

internal enum class EdgeModel(val directory: String) { TTS("tts"), ASR("asr") }

class EdgeFiles(home: File, packaged: Boolean = false) {
    private val root = home.resolve(if (packaged) "GigaEdge" else ".cache")
    private val suffix = if (System.getProperty("os.name").startsWith("Windows")) ".exe" else ""
    internal val executable = root.resolve("native/voice-worker$suffix")

    internal fun directory(model: EdgeModel): File = root.resolve("models/${model.directory}/model")

    internal fun ready(model: EdgeModel): Boolean =
        executable.canExecute() && directory(model).resolve("standalone.yaml").isFile

    internal fun detectionReady(): Boolean = root.resolve("models/eou/model/standalone.yaml").isFile

    companion object {
        fun locate(): EdgeFiles {
            val root = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
                .firstOrNull { it.resolve("tools/gigaedge/setup.sh").isFile }
            return EdgeFiles(File(root, "tools/gigaedge"))
        }
    }
}

internal class EdgeWorker(private val model: EdgeModel, private val files: EdgeFiles) : AutoCloseable {
    @Volatile
    private var child: Process? = null
    private val closed = AtomicBoolean(false)

    val pid: Long? get() = child?.takeIf { it.isAlive }?.pid()

    @Synchronized
    private fun start(): Process {
        check(!closed.get())
        child?.takeIf { it.isAlive }?.let { return it }
        val root = files.executable.absoluteFile.parentFile.parentFile
        return ProcessBuilder(files.executable.absolutePath, model.directory, "models/${model.directory}/model")
            .directory(root)
            .apply { environment().remove("VOICE_LLM_API_KEY") }
            .redirectError(ProcessBuilder.Redirect.INHERIT)
            .start().also { child = it }
    }

    fun prepare() {
        input()
    }

    private fun input(): DataInputStream {
        val existing = child?.takeIf { it.isAlive }
        val process = existing ?: start()
        val input = DataInputStream(process.inputStream)
        if (existing == null) check(input.readInt() == 0)
        return input
    }

    private fun transfer(payload: ByteArray): DataInputStream {
        val input = input()
        DataOutputStream(checkNotNull(child).outputStream).apply {
            writeInt(payload.size)
            write(payload)
            flush()
        }
        return input
    }

    suspend fun synthesize(text: String, female: Boolean, play: suspend (ByteArray) -> Unit) {
        val payload = ((if (female) "1" else "2") + text).encodeToByteArray()
        require(payload.size <= MAX_TEXT_PACKET)
        val input = transfer(payload)
        var received = false
        while (currentCoroutineContext().isActive) {
            currentCoroutineContext().ensureActive()
            val block = input.packet()
            if (block.isEmpty()) break
            received = true
            play(block)
        }
        check(received)
    }

    fun speechTick(packet: ByteArray): Pulse = Pulse.entries[transfer(packet).packet().single().toInt()]

    fun decodePhrase(): String = recognize(byteArrayOf(2))

    fun recognize(pcm: ByteArray): String = transfer(pcm).packet().decodeToString().trim()

    private fun DataInputStream.packet(): ByteArray {
        val size = readInt()
        if (size !in 0..MAX_PACKET) throw IOException("Invalid GigaEdge response length")
        return ByteArray(size).also { readFully(it) }
    }

    @Synchronized
    fun abort() {
        child?.destroyForcibly()
        child = null
    }

    @Synchronized
    override fun close() {
        if (closed.compareAndSet(false, true)) abort()
    }

    private companion object {
        const val MAX_TEXT_PACKET = 16_384
        const val MAX_PACKET = 16 * 1024 * 1024
    }
}
