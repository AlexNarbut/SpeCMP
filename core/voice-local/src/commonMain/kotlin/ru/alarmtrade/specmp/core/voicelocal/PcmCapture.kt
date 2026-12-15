package ru.alarmtrade.specmp.core.voicelocal

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.takeWhile

private const val MIC_BUFFER_FRAMES = 250
private const val TICK_BYTES = TICK_MS * BYTES_PER_MS

internal suspend fun Flow<ByteArray>.recordPcm(keepRecording: suspend (Long) -> Boolean): ByteArray {
    val bytes = ByteArray(MAX_RECORD_MS * BYTES_PER_MS)
    var size = 0
    takeWhile { frame ->
        val recording = keepRecording(size.toLong() / BYTES_PER_MS)
        if (recording) {
            val count = minOf(frame.size, bytes.size - size)
            frame.copyInto(bytes, size, 0, count)
            size += count
        }
        recording && size < bytes.size
    }.collect {}
    return bytes.copyOf(size)
}

internal fun Flow<ByteArray>.detectPulses(tick: suspend (ByteArray) -> Pulse): Flow<Pulse> = flow {
    val packet = ByteArray(1 + TICK_BYTES)
    packet[0] = 1
    var position = 1
    // Buffer the microphone only. Decoding must finish before the next tick replaces the current phrase.
    this@detectPulses.buffer(MIC_BUFFER_FRAMES).collect { frame ->
        var offset = 0
        while (offset < frame.size) {
            val count = minOf(frame.size - offset, packet.size - position)
            frame.copyInto(packet, position, offset, offset + count)
            offset += count
            position += count
            if (position == packet.size) {
                emit(tick(packet))
                packet[0] = 0
                position = 1
            }
        }
    }
}
