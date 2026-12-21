package ru.alarmtrade.specmp.feature.device.state.ui.presentation.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressScale
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox

internal const val HOLD_ACTION_TAG = "devicestate_hold_action"
private const val FILL_ALPHA = 0.16f

// Вид — CmpButton, жест — слой поверх: у самой кнопки клик срабатывает по тапу.
@Composable
internal fun HoldActionButton(
    text: String,
    holdDuration: HoldDuration,
    onFire: () -> Unit,
    modifier: Modifier = Modifier,
    fullWidth: Boolean = false,
    enabled: Boolean = true,
    buttonSize: CmpButtonSize = CmpButtonSize.L,
) {
    val hold = remember { HoldState() }
    val progress = holdProgress(hold, holdDuration.millis)
    val source = remember { MutableInteractionSource() }
    val fill = CmpTheme.colors.foregroundOnDarkPrimaryDefault.copy(alpha = FILL_ALPHA)
    val label = if (hold.hint) holdHint(holdDuration) else text
    CmpBox(modifier = modifier.then(if (fullWidth) Modifier.fillMaxWidth() else Modifier).cmpPressScale(source)) {
        CmpButton(
            text = label,
            onClick = {},
            type = CmpButtonType.Secondary,
            modifier = Modifier.clearAndSetSemantics {},
            enabled = enabled,
            size = buttonSize,
            fullWidth = fullWidth,
            maxLines = 2,
        )
        CmpBox(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(CmpRadius.buttons))
                .drawBehind {
                    if (progress > 0f) drawRect(fill, size = Size(size.width * progress, size.height))
                }
                .semantics { contentDescription = text }
                .holdToFire(
                    enabled = enabled,
                    millis = holdDuration.millis,
                    label = text,
                    state = hold,
                    interactionSource = source,
                    onFire = onFire,
                )
                .testTag(HOLD_ACTION_TAG),
        )
    }
}
