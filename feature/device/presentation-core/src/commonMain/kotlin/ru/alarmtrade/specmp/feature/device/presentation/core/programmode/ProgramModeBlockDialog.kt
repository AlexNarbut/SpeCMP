package ru.alarmtrade.specmp.feature.device.presentation.core.programmode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlocker
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.deviceinteraction_block_btn_disarm
import ru.alarmtrade.specmp.core.localization.resources.deviceinteraction_block_btn_ok
import ru.alarmtrade.specmp.core.localization.resources.deviceinteraction_block_error_disarm
import ru.alarmtrade.specmp.core.localization.resources.deviceinteraction_block_item_armed
import ru.alarmtrade.specmp.core.localization.resources.deviceinteraction_block_item_engine
import ru.alarmtrade.specmp.core.localization.resources.deviceinteraction_block_item_ignition
import ru.alarmtrade.specmp.core.localization.resources.deviceinteraction_block_item_service
import ru.alarmtrade.specmp.core.localization.resources.deviceinteraction_block_msg_intro
import ru.alarmtrade.specmp.core.localization.resources.deviceinteraction_block_title
import ru.alarmtrade.specmp.core.localization.resources.deviceinteraction_pin_btn_cancel
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.icon.imageVector
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

private val DialogMaxWidth = 440.dp
private const val ITEM_MARK = "•  "

const val PROGRAM_MODE_BLOCK_TAG_PREFIX: String = "device_block"

@Composable
fun ProgramModeBlockDialog(
    state: ProgramModeBlockState,
    onDisarm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = PROGRAM_MODE_BLOCK_TAG_PREFIX,
) {
    CmpDialog(
        onDismissRequest = { if (!state.disarming) onDismiss() },
        modifier = modifier.widthIn(max = DialogMaxWidth).testTag(testTagPrefix),
        icon = CmpIcons.Warning.imageVector(),
        title = {
            CmpText(text = stringResource(Strings.string.deviceinteraction_block_title), style = CmpTextStyle.Headline1)
        },
        text = { BlockReasons(state = state, testTagPrefix = testTagPrefix) },
        dismissButton = if (state.canDisarm) {
            {
                CmpButton(
                    text = stringResource(Strings.string.deviceinteraction_pin_btn_cancel),
                    onClick = onDismiss,
                    enabled = !state.disarming,
                    type = CmpButtonType.Tertiary,
                    size = CmpButtonSize.S,
                    modifier = Modifier.testTag("${testTagPrefix}_cancel"),
                )
            }
        } else {
            null
        },
        confirmButton = {
            if (state.canDisarm) {
                CmpButton(
                    text = stringResource(Strings.string.deviceinteraction_block_btn_disarm),
                    onClick = onDisarm,
                    loading = state.disarming,
                    size = CmpButtonSize.S,
                    modifier = Modifier.testTag("${testTagPrefix}_disarm"),
                    type = CmpButtonType.Accent,
                )
            } else {
                CmpButton(
                    text = stringResource(Strings.string.deviceinteraction_block_btn_ok),
                    onClick = onDismiss,
                    size = CmpButtonSize.S,
                    modifier = Modifier.testTag("${testTagPrefix}_ok"),
                    type = CmpButtonType.Accent,
                )
            }
        },
    )
}

@Composable
private fun BlockReasons(state: ProgramModeBlockState, testTagPrefix: String) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        CmpText(
            text = stringResource(Strings.string.deviceinteraction_block_msg_intro),
            style = CmpTextStyle.Paragraph2,
        )
        CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
            ProgramModeBlocker.entries.filter { it in state.blockers }.forEach { blocker ->
                CmpText(text = ITEM_MARK + stringResource(blocker.text()), style = CmpTextStyle.Paragraph2)
            }
        }
        if (state.disarmFailed) {
            CmpText(
                text = stringResource(Strings.string.deviceinteraction_block_error_disarm),
                style = CmpTextStyle.Paragraph2,
                color = CmpTheme.colors.errorDefault,
                modifier = Modifier.testTag("${testTagPrefix}_error"),
            )
        }
    }
}

private fun ProgramModeBlocker.text(): StringResource = when (this) {
    ProgramModeBlocker.ARMED -> Strings.string.deviceinteraction_block_item_armed
    ProgramModeBlocker.IGNITION_ON -> Strings.string.deviceinteraction_block_item_ignition
    ProgramModeBlocker.ENGINE_RUNNING -> Strings.string.deviceinteraction_block_item_engine
    ProgramModeBlocker.SERVICE_MODE -> Strings.string.deviceinteraction_block_item_service
}
