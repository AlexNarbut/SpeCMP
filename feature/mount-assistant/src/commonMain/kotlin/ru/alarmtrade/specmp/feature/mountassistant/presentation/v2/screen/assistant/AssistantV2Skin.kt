package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.assistant

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.Dp
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.DockTile
import ru.alarmtrade.specmp.feature.mountassistant.presentation.model.DockUi
import ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.assistant.AssistantSkin
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.components.DockTiles
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.components.SearchResultsPanel
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.components.SearchRow
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.components.rememberKeyboardOpen

/** Раскладки ленты и пульта — общие с «Ассистентом» (`AssistantBody`); 2.0 меняет пульт, поиск и найденное. */
internal class AssistantV2Skin(private val keyboard: Boolean? = null) : AssistantSkin {
    @Composable
    override fun keyboardOpen(): Boolean {
        val open by rememberKeyboardOpen(keyboard)
        return open
    }

    @Composable
    override fun Tiles(
        dock: DockUi,
        firmwareVersion: String,
        onTile: (DockTile) -> Unit,
        carouselHeight: Dp?,
        horizontalPadding: Dp,
        rows: Boolean,
    ) = DockTiles(dock, firmwareVersion, onTile, carouselHeight, horizontalPadding, rows)

    @Composable
    override fun Search(
        query: String,
        onQueryChange: (String) -> Unit,
        onSubmit: () -> Unit,
        focusRequester: FocusRequester,
        horizontalPadding: Dp,
        onFocus: () -> Unit,
    ) = SearchRow(query, onQueryChange, onSubmit, focusRequester, horizontalPadding, onFocus)

    @Composable
    override fun Results(
        results: DockUi,
        query: String,
        firmwareVersion: String,
        onTile: (DockTile) -> Unit,
        onClose: () -> Unit,
        modifier: Modifier,
        dense: Boolean,
    ) = SearchResultsPanel(results, query, firmwareVersion, onTile, onClose, modifier, dense)
}
