package ru.alarmtrade.specmp.core.ui.view.text

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SimpleHtmlCheckTest {

    @Test
    fun `tags of the renderer are simple`() {
        assertTrue(
            isCmpSimpleHtml(
                "<P style=\"margin:0\">Текст<br/><B>жирный</B> <em>курсив</em> <u>и</u> " +
                    "<a href=\"https://x.ru\">ссылка</a></P><div><ul><li>1</li></ul><ol><li>2</li></ol></div>",
            ),
        )
        assertTrue(isCmpSimpleHtml("Просто текст без тегов"))
    }

    @Test
    fun `span and font are simple only without color`() {
        assertTrue(isCmpSimpleHtml("<span>a</span><font face=\"Arial\">b</font>"))
        assertFalse(isCmpSimpleHtml("<span style=\"COLOR: red\">a</span>"))
        assertFalse(isCmpSimpleHtml("<font color=\"#f00\">a</font>"))
    }

    @Test
    fun `images tables frames and headings are not simple`() {
        listOf(
            "<p>Схема</p><img src=\"/a.png\">",
            "<table><tr><td>1</td></tr></table>",
            "<iframe src=\"https://video\"></iframe>",
            "<h2>Заголовок</h2>",
            "<hr>",
            "<o:p></o:p>",
        ).forEach { assertFalse(isCmpSimpleHtml(it), it) }
    }

    @Test
    fun `comments and declarations are not simple`() {
        assertFalse(isCmpSimpleHtml("<!-- служебное --><p>текст</p>"))
        assertFalse(isCmpSimpleHtml("<!DOCTYPE html><p>текст</p>"))
    }

    @Test
    fun `plain text drops tags`() {
        assertEquals("Шаг\n• Снять", cmpHtmlPlainText("<p>Шаг</p><ul><li>Снять</li></ul>"))
    }
}
