package ru.alarmtrade.specmp.core.common.logging

import java.io.File
import java.nio.file.Files
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FileLogTest {

    private val directory: File = Files.createTempDirectory("file-log").toFile()

    private val clock = Clock.fixed(Instant.parse("2026-12-08T10:15:30.123Z"), ZoneOffset.UTC)

    @AfterTest
    fun cleanUp() {
        directory.deleteRecursively()
    }

    @Test
    fun `line has time with millis, level, tag, message and stack trace`() {
        val log = FileLog(directory, clock = clock).start()

        log.write("W", "DeviceSession", "reboot timeout", IllegalStateException("boom"))
        log.close()

        assertEquals("2026-12-08_10-15-30.log", log.file.name)
        val lines = log.file.readLines()
        assertEquals("2026-12-08 10:15:30.123 W/DeviceSession: reboot timeout", lines.first())
        assertTrue(lines[1].startsWith("java.lang.IllegalStateException: boom"))
    }

    @Test
    fun `full file continues in the next part`() {
        val log = FileLog(directory, maxFileBytes = 10, clock = clock).start()

        log.write("I", "Tag", "a", null)
        log.write("I", "Tag", "b", null)
        log.close()

        assertTrue(log.file.readText().contains("I/Tag: a"))
        assertTrue(File(directory, "2026-12-08_10-15-30-2.log").readText().contains("I/Tag: b"))
    }

    @Test
    fun `only the latest files are kept`() {
        repeat(OLD_FILES) { index ->
            File(directory, "old-$index.log").apply {
                writeText("old")
                setLastModified(index * 1_000L)
            }
        }
        val log = FileLog(directory, keepFiles = 3, clock = clock).start()

        log.write("I", "Tag", "new", null)
        log.close()

        val names = directory.list().orEmpty().sorted()
        assertEquals(listOf("2026-12-08_10-15-30.log", "old-3.log", "old-4.log"), names)
    }

    @Test
    fun `log directory follows the os conventions`() {
        val directory = desktopLogDirectory("Pandora Spec")

        assertTrue(directory.path.contains("Pandora Spec"))
    }

    private companion object {
        const val OLD_FILES = 5
    }
}
