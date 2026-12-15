package ru.alarmtrade.specmp.core.voicelocal

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

class PcmCaptureTest {
    @Test
    fun manualStopKeepsOnlyAcceptedFrames() = runTest {
        val audio = flowOf(ByteArray(640) { 1 }, ByteArray(640) { 2 }).recordPcm { it < 20 }
        assertContentEquals(ByteArray(640) { 1 }, audio)
    }

    @Test
    fun recordingHasBoundedSizeEvenForOversizedFrames() = runTest {
        val limit = MAX_RECORD_MS * BYTES_PER_MS
        assertEquals(limit, flowOf(ByteArray(limit + 20)).recordPcm { true }.size)
    }

    @Test
    fun detectionReassemblesArbitraryBuffersAndResetsOnlyFirstTick() = runTest {
        val size = TICK_MS * BYTES_PER_MS
        val frames = ByteArray(size * 2 + 3) { it.toByte() }
        val packets = mutableListOf<ByteArray>()
        val stream = flowOf(frames.copyOfRange(0, 27), frames.copyOfRange(27, frames.size))
        stream.detectPulses { packet ->
            packets.add(packet.copyOf())
            Pulse.SPEAKING
        }.collect()
        assertEquals(2, packets.size)
        assertContentEquals(byteArrayOf(1) + frames.copyOfRange(0, size), packets[0])
        assertContentEquals(byteArrayOf(0) + frames.copyOfRange(size, size * 2), packets[1])
    }
}
