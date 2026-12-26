package ru.alarmtrade.specmp.feature.supportchat.presentation.screen.supportchat.subcomponents

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.supportchat_chat_error_history_title
import ru.alarmtrade.specmp.core.localization.resources.supportchat_common_btn_retry
import ru.alarmtrade.specmp.core.ui.error.message
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateArea
import ru.alarmtrade.specmp.core.ui.view.state.CmpStatePlaque
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateScene
import ru.alarmtrade.specmp.feature.supportchat.presentation.model.SupportChatError

/** Только когда ленты нет; ошибки последующей пагинации уходят тостом. */
@Composable
internal fun SupportChatErrorState(
    error: SupportChatError,
    retrying: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(Strings.string.supportchat_chat_error_history_title)
    val actionText = stringResource(Strings.string.supportchat_common_btn_retry)
    CmpStateArea(modifier = modifier, contentPadding = PaddingValues(vertical = CmpSpacing.space16)) {
        when (error) {
            is SupportChatError.Common -> CmpStatePlaque(
                scene = if (error.error is ApiError) CmpStateScene.ErrorRemote else CmpStateScene.ErrorLocal,
                onAction = onRetry,
                title = title,
                text = error.error.message(),
                actionText = actionText,
                actionLoading = retrying,
            )

            SupportChatError.HistoryUnavailable -> CmpStatePlaque(
                scene = CmpStateScene.ErrorRemote,
                onAction = onRetry,
                title = title,
                actionText = actionText,
                actionLoading = retrying,
            )
        }
    }
}
