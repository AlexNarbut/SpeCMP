package ru.alarmtrade.specmp.core.ui.view.sheet

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.view.input.clearFocusOnTapOutside

/**
 * Лист снизу. Закрыть его с анимацией из кода — [visible] `false`: лист уезжает вниз, затем [onHide], и вызывающий
 * убирает его из композиции (обратно тот же лист не показывается).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CmpBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Unspecified,
    visible: Boolean = true,
    onHide: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentOnHide by rememberUpdatedState(onHide)
    LaunchedEffect(visible, sheetState) {
        if (!visible) {
            sheetState.hide()
            currentOnHide()
        }
    }
    ModalBottomSheet(
        // «Назад» или тап мимо листа, пока он уезжает, перехватывают анимацию — итог тот же.
        onDismissRequest = if (visible) onDismissRequest else onHide,
        modifier = modifier.clearFocusOnTapOutside(),
        sheetState = sheetState,
        sheetGesturesEnabled = visible,
        containerColor = if (containerColor == Color.Unspecified) {
            CmpTheme.colors.backgroundPagePrimary
        } else {
            containerColor
        },
        contentColor = CmpTheme.colors.foregroundOnDarkPrimaryDefault,
        shape = RoundedCornerShape(topStart = CmpRadius.sheet, topEnd = CmpRadius.sheet),
        scrimColor = CmpTheme.colors.backgroundOverlay,
        tonalElevation = 0.dp,
        content = { content() },
    )
}
