package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.subcomponents

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_list_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_list_btn_refresh
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_list_format_subtitle
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_list_title
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryActions
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryLayout
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryState

internal const val EVENT_HISTORY_REFRESH_TAG = "eventhistory_refresh"

private val SpinnerStroke = 2.dp

@Composable
internal fun EventHistoryHeader(state: EventHistoryState, actions: EventHistoryActions, layout: EventHistoryLayout) {
    CmpColumn(modifier = Modifier.fillMaxWidth()) {
        CmpTopAppBar(
            title = stringResource(Strings.string.eventhistory_list_title),
            subtitle = deviceSubtitle(state),
            navigationIcon = { BackButton(onClick = actions.onBack) },
            actions = { RefreshAction(state = state, onRefresh = actions.onRefresh, compact = layout.compact) },
        )
        CmpDivider(color = CmpTheme.colors.borderHighlight)
    }
}

@Composable
internal fun BackButton(onClick: () -> Unit) {
    CmpIconButton(
        onClick = onClick,
        icon = CmpIcons.ArrowBack,
        contentDescription = stringResource(Strings.string.eventhistory_list_a11y_back),
    )
}

@Composable
internal fun deviceSubtitle(state: EventHistoryState): String? {
    val name = state.deviceName
    val systemId = state.systemId
    return when {
        name != null && systemId != null ->
            stringResource(Strings.string.eventhistory_list_format_subtitle, name, systemId.toString())

        else -> name
    }
}

@Composable
private fun RefreshAction(state: EventHistoryState, onRefresh: () -> Unit, compact: Boolean) {
    val label = stringResource(Strings.string.eventhistory_list_btn_refresh)
    when {
        !compact -> CmpButton(
            text = label,
            onClick = onRefresh,
            type = CmpButtonType.Tertiary,
            size = CmpButtonSize.S,
            icon = CmpIcons.Refresh,
            enabled = state.canRefresh,
            loading = state.refreshing,
            uppercase = false,
            modifier = Modifier.testTag(EVENT_HISTORY_REFRESH_TAG),
        )

        state.refreshing -> CmpBox(modifier = Modifier.size(CmpSize.touchMin), contentAlignment = Alignment.Center) {
            CmpCircularProgressIndicator(modifier = Modifier.size(CmpSize.iconM), strokeWidth = SpinnerStroke)
        }

        else -> CmpIconButton(
            onClick = onRefresh,
            icon = CmpIcons.Refresh,
            contentDescription = label,
            enabled = state.canRefresh,
            modifier = Modifier.testTag(EVENT_HISTORY_REFRESH_TAG),
        )
    }
}
