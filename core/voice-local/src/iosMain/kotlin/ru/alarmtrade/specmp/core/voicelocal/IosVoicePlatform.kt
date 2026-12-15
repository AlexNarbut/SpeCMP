@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package ru.alarmtrade.specmp.core.voicelocal

import kotlin.coroutines.resume
import kotlin.time.TimeSource
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.create
import platform.posix.memcpy
import ru.alarmtrade.specmp.core.voice.SpeechVoice

interface IosTtsBridge {
    fun ttsAvailable(): Boolean
    fun prepareTts(): Boolean
    fun synthesize(text: String, female: Boolean): Boolean
    fun play(): Boolean
    fun playing(): Boolean
    fun releaseAudio()
    fun unloadTts()
}

interface IosVoiceBridge : IosTtsBridge {
    fun asrAvailable(): Boolean
    fun detectionAvailable(): Boolean
    fun prepareAsr(): Boolean
    fun startStreaming(): Boolean
    fun nextPulse(reset: Boolean): Int
    fun decodePhrase(): String?
    fun startRecording(): Boolean
    fun stopRecording(): NSData?
    fun transcribe(pcm: NSData): String?
    fun unloadAsr()
}

private const val NO_FRAME = -2
private const val STALL_MS = 5000L
private const val POLL_MS = 50L

class IosVoicePlatform(
    bridge: IosTtsBridge,
    io: CoroutineDispatcher,
    main: CoroutineDispatcher,
    access: suspend () -> Boolean = { false },
) : LocalVoicePlatform() {
    internal override val output: VoiceOutput = AppleOutput(bridge, io, main)
    internal override val input: VoiceInput? = (bridge as? IosVoiceBridge)?.let { AppleInput(it, io, main, access) }
}

private class AppleOutput(
    private val engine: IosTtsBridge,
    private val io: CoroutineDispatcher,
    private val main: CoroutineDispatcher,
) : VoiceOutput {
    override val available get() = engine.ttsAvailable()
    override suspend fun prepare() = withContext(io) { check(engine.prepareTts()) }
    override fun unload() = engine.unloadTts()

    override suspend fun play(text: String, voice: SpeechVoice, started: () -> Unit) = withContext(main) {
        try {
            val generated = withContext(io) {
                suspendCancellableCoroutine { continuation ->
                    // The native graph checks its cancellation flag between ONNX calls.
                    continuation.invokeOnCancellation { engine.unloadTts() }
                    if (continuation.isActive) {
                        continuation.resume(engine.synthesize(text, voice == SpeechVoice.FEMALE))
                    }
                }
            }
            check(generated)
            check(engine.play())
            started()
            while (engine.playing()) delay(POLL_MS)
        } finally {
            engine.releaseAudio()
        }
    }
}

private class AppleInput(
    private val engine: IosVoiceBridge,
    private val io: CoroutineDispatcher,
    private val main: CoroutineDispatcher,
    private val access: suspend () -> Boolean,
) : VoiceInput {
    override val available get() = engine.asrAvailable()
    override val detection get() = available && engine.detectionAvailable()
    override suspend fun prepare() = withContext(io) { check(engine.prepareAsr()) }
    override fun unload() = engine.unloadAsr()

    private suspend fun <T> capture(start: () -> Boolean, block: suspend () -> T): T {
        withContext(main) {
            check(access())
            currentCoroutineContext().ensureActive()
        }
        try {
            check(withContext(main) { start() })
            return block()
        } finally {
            withContext(NonCancellable + main) { engine.releaseAudio() }
        }
    }

    override suspend fun record(keepRecording: suspend (Long) -> Boolean): ByteArray = capture(engine::startRecording) {
        val start = TimeSource.Monotonic.markNow()
        while (keepRecording(start.elapsedNow().inWholeMilliseconds)) delay(POLL_MS)
        withContext(main) { checkNotNull(engine.stopRecording()).pcmBytes() }
    }

    override suspend fun transcribe(pcm: ByteArray): String = withContext(io) {
        val data = pcm.usePinned { NSData.create(bytes = it.addressOf(0), length = pcm.size.toULong()) }
        checkNotNull(engine.transcribe(data))
    }

    override fun pulses(): Flow<Pulse> = flow {
        capture(engine::startStreaming) {
            var reset = true
            var last = TimeSource.Monotonic.markNow()
            while (currentCoroutineContext().isActive) {
                val pulse = withContext(io) { engine.nextPulse(reset) }
                if (pulse == NO_FRAME) {
                    check(last.elapsedNow().inWholeMilliseconds < STALL_MS)
                    delay(POLL_MS)
                } else {
                    reset = false
                    emit(Pulse.entries[pulse])
                    last = TimeSource.Monotonic.markNow()
                }
            }
        }
    }

    override suspend fun decode(): String = withContext(io) { checkNotNull(engine.decodePhrase()) }
}

fun NSData.pcmBytes(): ByteArray {
    require(length <= (MAX_RECORD_MS * BYTES_PER_MS).toULong())
    val pcm = ByteArray(length.toInt())
    if (pcm.isNotEmpty()) pcm.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return pcm
}
