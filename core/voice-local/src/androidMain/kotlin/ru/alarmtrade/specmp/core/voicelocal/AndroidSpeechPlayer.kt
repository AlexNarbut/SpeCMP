package ru.alarmtrade.specmp.core.voicelocal

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val MS_PER_SECOND = 1000L
private const val OUTPUT_RATE = 24_000
private const val PLAYBACK_STEP_MS = 15L
private const val OUTPUT_GRACE_MS = 5_000L

internal suspend fun playSpeech(io: CoroutineDispatcher, pcm: ByteArray, started: () -> Unit) {
    val caller = coroutineContext.minusKey(Job)
    withContext(io) {
        val format = AudioFormat.Builder()
            .setSampleRate(OUTPUT_RATE)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .build()
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val track = AudioTrack.Builder()
            .setAudioFormat(format)
            .setAudioAttributes(attributes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size)
            .build()
        try {
            check(track.write(pcm, 0, pcm.size) == pcm.size)
            track.play()
            withContext(caller) { started() }
            val frames = pcm.size / Short.SIZE_BYTES
            val completed = withTimeoutOrNull(OUTPUT_GRACE_MS + frames * MS_PER_SECOND / OUTPUT_RATE) {
                while (track.playbackHeadPosition < frames) delay(PLAYBACK_STEP_MS)
            }
            checkNotNull(completed)
        } finally {
            track.release()
        }
    }
}
