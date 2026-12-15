package ru.alarmtrade.specmp.core.ui.view.html

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HtmlDocumentTest {
    private val palette = HtmlPalette("#101010", "#fafafa", "#ff6600", "#333333", dark = true)

    @Test
    fun `document wraps html with base url and theme colors`() {
        val document = cmpHtmlDocument("<img src=\"/a.png\">", "https://host.ru/", palette)
        assertTrue("<base href=\"https://host.ru/\">" in document)
        assertTrue("background:#101010;color:#fafafa" in document)
        assertTrue("a{color:#ff6600}" in document)
        assertTrue("color-scheme:dark" in document)
        assertTrue(document.endsWith("<body><img src=\"/a.png\"></body></html>"))
    }

    @Test
    fun `base url is escaped`() {
        val document = cmpHtmlDocument("", "https://h\"x", palette.copy(dark = false))
        assertTrue("<base href=\"https://h&quot;x/\">" in document)
        assertTrue("color-scheme:light" in document)
    }

    @Test
    fun `css hex drops alpha`() {
        assertEquals("#0a0b0c", Color(0x800A0B0C).cssHex())
    }
}
