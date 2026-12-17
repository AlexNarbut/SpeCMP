package ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.eventhistory_details_msg_copied
import ru.alarmtrade.specmp.core.ui.navigation.CmpPushOverlay
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHost
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarTone
import ru.alarmtrade.specmp.core.ui.view.dialog.rememberCmpSnackbarHostState
import ru.alarmtrade.specmp.core.ui.view.divider.CmpVerticalDivider
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.core.ui.view.layout.cmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpTopBarBlur
import ru.alarmtrade.specmp.feature.device.eventhistory.domain.model.GeoPoint
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.coordinatesText
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.model.yandexMapsUrl
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.subcomponents.EventDetailsPanel
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.subcomponents.EventDetailsScreen
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.subcomponents.EventHistoryBody
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.subcomponents.EventHistoryHeader

@Immutable
internal data class EventHistoryActions(
    val onBack: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onLoadMore: () -> Unit = {},
    val onEventClick: (Int) -> Unit = {},
    val onSelectionClear: () -> Unit = {},
    val onOpenMap: (GeoPoint) -> Unit = {},
    val onCopyLocation: (GeoPoint) -> Unit = {},
)

/** Как показывать выбранное событие — по классу окна (решение владельца, ТЗ 0.16). */
internal enum class EventDetailsMode {
    /** Телефон: отдельный экран события поверх списка. */
    SCREEN,

    /** Высокое окно (планшет-портрет, раскладной): раскрытие строки на месте, колонка до 720 dp. */
    INLINE,

    /** Широкое окно (планшет и телефон в ландшафте): список слева, панель подробностей справа. */
    PANEL,
}

internal class EventHistoryLayout(val mode: EventDetailsMode, val listWidth: Dp) {
    val compact: Boolean get() = mode == EventDetailsMode.SCREEN
}

private val ListWidthLarge = 420.dp
private val ListWidthExpanded = 400.dp

/** Экран требует подключения по BLE; без связи остаётся на месте с плашкой (корень не перекрывает его). */
@Composable
fun EventHistoryEntry(onBack: () -> Unit) {
    val viewModel = koinViewModel<EventHistoryViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = rememberCmpSnackbarHostState()
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    @Suppress("DEPRECATION") // LocalClipboard требует платформенный ClipEntry; для текста хватает менеджера
    val clipboard = LocalClipboardManager.current
    val actions = remember(viewModel, onBack, clipboard, uriHandler) {
        EventHistoryActions(
            onBack = onBack,
            onRefresh = viewModel::onRefresh,
            onRetry = viewModel::onRetry,
            onLoadMore = viewModel::onLoadMore,
            onEventClick = viewModel::onEventClick,
            onSelectionClear = viewModel::onSelectionClear,
            onOpenMap = { point -> uriHandler.openUri(yandexMapsUrl(point)) },
            onCopyLocation = { point ->
                clipboard.setText(AnnotatedString(coordinatesText(point)))
                scope.launch {
                    snackbar.showSnackbar(
                        message = getString(Strings.string.eventhistory_details_msg_copied),
                        tone = CmpSnackbarTone.Success,
                    )
                }
            },
        )
    }
    EventHistoryContent(state = state, actions = actions, snackbar = snackbar)
}

@Composable
internal fun EventHistoryContent(
    state: EventHistoryState,
    actions: EventHistoryActions,
    snackbar: CmpSnackbarHostState = rememberCmpSnackbarHostState(),
    listState: LazyListState = rememberLazyListState(),
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val size = cmpWindowSize
        val layout = remember(size.widthClass) {
            val mode = when {
                size.atLeast(CmpWidthClass.Expanded) -> EventDetailsMode.PANEL
                size.atLeast(CmpWidthClass.Medium) -> EventDetailsMode.INLINE
                else -> EventDetailsMode.SCREEN
            }
            EventHistoryLayout(
                mode = mode,
                listWidth = if (size.atLeast(CmpWidthClass.Large)) ListWidthLarge else ListWidthExpanded,
            )
        }
        val overlay = if (layout.mode == EventDetailsMode.SCREEN) state.selectedEvent else null
        CmpPushOverlay(
            overlay = overlay,
            onBack = actions.onSelectionClear,
            base = { HistoryScaffold(state = state, actions = actions, layout = layout, listState = listState) },
        ) { event ->
            EventDetailsScreen(event = event, state = state, actions = actions)
        }
        CmpSnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        )
    }
}

@Composable
private fun HistoryScaffold(
    state: EventHistoryState,
    actions: EventHistoryActions,
    layout: EventHistoryLayout,
    listState: LazyListState,
) {
    CmpScaffold(
        topBar = { EventHistoryHeader(state = state, actions = actions, layout = layout) },
        topBarBlur = CmpTopBarBlur.Off,
    ) { padding ->
        val panel = layout.mode == EventDetailsMode.PANEL && state.items.isNotEmpty()
        if (panel) {
            CmpRow(modifier = Modifier.fillMaxSize().padding(padding)) {
                EventHistoryBody(
                    state = state,
                    actions = actions,
                    layout = layout,
                    listState = listState,
                    modifier = Modifier.width(layout.listWidth).fillMaxHeight(),
                )
                CmpVerticalDivider()
                EventDetailsPanel(
                    event = state.selectedEvent,
                    actions = actions,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                EventHistoryBody(
                    state = state,
                    actions = actions,
                    layout = layout,
                    listState = listState,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
