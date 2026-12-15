package ru.alarmtrade.specmp.feature.communitymaps.presentation.components

import androidx.compose.foundation.focusable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_a11y_close
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons

/** Сочетания клавиш экранов раздела (desktop и физическая клавиатура планшета). */
internal enum class ScreenShortcut { CLOSE, SUBMIT, SAVE }

/** Esc — закрыть, Ctrl/Cmd+Enter — отправить, Ctrl/Cmd+S — сохранить сейчас. */
internal fun screenShortcut(key: Key, ctrlOrMeta: Boolean): ScreenShortcut? = when {
    key == Key.Escape -> ScreenShortcut.CLOSE
    ctrlOrMeta && (key == Key.Enter || key == Key.NumPadEnter) -> ScreenShortcut.SUBMIT
    ctrlOrMeta && key == Key.S -> ScreenShortcut.SAVE
    else -> null
}

/**
 * Клавиши экрана: фокус — на корень при показе (иначе нажатия без поля в фокусе никуда не придут); [onShortcut]
 * `true` — нажатие обработано. Esc — после вложенных (галерея закрывается раньше экрана), Ctrl/Cmd — до них
 * (многострочное поле не вставит перевод строки).
 */
@Composable
internal fun rememberScreenShortcuts(onShortcut: (ScreenShortcut) -> Boolean): Modifier {
    val focus = remember { FocusRequester() }
    val current by rememberUpdatedState(onShortcut)
    LaunchedEffect(focus) { focus.requestFocus() }
    return Modifier
        .focusRequester(focus)
        .focusable()
        .onPreviewKeyEvent { event -> event.shortcut()?.takeIf { it != ScreenShortcut.CLOSE }?.let(current) ?: false }
        .onKeyEvent { event -> event.shortcut()?.takeIf { it == ScreenShortcut.CLOSE }?.let(current) ?: false }
}

private fun KeyEvent.shortcut(): ScreenShortcut? =
    if (type == KeyEventType.KeyDown) screenShortcut(key, isCtrlPressed || isMetaPressed) else null

@Composable
internal fun rememberCloseOnEscape(onClose: () -> Unit): Modifier = rememberScreenShortcuts { shortcut ->
    if (shortcut == ScreenShortcut.CLOSE) onClose()
    shortcut == ScreenShortcut.CLOSE
}

/** «Назад» на отдельном экране, «Закрыть» — в панели справа от списка. */
@Composable
internal fun BackButton(inPane: Boolean, onClick: () -> Unit) {
    CmpIconButton(
        onClick = onClick,
        icon = if (inPane) CmpIcons.Close else CmpIcons.ArrowBack,
        contentDescription = stringResource(
            if (inPane) {
                Strings.string.communitymaps_common_a11y_close
            } else {
                Strings.string.communitymaps_common_a11y_back
            },
        ),
    )
}
