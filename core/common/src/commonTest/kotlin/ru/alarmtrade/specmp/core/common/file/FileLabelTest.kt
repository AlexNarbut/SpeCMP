package ru.alarmtrade.specmp.core.common.file

import kotlin.test.Test
import kotlin.test.assertEquals

class FileLabelTest {

    @Test
    fun titleWins() {
        assertEquals("Схема", fileLabel(" Схема ", "dx-90-key.pdf", "https://host/a.pdf"))
    }

    @Test
    fun nameWhenTitleBlank() {
        assertEquals("Схема.jpg", fileLabel("", "Схема.jpg", "https://host/x.jpg"))
    }

    @Test
    fun decodedUrlNameWhenNoTitleAndName() {
        assertEquals("Схема.jpg", fileLabel(" ", "", "https://host/data/%D0%A1%D1%85%D0%B5%D0%BC%D0%B0.jpg?v=1"))
    }

    @Test
    fun brokenEncodingStaysAsIs() {
        assertEquals("a%2.pdf", fileLabel("", "", "https://host/a%2.pdf"))
        assertEquals("a%zz.pdf", fileLabel("", "", "https://host/a%zz.pdf"))
    }

    @Test
    fun plainNameAndTrailingSlash() {
        assertEquals("file.pdf", fileLabel("", "", "https://host/dir/file.pdf#page=2"))
        assertEquals("dir", fileLabel("", "", "https://host/dir/"))
    }
}
