package ru.alarmtrade.specmp.core.ui.view.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.delay

// Строковый TextField на кадре до прихода значения из ViewModel показывает старый текст и обрезает
// курсор по нему; на iOS клавиатура получает этот откат — курсор остаётся перед введённым символом.
// Поэтому текст и курсор живут в поле, а значение снаружи принимается, только когда оно изменилось.
@Stable
internal class TextFieldSync(initial: String, selectAll: Boolean = false) {
    var field by mutableStateOf(
        TextFieldValue(initial, TextRange(if (selectAll) 0 else initial.length, initial.length)),
    )
        private set

    private var lastExternal = initial
    private val pending = ArrayDeque<String>()

    fun onEdit(edited: TextFieldValue, emit: (String) -> Unit) {
        val textChanged = edited.text != field.text
        field = edited
        if (textChanged) {
            pending.addLast(edited.text)
            if (pending.size > MAX_PENDING) pending.removeFirst()
            emit(edited.text)
        }
    }

    fun sync(external: String) {
        if (external == lastExternal) return
        lastExternal = external
        if (external == field.text) {
            pending.clear()
            return
        }
        val echo = pending.indexOf(external)
        if (echo >= 0) {
            repeat(echo + 1) { pending.removeFirst() }
            return
        }
        adopt(external)
    }

    fun adopt(external: String) {
        pending.clear()
        lastExternal = external
        if (field.text != external) field = TextFieldValue(external, TextRange(external.length))
    }

    private companion object {
        const val MAX_PENDING = 32
    }
}

@Composable
internal fun rememberTextFieldSync(value: String, selectAll: Boolean = false): TextFieldSync {
    val sync = remember { TextFieldSync(value, selectAll) }
    sync.sync(value)
    val fieldText = sync.field.text
    // Правку, которую вызывающий отклонил (значение не изменилось), откатываем, когда эхо так и не пришло.
    LaunchedEffect(sync, value, fieldText) {
        if (value != fieldText) {
            delay(REJECTED_EDIT_TIMEOUT_MS)
            sync.adopt(value)
        }
    }
    return sync
}

private const val REJECTED_EDIT_TIMEOUT_MS = 300L
