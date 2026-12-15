package ru.alarmtrade.specmp.core.common.logging

import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.Writer
import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/**
 * Журнал в файлы каталога [directory]: строки пишет фоновый поток, вызывающий не ждёт диска. Файл — на запуск
 * (`<дата>_<время>.log`, при [maxFileBytes] — следующая часть), хранятся последние [keepFiles].
 */
class FileLog(
    private val directory: File,
    private val maxFileBytes: Long = DEFAULT_MAX_FILE_BYTES,
    private val keepFiles: Int = DEFAULT_KEEP_FILES,
    private val clock: Clock = Clock.systemDefaultZone(),
) : AutoCloseable {

    private val queue = LinkedBlockingQueue<String>(QUEUE_CAPACITY)

    private val baseName = LocalDateTime.now(clock).format(FILE_TIME)

    val file: File = File(directory, "$baseName$EXTENSION")

    private val thread = Thread(::drain, "file-log").apply { isDaemon = true }

    fun start(): FileLog = apply {
        directory.mkdirs()
        thread.start()
    }

    fun write(level: String, tag: String, message: String, throwable: Throwable?) {
        val time = LocalDateTime.now(clock).format(LINE_TIME)
        val line = buildString {
            append(time).append(' ').append(level).append('/').append(tag).append(": ").append(message).append('\n')
            throwable?.let { append(it.stackTraceToString()).append('\n') }
        }
        // Переполнение очереди (диск не успевает) — строка теряется: блокировать UI-поток журналом нельзя.
        queue.offer(line)
    }

    override fun close() {
        queue.offer(STOP, CLOSE_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
        thread.join(CLOSE_TIMEOUT_MILLIS)
    }

    private fun drain() {
        var part = 0
        var writer: Writer? = null
        var written = 0L
        try {
            var line = queue.take()
            while (line !== STOP) {
                if (writer == null || written >= maxFileBytes) {
                    writer?.close()
                    part++
                    val target = if (part == 1) file else File(directory, "$baseName-$part$EXTENSION")
                    written = target.length()
                    writer = FileOutputStream(target, true).bufferedWriter()
                    prune()
                }
                writer.write(line)
                written += line.length
                line = queue.poll() ?: run {
                    writer.flush()
                    queue.take()
                }
            }
        } catch (_: IOException) {
            queue.clear()
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } finally {
            writer?.close()
        }
    }

    private fun prune() {
        val files = directory.listFiles { candidate -> candidate.isFile && candidate.name.endsWith(EXTENSION) }
            ?: return
        files.sortedByDescending { it.lastModified() }.drop(keepFiles).forEach { it.delete() }
    }

    private companion object {
        const val DEFAULT_MAX_FILE_BYTES = 10L * 1024 * 1024
        const val DEFAULT_KEEP_FILES = 10
        const val QUEUE_CAPACITY = 10_000
        const val CLOSE_TIMEOUT_MILLIS = 2_000L
        const val EXTENSION = ".log"
        val STOP = String(charArrayOf())
        val FILE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss")
        val LINE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
    }
}

/** Каталог журналов desktop по правилам ОС: Windows `%LOCALAPPDATA%`, macOS `~/Library/Logs`, Linux XDG data. */
fun desktopLogDirectory(appName: String): File {
    val os = System.getProperty("os.name").orEmpty()
    val home = File(System.getProperty("user.home").orEmpty())
    return when {
        os.startsWith("Windows", ignoreCase = true) -> {
            val local = System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }?.let(::File)
                ?: File(home, "AppData/Local")
            File(File(local, appName), "logs")
        }

        os.startsWith("Mac", ignoreCase = true) -> File(home, "Library/Logs/$appName")

        else -> {
            val data = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }?.let(::File)
                ?: File(home, ".local/share")
            File(File(data, appName), "logs")
        }
    }
}
