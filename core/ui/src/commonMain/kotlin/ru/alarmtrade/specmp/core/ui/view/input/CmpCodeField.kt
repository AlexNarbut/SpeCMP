package ru.alarmtrade.specmp.core.ui.view.input

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

/**
 * Код/PIN по ячейкам (kit InputDigit): 56×72, цифра Title1, [secure] — точки; не-цифры и лишнее отбрасываются.
 * Тап по ячейке выбирает её: цифра заменяет символ в ней, выделение уходит вправо; вставка из буфера заменяет код.
 */
@Composable
fun CmpCodeField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    clearContentDescription: String,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    length: Int = 4,
    isError: Boolean = false,
    secure: Boolean = false,
    enabled: Boolean = true,
    showClear: Boolean = true,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val keyboard = LocalSoftwareKeyboardController.current
    var edit by remember { mutableStateOf(CodeEdit(value, defaultCodeCell(value, length)), neverEqualPolicy()) }
    val cell = if (edit.text == value) edit.cell else defaultCodeCell(value, length)
    // Несколько событий ввода до рекомпозиции: буфер поля уже ушёл вперёд от value, разницу считаем от него.
    val unapplied = remember { UnappliedCodeInput() }
    SideEffect { unapplied.shown = null }
    Row(
        modifier = modifier.keepFocusOnTap().alpha(if (enabled) 1f else DISABLED_ALPHA),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicTextField(
            // Каретка всегда в конце: по разнице со старым текстом видно, набрали цифру или стёрли.
            value = TextFieldValue(value, TextRange(value.length)),
            onValueChange = { input ->
                val base = edit.takeIf { unapplied.shown != null } ?: CodeEdit(value, cell)
                val next = editCode(base.text, base.cell, input.text, length, shown = unapplied.shown ?: value)
                unapplied.shown = input.text
                edit = next
                if (next.text != value) onValueChange(next.text)
            },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = keyboardActions,
            interactionSource = interaction,
            modifier = fieldModifier
                .focusRequester(focusRequester)
                .semantics { contentDescription = label },
            decorationBox = { _ ->
                Row(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
                    repeat(length) { index ->
                        val digit = value.getOrNull(index)?.toString().orEmpty()
                        CodeCell(
                            text = if (secure && digit.isNotEmpty()) SECURE_DOT else digit,
                            active = focused && index == cell,
                            isError = isError,
                            enabled = enabled,
                            onTap = {
                                edit = CodeEdit(value, min(index, defaultCodeCell(value, length)))
                                focusRequester.requestFocus()
                                keyboard?.show()
                            },
                        )
                    }
                }
            },
        )
        if (showClear && enabled && value.isNotEmpty()) {
            CmpIconButton(
                onClick = {
                    onValueChange("")
                    focusRequester.requestFocus()
                },
                icon = CmpIcons.Close,
                contentDescription = clearContentDescription,
            )
        }
    }
}

@Composable
private fun CodeCell(text: String, active: Boolean, isError: Boolean, enabled: Boolean, onTap: () -> Unit) {
    val colors = CmpTheme.colors
    val currentOnTap by rememberUpdatedState(onTap)
    val borderColor = when {
        isError -> colors.errorDefault
        active -> colors.borderFocus
        else -> colors.borderLight
    }
    Box(
        modifier = Modifier
            .size(width = DigitWidth, height = CmpSize.codeCell)
            .background(
                color = if (active) colors.backgroundSurfaceHighlight else colors.backgroundSurfaceUltraHighlight,
                shape = RoundedCornerShape(CmpRadius.inputs),
            )
            .border(
                width = if (isError || active) ActiveBorder else CmpBorderWidth.inputs,
                color = borderColor,
                shape = RoundedCornerShape(CmpRadius.inputs),
            )
            .then(
                if (enabled) {
                    // Тап потребляется здесь и до поля не доходит: фокус и клавиатуру запрашивает onTap.
                    Modifier.pointerInput(Unit) { detectTapGestures(onTap = { currentOnTap() }) }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        CmpText(text = text, style = CmpTextStyle.Title1, color = colors.foregroundOnDarkPrimaryDefault)
    }
}

internal data class CodeEdit(val text: String, val cell: Int)

internal fun defaultCodeCell(text: String, length: Int): Int = min(text.length, length - 1)

private class UnappliedCodeInput {
    var shown: String? = null
}

/** [shown] — текст в поле до этого ввода: по разнице с [input] видно, набрали цифру, стёрли или вставили. */
internal fun editCode(text: String, cell: Int, input: String, length: Int, shown: String = text): CodeEdit {
    val start = CodeEdit(text, cell.coerceIn(0, defaultCodeCell(text, length)))
    val added = input.removePrefix(shown)
    return when {
        input.length < shown.length -> (input.length until shown.length).fold(start) { edit, _ -> edit.erase() }
        !input.startsWith(shown) -> pastedCode(input, length) ?: CodeEdit("", 0)
        added.length > 1 -> pastedCode(added, length) ?: start
        else -> added.filter(Char::isDigit).fold(start) { edit, digit -> edit.type(digit, length) }
    }
}

private fun pastedCode(pasted: String, length: Int): CodeEdit? = pasted
    .filter(Char::isDigit)
    .take(length)
    .takeIf(String::isNotEmpty)
    ?.let { CodeEdit(it, defaultCodeCell(it, length)) }

private fun CodeEdit.type(digit: Char, length: Int): CodeEdit {
    val typed = when {
        cell < text.length -> text.replaceRange(cell, cell + 1, digit.toString())
        text.length < length -> text + digit
        else -> text
    }
    return CodeEdit(typed, min(cell + 1, defaultCodeCell(typed, length)))
}

private fun CodeEdit.erase(): CodeEdit = when {
    text.isEmpty() -> this
    cell >= text.length -> text.dropLast(1).let { CodeEdit(it, it.length) }
    else -> text.removeRange(cell, cell + 1).let { CodeEdit(it, if (cell >= it.length) cell else max(cell - 1, 0)) }
}

private val DigitWidth = 56.dp
private val ActiveBorder = 2.dp
private const val SECURE_DOT = "•"
private const val DISABLED_ALPHA = 0.4f
