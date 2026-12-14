package ru.alarmtrade.specmp.core.ui.view.menu

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

private val MenuItemMinHeight = 48.dp
private val MenuMinWidth = 260.dp
private val CheckSlot = 20.dp

/** Вызывать внутри контейнера якоря. */
@Composable
fun CmpDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // Compose desktop падает (RootNodeOwner is already disposed), если окно меню закрывается при измерении — когда
    // смена размера окна перестраивает экран и убирает якорь. Поэтому при смене размера меню убирается сразу.
    val windowSize = LocalWindowInfo.current.containerSize
    val openedAt = remember(expanded) { windowSize }
    val resized = expanded && openedAt != windowSize
    val dismiss by rememberUpdatedState(onDismissRequest)
    LaunchedEffect(resized) { if (resized) dismiss() }
    if (resized) return
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.defaultMinSize(minWidth = MenuMinWidth),
        content = content,
    )
}

@Composable
fun CmpDropdownMenuItem(text: String, onClick: () -> Unit, selected: Boolean, modifier: Modifier = Modifier) {
    DropdownMenuItem(
        text = { Text(text = text) },
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = MenuItemMinHeight),
        leadingIcon = {
            if (selected) {
                CmpIcon(icon = CmpIcons.Check, contentDescription = null, modifier = Modifier.size(CheckSlot))
            } else {
                Spacer(Modifier.size(CheckSlot))
            }
        },
    )
}

/** [supportingText] — вторая строка пункта (например, почему он неактивен). */
@Composable
fun CmpDropdownMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: CmpIcons? = null,
    enabled: Boolean = true,
    supportingText: String? = null,
) {
    DropdownMenuItem(
        text = {
            if (supportingText == null) {
                Text(text = text)
            } else {
                Column {
                    Text(text = text)
                    CmpText(
                        text = supportingText,
                        style = CmpTextStyle.Paragraph3,
                        color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                    )
                }
            }
        },
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = MenuItemMinHeight),
        enabled = enabled,
        leadingIcon = icon?.let { { CmpIcon(icon = it, contentDescription = null) } },
    )
}
