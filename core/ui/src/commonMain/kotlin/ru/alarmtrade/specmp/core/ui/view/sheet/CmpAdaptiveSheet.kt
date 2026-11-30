package ru.alarmtrade.specmp.core.ui.view.sheet

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.view.input.clearFocusOnTapOutside
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBreakpoints
import ru.alarmtrade.specmp.core.ui.view.surface.CmpSurface

/**
 * Лист, который на широком окне (от [CmpBreakpoints.Medium]) — по центру, шириной до [maxWidth], а на телефоне —
 * [CmpBottomSheet]. Класс берётся по всему окну: лист из узкой панели рядом со списком тоже встаёт по центру.
 */
@Composable
fun CmpAdaptiveSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = AdaptiveSheetMaxWidth,
    content: @Composable () -> Unit,
) {
    if (!rememberWideWindow()) {
        CmpBottomSheet(onDismissRequest = onDismissRequest, modifier = modifier, content = content)
        return
    }
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        CmpSurface(
            modifier = modifier
                .clearFocusOnTapOutside()
                .padding(CenteredMargin)
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
            shape = RoundedCornerShape(CmpRadius.sheet),
            color = CmpTheme.colors.backgroundPagePrimary,
            contentColor = CmpTheme.colors.foregroundOnDarkPrimaryDefault,
        ) {
            CmpBox(modifier = Modifier.padding(top = CenteredTopPadding)) { content() }
        }
    }
}

@Composable
private fun rememberWideWindow(): Boolean {
    val width = LocalWindowInfo.current.containerSize.width
    return with(LocalDensity.current) { width.toDp() } >= CmpBreakpoints.Medium
}

private val AdaptiveSheetMaxWidth = 560.dp
private val CenteredMargin = 24.dp
private val CenteredTopPadding = 16.dp
