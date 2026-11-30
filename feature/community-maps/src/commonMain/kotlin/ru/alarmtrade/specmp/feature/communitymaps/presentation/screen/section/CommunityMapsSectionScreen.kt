package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.section

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_maps_title_screen
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_btn_new
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_section_a11y_needs_action
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_section_label_tab_maps
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_section_label_tab_requests
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpFloatingActionButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHost
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.core.ui.view.layout.cmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTabItem
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTabRow
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.CommunityMapsTab
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsBody
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsState
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsActions
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsBody
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsState

/**
 * Раздел «Народные карты»: вкладки «Карты» и «Мои заявки» (на ней — счётчик требующих действия).
 * «Новая заявка» на телефоне — FAB, от Medium — кнопка над списком.
 */
@Suppress("LongParameterList") // две вкладки со своими state и действиями
@Composable
internal fun CommunityMapsSectionScreen(
    tab: CommunityMapsTab,
    onTabSelect: (CommunityMapsTab) -> Unit,
    maps: CommunityMapsState,
    mapsActions: CommunityMapsActions,
    requests: MapRequestsState,
    requestsActions: MapRequestsActions,
    snackbar: CmpSnackbarHostState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    listPane: Boolean = false,
    selected: SectionDetail? = null,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wide = listPane || cmpWindowSize.atLeast(CmpWidthClass.Medium)
        val onCreate = requestsActions.onCreate
        val showFab = !wide && tab == CommunityMapsTab.REQUESTS && onCreate != null && requests.hasRequests
        CmpScaffold(
            topBar = { TopBar(tab, onTabSelect, requests.needsActionCount, onBack) },
            snackbarHost = { CmpSnackbarHost(hostState = snackbar) },
            floatingActionButton = { if (showFab && onCreate != null) NewRequestFab(onCreate) },
        ) { padding ->
            when (tab) {
                CommunityMapsTab.MAPS -> CommunityMapsBody(
                    state = maps,
                    actions = mapsActions,
                    showVehicle = true,
                    contentPadding = padding,
                    selectedMapId = selected.mapId,
                )

                CommunityMapsTab.REQUESTS -> MapRequestsBody(
                    state = requests,
                    actions = requestsActions,
                    wide = wide,
                    contentPadding = padding,
                    selectedId = selected.requestId,
                )
            }
        }
    }
}

@Composable
private fun TopBar(
    tab: CommunityMapsTab,
    onTabSelect: (CommunityMapsTab) -> Unit,
    needsAction: Int,
    onBack: () -> Unit,
) {
    val tabs = CommunityMapsTab.entries
    val badgeDescription = stringResource(Strings.string.communitymaps_section_a11y_needs_action, needsAction)
    CmpColumn {
        CmpTopAppBar(
            title = stringResource(Strings.string.communitymaps_maps_title_screen),
            navigationIcon = {
                CmpIconButton(
                    onClick = onBack,
                    icon = CmpIcons.ArrowBack,
                    contentDescription = stringResource(Strings.string.communitymaps_common_a11y_back),
                )
            },
        )
        CmpTabRow(
            selectedTabIndex = tabs.indexOf(tab),
            tabs = listOf(
                CmpTabItem(title = stringResource(Strings.string.communitymaps_section_label_tab_maps)),
                CmpTabItem(
                    title = stringResource(Strings.string.communitymaps_section_label_tab_requests),
                    badge = if (needsAction > 0) {
                        { NeedsActionBadge(needsAction, badgeDescription) }
                    } else {
                        null
                    },
                ),
            ),
            onTabSelect = { onTabSelect(tabs[it]) },
            modifier = Modifier.testTag(CommunityMapsTags.TABS),
        )
    }
}

/** Счётчик «Требуют действия» на вкладке: тон warning, как в макете. */
@Composable
private fun NeedsActionBadge(count: Int, description: String) {
    val colors = CmpTheme.colors
    CmpBox(
        modifier = Modifier
            .semantics { contentDescription = description }
            .defaultMinSize(minWidth = BadgeSize, minHeight = BadgeSize)
            .background(colors.warningDefault, CircleShape)
            .padding(horizontal = CmpSpacing.space4),
        contentAlignment = Alignment.Center,
    ) {
        CmpText(text = count.toString(), style = CmpTextStyle.Additional0, color = colors.staticWhite)
    }
}

@Composable
private fun NewRequestFab(onCreate: () -> Unit) {
    CmpFloatingActionButton(onClick = onCreate, modifier = Modifier.testTag(CommunityMapsTags.NEW_REQUEST)) {
        CmpRow(
            modifier = Modifier.padding(start = FabPaddingStart, end = FabPaddingEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        ) {
            CmpIcon(icon = CmpIcons.Add, contentDescription = null, modifier = Modifier.size(CmpSize.iconM))
            CmpText(
                text = stringResource(Strings.string.communitymaps_requests_btn_new),
                style = CmpTextStyle.Headline3,
            )
        }
    }
}

private val MapRequestsState.hasRequests: Boolean
    get() = (requests as? LCEState.Content)?.content?.isEmpty == false

private val BadgeSize = 24.dp
private val FabPaddingStart = 18.dp
private val FabPaddingEnd = 22.dp
