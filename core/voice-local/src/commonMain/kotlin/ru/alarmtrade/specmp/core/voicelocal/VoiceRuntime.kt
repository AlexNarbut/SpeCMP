package ru.alarmtrade.specmp.core.voicelocal

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.voice.SpeechResult

internal class VoiceRuntime(platform: LocalVoicePlatform?) {
    private val audio = Mutex()
    var backgroundJob: Job? = null
    val synthesis = VoiceSlot(platform?.output, audio)
    val recognition = VoiceSlot(platform?.input, audio)

    fun close() {
        backgroundJob?.cancel()
        unload()
    }

    fun unload() {
        synthesis.unload()
        recognition.unload()
    }
}

private class VoiceStopped : CancellationException("Voice operation stopped")

internal sealed interface ModelUse

private data object Idle : ModelUse
private data object Releasing : ModelUse

internal class VoiceOperation(val owner: Any, private val job: Job) : ModelUse {
    val finish = MutableStateFlow(false)

    fun cancel() {
        job.cancel(VoiceStopped())
    }
}

internal class VoiceSlot<T : VoiceModel>(val model: T?, private val audio: Mutex) {
    private val use = MutableStateFlow<ModelUse>(Idle)

    private fun running(owner: Any): VoiceOperation? = (use.value as? VoiceOperation)?.takeIf { it.owner === owner }

    fun stop(owner: Any) {
        running(owner)?.finish?.update { true }
    }

    fun cancel(owner: Any) {
        running(owner)?.cancel()
    }

    fun unload(owner: Any? = null) {
        while (true) {
            val current = use.value
            if (current == Releasing) return
            if (current is VoiceOperation && owner != null && current.owner !== owner) return
            if (use.compareAndSet(current, Releasing)) {
                // An in-flight operation releases its own model after the native call returns.
                if (current is VoiceOperation) current.cancel() else release()
                return
            }
        }
    }

    private fun release() {
        try {
            model?.unload()
        } finally {
            use.update { Idle }
        }
    }

    suspend fun perform(owner: Any, action: suspend (T, VoiceOperation) -> Unit): SpeechResult =
        when (val result = safeRun { collectAudio(owner, action) }) {
            is Response.Success -> result.value
            is Response.Error -> SpeechResult.FAILED
        }

    suspend fun collectAudio(owner: Any, action: suspend (T, VoiceOperation) -> Unit): SpeechResult {
        val device = model?.takeIf { it.available } ?: return SpeechResult.UNAVAILABLE
        if (!audio.tryLock()) return SpeechResult.BUSY
        return try {
            coroutineScope {
                val operation = VoiceOperation(owner, currentCoroutineContext().job)
                if (!use.compareAndSet(Idle, operation)) return@coroutineScope SpeechResult.BUSY
                try {
                    action(device, operation)
                    SpeechResult.COMPLETED
                } finally {
                    if (!use.compareAndSet(operation, Idle)) release()
                }
            }
        } catch (ignored: VoiceStopped) {
            currentCoroutineContext().ensureActive()
            SpeechResult.CANCELLED
        } finally {
            audio.unlock()
        }
    }
}
