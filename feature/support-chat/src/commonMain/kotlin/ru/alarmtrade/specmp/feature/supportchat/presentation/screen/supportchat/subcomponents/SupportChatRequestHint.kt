package ru.alarmtrade.specmp.feature.supportchat.presentation.screen.supportchat.subcomponents

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.supportchat_chat_a11y_hide_hint
import ru.alarmtrade.specmp.core.localization.resources.supportchat_chat_a11y_request_hint
import ru.alarmtrade.specmp.core.localization.resources.supportchat_chat_btn_request
import ru.alarmtrade.specmp.core.localization.resources.supportchat_chat_msg_request_hint
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle

internal const val SUPPORT_CHAT_REQUEST_HINT_TAG = "supportchat_request_hint"
internal const val SUPPORT_CHAT_REQUEST_HINT_OPEN_TAG = "supportchat_request_hint_open"
internal const val SUPPORT_CHAT_REQUEST_HINT_HIDE_TAG = "supportchat_request_hint_hide"

@Composable
internal fun SupportChatRequestHint(
    onOpenRequest: () -> Unit,
    onHide: () -> Unit,
    contentMaxWidth: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = CmpTheme.colors
    val noteLabel = stringResource(Strings.string.supportchat_chat_a11y_request_hint)
    CmpColumn(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.backgroundSurfaceCard)
            .testTag(SUPPORT_CHAT_REQUEST_HINT_TAG)
            .semantics {
                isTraversalGroup = true
                contentDescription = noteLabel
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CmpRow(
            modifier = Modifier
                .widthIn(max = contentMaxWidth)
                .fillMaxWidth()
                .padding(
                    start = CmpSpacing.space16,
                    top = CmpSpacing.space8,
                    end = CmpSpacing.space4,
                    bottom = CmpSpacing.space4,
                ),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            verticalAlignment = Alignment.Top,
        ) {
            CmpIcon(
                icon = CmpIcons.Call,
                contentDescription = null,
                tint = colors.foregroundOnDarkSecondaryDefault,
                modifier = Modifier.padding(top = CmpSpacing.space4),
            )
            CmpColumn(modifier = Modifier.weight(1f)) {
                CmpText(
                    text = stringResource(Strings.string.supportchat_chat_msg_request_hint),
                    style = CmpTextStyle.Paragraph2,
                    color = colors.foregroundOnDarkPrimaryDefault,
                    modifier = Modifier.padding(top = CmpSpacing.space4),
                )
                CmpButton(
                    text = stringResource(Strings.string.supportchat_chat_btn_request),
                    onClick = onOpenRequest,
                    type = CmpButtonType.Tertiary,
                    size = CmpButtonSize.S,
                    icon = CmpIcons.Call,
                    modifier = Modifier
                        .offset(x = -CmpSpacing.space12)
                        .testTag(SUPPORT_CHAT_REQUEST_HINT_OPEN_TAG),
                )
            }
            CmpIconButton(
                onClick = onHide,
                icon = CmpIcons.Close,
                contentDescription = stringResource(Strings.string.supportchat_chat_a11y_hide_hint),
                modifier = Modifier
                    .offset(y = -CmpSpacing.space4)
                    .testTag(SUPPORT_CHAT_REQUEST_HINT_HIDE_TAG),
            )
        }
        CmpDivider()
    }
}
