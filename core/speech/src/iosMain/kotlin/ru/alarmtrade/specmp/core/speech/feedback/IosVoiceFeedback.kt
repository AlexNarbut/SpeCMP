@file:OptIn(ExperimentalForeignApi::class)

package ru.alarmtrade.specmp.core.speech.feedback

import kotlin.coroutines.resume
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.UIntVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.AVFAudio.AVAudioSession
import platform.AudioToolbox.AudioServicesCreateSystemSoundID
import platform.AudioToolbox.AudioServicesPlaySystemSoundWithCompletion
import platform.CoreFoundation.CFRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.dataWithBytes
import platform.Foundation.writeToFile
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType
import ru.alarmtrade.specmp.core.common.getValueIfSuccess
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.speech.VoiceFeedback
import ru.alarmtrade.specmp.core.speech.VoiceFeedbackCue

/**
 * Тон — системный звук (`AudioServices`): идёт мимо аудиосессии голосового модуля SDK (её категорию не трогаем) и
 * сам молчит на беззвучном режиме. Вибрация — генераторы отклика UIKit.
 */
internal class IosVoiceFeedback : VoiceFeedback {

    private val sounds = mutableMapOf<VoiceFeedbackCue, UInt>()
    private var recordingAllowed = false

    override val canVibrate: Boolean = true

    override suspend fun play(cue: VoiceFeedbackCue, sound: Boolean, vibration: Boolean) {
        val id = withContext(Dispatchers.Main) {
            allowDuringRecording()
            if (vibration) safeRun { vibrate(cue) }
            if (sound) safeRun { soundOf(cue) }.getValueIfSuccess() else null
        } ?: return
        suspendCancellableCoroutine { continuation ->
            AudioServicesPlaySystemSoundWithCompletion(id) { if (continuation.isActive) continuation.resume(Unit) }
        }
    }

    // Пока сессия SDK пишет микрофон, iOS глушит системные звуки и вибрацию; флаг не меняет категорию сессии.
    private fun allowDuringRecording() {
        if (recordingAllowed) return
        recordingAllowed = AVAudioSession.sharedInstance().setAllowHapticsAndSystemSoundsDuringRecording(true, null)
    }

    private fun vibrate(cue: VoiceFeedbackCue) = when (cue) {
        VoiceFeedbackCue.RECORDING_STARTED, VoiceFeedbackCue.RECORDING_ENDED ->
            UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight).impactOccurred()

        VoiceFeedbackCue.UNDERSTOOD ->
            UINotificationFeedbackGenerator()
                .notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)

        VoiceFeedbackCue.ERROR ->
            UINotificationFeedbackGenerator()
                .notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeError)
    }

    private fun soundOf(cue: VoiceFeedbackCue): UInt? = sounds[cue] ?: createSound(cue)?.also { sounds[cue] = it }

    private fun createSound(cue: VoiceFeedbackCue): UInt? {
        val path = NSTemporaryDirectory() + "voice_cue_${cue.name.lowercase()}.wav"
        val bytes = wav(cueSamples(cue), CUE_SAMPLE_RATE)
        val written = bytes.usePinned { pinned ->
            NSData.dataWithBytes(pinned.addressOf(0), bytes.size.toULong()).writeToFile(path, atomically = true)
        }
        if (!written) return null
        val url = CFBridgingRetain(NSURL.fileURLWithPath(path)) ?: return null
        return try {
            memScoped {
                val id = alloc<UIntVar>()
                val status = AudioServicesCreateSystemSoundID(url.reinterpret(), id.ptr)
                if (status == 0) id.value else null
            }
        } finally {
            CFRelease(url)
        }
    }
}

private const val WAV_HEADER_SIZE = 44
private const val RIFF_PREAMBLE_SIZE = 8
private const val FMT_CHUNK_SIZE = 16
private const val PCM_FORMAT = 1
private const val MONO = 1
private const val INT_BYTES = 4
private const val SHORT_BYTES = 2

/** PCM 16 бит моно в WAV: системный звук iOS читает только файл. */
internal fun wav(samples: ShortArray, sampleRate: Int): ByteArray {
    val dataSize = samples.size * Short.SIZE_BYTES
    val out = ByteArray(WAV_HEADER_SIZE + dataSize)
    var offset = 0
    fun text(value: String) = value.forEach { out[offset++] = it.code.toByte() }
    fun int(value: Int, bytes: Int) = repeat(bytes) { out[offset++] = (value shr (it * Byte.SIZE_BITS)).toByte() }
    text("RIFF")
    int(WAV_HEADER_SIZE - RIFF_PREAMBLE_SIZE + dataSize, INT_BYTES)
    text("WAVE")
    text("fmt ")
    int(FMT_CHUNK_SIZE, INT_BYTES)
    int(PCM_FORMAT, SHORT_BYTES)
    int(MONO, SHORT_BYTES)
    int(sampleRate, INT_BYTES)
    int(sampleRate * Short.SIZE_BYTES, INT_BYTES)
    int(Short.SIZE_BYTES, SHORT_BYTES)
    int(Short.SIZE_BITS, SHORT_BYTES)
    text("data")
    int(dataSize, INT_BYTES)
    samples.forEach { int(it.toInt(), SHORT_BYTES) }
    return out
}
