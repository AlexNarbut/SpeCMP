package ru.alarmtrade.specmp.core.files

import java.awt.image.BufferedImage
import java.io.File
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.runBlocking
import ru.alarmtrade.specmp.core.files.FileChooserDriver.composed
import ru.alarmtrade.specmp.core.files.FileChooserDriver.dispatchers

class DesktopImagePickerReadTest {

    private val directory: File = Files.createTempDirectory("image-picker-read-test").toFile()

    @AfterTest
    fun tearDown() {
        directory.deleteRecursively()
    }

    @Test
    fun `dropped files are read in order, unreadable ones fail in place`() {
        val photo = File(directory, "photo.png").also { ImageIO.write(image(), "png", it) }
        val text = File(directory, "notes.txt").also { it.writeText("not an image") }
        val missing = File(directory, "missing.jpg")
        val picker = composed { rememberImagePicker(dispatchers) }

        val results = runBlocking { picker.read(listOf(photo, text, missing).map { it.absolutePath }) }

        assertEquals(3, results.size)
        val picked = assertIs<ImagePickResult.Picked>(results[0])
        assertEquals("photo.jpg", picked.image.name)
        assertIs<ImagePickResult.Failed>(results[1])
        assertIs<ImagePickResult.Failed>(results[2])
    }

    @Test
    fun `nothing dropped reads nothing`() {
        val picker = composed { rememberImagePicker(dispatchers) }

        assertEquals(emptyList(), runBlocking { picker.read(emptyList()) })
    }

    private fun image() = BufferedImage(40, 30, BufferedImage.TYPE_INT_RGB)
}
