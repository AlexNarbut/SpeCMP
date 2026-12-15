package ru.alarmtrade.specmp.core.voicelocal

import android.content.Context
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.voice.SpeechVoice

class AndroidVoicePlatform(
    context: Context,
    io: CoroutineDispatcher,
    microphone: (() -> Flow<ByteArray>)? = null,
    access: suspend () -> Boolean = { false },
) : LocalVoicePlatform() {
    private val files = VoiceAssets(context.applicationContext)
    private val synthesis = AndroidOutput(files, io)
    private val recognition = microphone?.let { capture ->
        AndroidInput(files, io) {
            flow {
                check(access())
                currentCoroutineContext().ensureActive()
                emitAll(capture())
            }
        }
    }
    val synthesisLoaded get() = synthesis.loaded
    val recognitionLoaded get() = recognition?.loaded == true
    val installed get() = synthesis.available || recognition?.available == true

    internal override val output: VoiceOutput = synthesis
    internal override val input: VoiceInput? = recognition
}

private class VoiceAssets(private val context: Context) {
    private val packs = context.assets.list("GigaEdge").orEmpty().toSet()
    private val supported by lazy {
        try {
            System.loadLibrary("specmp_voice")
            true
        } catch (ignored: UnsatisfiedLinkError) {
            false
        }
    }

    fun available(name: String): Boolean = name in packs && supported

    fun directory(name: String): ByteArray {
        check(available(name))
        val root = File(context.noBackupFilesDir, "local-voice/$name")
        val version = File(context.applicationInfo.sourceDir).lastModified().toString()
        val marker = File(root, ".version")
        if (!marker.exists() || marker.readText() != version) {
            val temporary = File(root.parentFile, "$name.tmp")
            temporary.deleteRecursively()
            copy("GigaEdge/$name", temporary)
            File(temporary, ".version").writeText(version)
            root.deleteRecursively()
            check(temporary.renameTo(root))
        }
        return root.absolutePath.encodeToByteArray()
    }

    private fun copy(path: String, dest: File) {
        val children = context.assets.list(path).orEmpty()
        if (children.isEmpty()) {
            context.assets.open(path).use { input -> dest.outputStream().use { input.copyTo(it) } }
        } else {
            check(dest.mkdirs())
            for (name in children) copy("$path/$name", File(dest, name))
        }
    }
}

private abstract class AndroidModel(
    protected val files: VoiceAssets,
    protected val io: CoroutineDispatcher,
    private val pack: String,
) : VoiceModel {
    private val handle = AtomicLong()
    val loaded get() = handle.get() != 0L
    override val available get() = files.available(pack)

    protected fun graph(): Long {
        if (!loaded) handle.set(EdgeNative.open(files.directory(pack), pack == "tts"))
        return handle.get()
    }

    override suspend fun prepare() = withContext(io) { check(graph() != 0L) }

    override fun unload() {
        synchronized(handle) {
            val current = handle.getAndSet(0)
            if (current != 0L) EdgeNative.close(current)
        }
    }

    protected fun interrupt(current: Long) {
        synchronized(handle) {
            if (handle.get() == current) EdgeNative.cancel(current)
        }
    }
}

private class AndroidOutput(files: VoiceAssets, io: CoroutineDispatcher) :
    AndroidModel(files, io, "tts"),
    VoiceOutput {
    override suspend fun play(text: String, voice: SpeechVoice, started: () -> Unit) {
        val pcm = withContext(io) {
            val current = graph()
            var completed = false
            try {
                suspendCancellableCoroutine<ByteArray> { continuation ->
                    continuation.invokeOnCancellation { interrupt(current) }
                    if (continuation.isActive) {
                        val female = voice == SpeechVoice.FEMALE
                        val audio = EdgeNative.synthesize(current, text.encodeToByteArray(), female)
                        check(audio.isNotEmpty())
                        continuation.resume(audio)
                    }
                }.also { completed = true }
            } finally {
                if (!completed) unload()
            }
        }
        playSpeech(io, pcm, started)
    }
}

private class AndroidInput(
    files: VoiceAssets,
    io: CoroutineDispatcher,
    private val microphone: () -> Flow<ByteArray>,
) : AndroidModel(files, io, "asr"),
    VoiceInput {
    private val detector by lazy { files.directory("eou") }
    override val detection get() = available && files.available("eou")

    override suspend fun record(keepRecording: suspend (Long) -> Boolean) = microphone().recordPcm(keepRecording)

    override suspend fun transcribe(pcm: ByteArray) = withContext(io) {
        EdgeNative.recognize(graph(), pcm).decodeToString()
    }

    override fun pulses() = microphone().detectPulses { packet ->
        withContext(io) { Pulse.entries[EdgeNative.tick(graph(), detector, packet)] }
    }

    override suspend fun decode() = withContext(io) { EdgeNative.recognize(graph(), null).decodeToString() }
}

internal object EdgeNative {
    external fun open(directory: ByteArray, output: Boolean): Long
    external fun synthesize(handle: Long, text: ByteArray, female: Boolean): ByteArray
    external fun recognize(handle: Long, pcm: ByteArray?): ByteArray
    external fun tick(handle: Long, directory: ByteArray, packet: ByteArray): Int
    external fun cancel(handle: Long)
    external fun close(handle: Long)
}
