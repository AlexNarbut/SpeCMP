package ru.alarmtrade.specmp.core.voicelocal

import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.voice.SpeechVoice

private const val OUTPUT_RATE = 24_000f
private const val WRITE_SIZE = 4096
private const val PLAYBACK_STEP_MS = 15L

class DesktopVoicePlatform(io: CoroutineDispatcher, files: EdgeFiles, microphone: (() -> Flow<ByteArray>)? = null) :
    LocalVoicePlatform() {
    private val tts = EdgeWorker(EdgeModel.TTS, files)
    private val asr = EdgeWorker(EdgeModel.ASR, files)
    val synthesisPid get() = tts.pid
    val recognitionPid get() = asr.pid

    internal override val output: VoiceOutput = DesktopOutput(io, tts, files)
    internal override val input: VoiceInput? = microphone?.let { DesktopInput(io, asr, files, it) }
}

private abstract class DesktopModel(private val io: CoroutineDispatcher, protected val worker: EdgeWorker) :
    VoiceModel {
    override suspend fun prepare() = runWorker { worker.prepare() }
    override fun unload() = worker.abort()

    protected suspend fun <T> runWorker(block: suspend () -> T): T = coroutineScope {
        val operation = currentCoroutineContext()
        // A pipe read is blocking. Killing the worker also discards unread packets after cancellation.
        val watcher = launch(io, start = CoroutineStart.UNDISPATCHED) {
            try {
                awaitCancellation()
            } finally {
                if (!operation.isActive) worker.abort()
            }
        }
        var completed = false
        try {
            withContext(io) { block() }.also { completed = true }
        } finally {
            watcher.cancel()
            if (!completed) worker.abort()
        }
    }
}

private class DesktopOutput(io: CoroutineDispatcher, worker: EdgeWorker, private val files: EdgeFiles) :
    DesktopModel(io, worker),
    VoiceOutput {
    override val available get() = files.ready(EdgeModel.TTS)

    override suspend fun play(text: String, voice: SpeechVoice, started: () -> Unit) {
        val caller = coroutineContext.minusKey(Job)
        runWorker {
            worker.play(text, voice == SpeechVoice.FEMALE) { withContext(caller) { started() } }
        }
    }
}

private class DesktopInput(
    io: CoroutineDispatcher,
    worker: EdgeWorker,
    private val files: EdgeFiles,
    private val microphone: () -> Flow<ByteArray>,
) : DesktopModel(io, worker),
    VoiceInput {
    override val available get() = files.ready(EdgeModel.ASR)
    override val detection get() = available && files.detectionReady()

    override suspend fun record(keepRecording: suspend (Long) -> Boolean) = microphone().recordPcm(keepRecording)

    override suspend fun transcribe(pcm: ByteArray): String = runWorker { worker.recognize(pcm) }

    override fun pulses() = microphone().detectPulses { packet -> runWorker { worker.speechTick(packet) } }

    override suspend fun decode(): String = runWorker { worker.decodePhrase() }
}

private suspend fun EdgeWorker.play(text: String, female: Boolean, onFirst: suspend () -> Unit) {
    val format = AudioFormat(OUTPUT_RATE, Short.SIZE_BITS, 1, true, false)
    AudioSystem.getSourceDataLine(format).use { line ->
        var written = 0L
        try {
            synthesize(text, female) { pcm ->
                if (written == 0L) {
                    line.open(format)
                    line.start()
                    onFirst()
                }
                var offset = 0
                while (offset < pcm.size) {
                    currentCoroutineContext().ensureActive()
                    val count = line.write(pcm, offset, minOf(WRITE_SIZE, pcm.size - offset))
                    check(count > 0)
                    offset += count
                    written += count
                }
            }
            while (line.longFramePosition < written / format.frameSize) delay(PLAYBACK_STEP_MS)
        } finally {
            if (line.isOpen) {
                line.stop()
                line.flush()
            }
        }
    }
}
