package ru.alarmtrade.specmp.voicelab

import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt
import kotlin.time.TimeSource

private const val PROC_PIDTASKINFO = 4
private const val TASK_INFO_BYTES = 96
private const val RESIDENT = 1
private const val USER_TICKS = 2
private const val SYSTEM_TICKS = 3
private const val PERCENT = 100.0
private const val KIB = 1024L
private const val MIB = 1024.0 * KIB
private const val QUERY_WORKER = 0x0410
private const val WIN_COUNTER_BYTES = 72L
private const val WORKING_SET_OFFSET = 16L

@Suppress("FunctionNaming", "FunctionName")
private interface MacProcessApi : Library {
    fun proc_pidinfo(pid: Int, flavor: Int, arg: Long, buffer: LongArray, size: Int): Int

    fun mach_absolute_time(): Long
}

@Suppress("FunctionNaming", "FunctionName")
private interface WindowsProcessApi : Library {
    fun OpenProcess(access: Int, inherit: Int, pid: Int): Pointer?
    fun K32GetProcessMemoryInfo(process: Pointer, data: Pointer, size: Int): Int
    fun CloseHandle(process: Pointer): Int
}

private enum class EdgeModel { TTS, ASR }

internal class DesktopVoiceMetrics {
    private val os = System.getProperty("os.name")
    private val mac by lazy { Native.load("System", MacProcessApi::class.java) }
    private val windows by lazy { Native.load("kernel32", WindowsProcessApi::class.java) }
    private val origin = TimeSource.Monotonic.markNow()
    private val previous = mutableMapOf<EdgeModel, Reading>()

    fun sample(tts: Long?, asr: Long?) = VoiceSample(
        origin.elapsedNow().inWholeMilliseconds,
        measure(EdgeModel.TTS, tts),
        measure(EdgeModel.ASR, asr),
    )

    private fun measure(kind: EdgeModel, pid: Long?): Load? {
        val now = pid?.let { if (os.startsWith("Mac")) macReading(it) else processReading(it) }
        if (now == null) {
            previous.remove(kind)
            return null
        }
        val last = previous.put(kind, now)
        val cpu = if (last == null || last.pid != pid || last.at >= now.at) {
            0
        } else {
            (PERCENT * (now.ticks - last.ticks) / (now.at - last.at)).roundToInt().coerceAtLeast(0)
        }
        return Load((now.bytes / MIB).roundToInt(), cpu)
    }

    private fun macReading(pid: Long): Reading? {
        val info = LongArray(TASK_INFO_BYTES / Long.SIZE_BYTES)
        val count = mac.proc_pidinfo(pid.toInt(), PROC_PIDTASKINFO, 0, info, TASK_INFO_BYTES)
        if (count != TASK_INFO_BYTES) return null
        // proc_taskinfo counts Mach ticks, not nanoseconds on Apple Silicon.
        return Reading(pid, mac.mach_absolute_time(), info[USER_TICKS] + info[SYSTEM_TICKS], info[RESIDENT])
    }

    private fun processReading(pid: Long): Reading? {
        val process = ProcessHandle.of(pid).orElse(null) ?: return null
        val memory = if (os.startsWith("Windows")) windowsBytes(pid) else linuxBytes(pid)
        val cpu = process.info().totalCpuDuration().orElse(null)?.toNanos() ?: return null
        return Reading(pid, origin.elapsedNow().inWholeNanoseconds, cpu, memory ?: return null)
    }

    private fun windowsBytes(pid: Long): Long? {
        val process = windows.OpenProcess(QUERY_WORKER, 0, pid.toInt()) ?: return null
        return try {
            Memory(WIN_COUNTER_BYTES).use { data ->
                val result = windows.K32GetProcessMemoryInfo(process, data, WIN_COUNTER_BYTES.toInt())
                if (result != 0) data.getLong(WORKING_SET_OFFSET) else null
            }
        } finally {
            windows.CloseHandle(process)
        }
    }

    private fun linuxBytes(pid: Long): Long? = try {
        File("/proc/$pid/status").useLines { lines ->
            lines.firstOrNull { it.startsWith("VmRSS:") }
                ?.substringAfter(':')?.trim()?.substringBefore(' ')?.toLongOrNull()?.times(KIB)
        }
    } catch (ignored: IOException) {
        null
    }

    private data class Reading(val pid: Long, val at: Long, val ticks: Long, val bytes: Long)
}
