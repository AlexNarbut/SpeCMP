package ru.alarmtrade.specmp.core.ui.view.input

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlin.test.Test
import kotlin.test.assertEquals

class TextFieldSyncTest {
    private val emitted = mutableListOf<String>()

    private fun TextFieldSync.type(text: String) = onEdit(TextFieldValue(text, TextRange(text.length))) {
        emitted += it
    }

    @Test
    fun `late echo of an older value keeps typed text and cursor`() {
        val sync = TextFieldSync("+7")
        sync.type("+79")
        sync.type("+792")
        sync.sync("+7")
        sync.sync("+79")
        assertEquals(TextFieldValue("+792", TextRange(4)), sync.field)
        sync.sync("+792")
        assertEquals(TextFieldValue("+792", TextRange(4)), sync.field)
        assertEquals(listOf("+79", "+792"), emitted)
    }

    @Test
    fun `external change replaces text and puts cursor at the end`() {
        val sync = TextFieldSync("abc")
        sync.sync("")
        assertEquals(TextFieldValue("", TextRange(0)), sync.field)
        sync.sync("xyz")
        assertEquals(TextFieldValue("xyz", TextRange(3)), sync.field)
    }

    @Test
    fun `value trimmed by the caller wins over typed text`() {
        val sync = TextFieldSync("abcde")
        sync.type("abcdef")
        sync.type("abcdefg")
        sync.sync("abcdef")
        assertEquals(TextFieldValue("abcdefg", TextRange(7)), sync.field)
        sync.adopt("abcdef")
        assertEquals(TextFieldValue("abcdef", TextRange(6)), sync.field)
    }

    @Test
    fun `stale value before the echo does not reset typed text`() {
        val sync = TextFieldSync("")
        sync.type("1")
        sync.sync("")
        assertEquals(TextFieldValue("1", TextRange(1)), sync.field)
    }

    @Test
    fun `cursor move without text change is not emitted`() {
        val sync = TextFieldSync("12345")
        sync.onEdit(TextFieldValue("12345", TextRange(2))) { emitted += it }
        sync.sync("12345")
        assertEquals(TextRange(2), sync.field.selection)
        assertEquals(emptyList(), emitted)
    }

    @Test
    fun `typing in the middle keeps the cursor after the inserted char`() {
        val sync = TextFieldSync("+7926")
        sync.onEdit(TextFieldValue("+79126", TextRange(4))) { emitted += it }
        sync.sync("+7926")
        assertEquals(TextFieldValue("+79126", TextRange(4)), sync.field)
    }
}
