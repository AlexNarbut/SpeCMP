package ru.alarmtrade.specmp.feature.configurator.ui.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.configurator_common_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.configurator_detail_msg_empty
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateArea
import ru.alarmtrade.specmp.core.ui.view.state.CmpStatePlaque
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateScene
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ConfiguratorError
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.reason

/** Заголовок — общая фраза экрана [title], пояснение — причина из [error], без причины — [fallback]. */
@Suppress("LongParameterList")
@Composable
internal fun LoadErrorPlaque(
    error: ConfiguratorError,
    title: StringResource,
    fallback: StringResource,
    retrying: Boolean,
    onRetry: () -> Unit,
    scene: CmpStateScene = CmpStateScene.ErrorRemote,
    retryTag: String? = null,
) {
    CmpStatePlaque(
        scene = scene,
        onAction = onRetry,
        title = stringResource(title),
        text = error.reason() ?: stringResource(fallback),
        actionText = stringResource(Strings.string.configurator_common_btn_retry),
        actionLoading = retrying,
        actionModifier = retryTag?.let { Modifier.testTag(it) } ?: Modifier,
    )
}

/** Правая панель списка-деталей, пока ничего не выбрано. */
@Composable
internal fun SelectConfigurationPlaque() {
    CmpStateArea {
        CmpStatePlaque(
            scene = CmpStateScene.Empty,
            onAction = null,
            title = stringResource(Strings.string.configurator_detail_msg_empty),
            text = null,
        )
    }
}
