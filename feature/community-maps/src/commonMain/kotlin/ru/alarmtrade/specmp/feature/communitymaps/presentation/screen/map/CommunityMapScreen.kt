package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_map_a11y_photo
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_map_error_load
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_map_title_photos
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_map_title_screen
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.image.CmpGalleryImage
import ru.alarmtrade.specmp.core.ui.view.image.CmpImageGallery
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpWidthClass
import ru.alarmtrade.specmp.core.ui.view.layout.cmpWindowSize
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateBox
import ru.alarmtrade.specmp.core.ui.view.state.CmpStateTone
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.mapMeta
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.reason
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.subcomponents.MapFileRow
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.subcomponents.MapPhotoFigure
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.subcomponents.MapVehicleRow

@Composable
internal fun CommunityMapScreen(state: CommunityMapState, actions: CommunityMapActions, modifier: Modifier = Modifier) {
    CmpScaffold(
        modifier = modifier,
        topBar = {
            CmpTopAppBar(
                title = stringResource(Strings.string.communitymaps_map_title_screen),
                navigationIcon = {
                    CmpIconButton(
                        onClick = actions.onBack,
                        icon = CmpIcons.ArrowBack,
                        contentDescription = stringResource(Strings.string.communitymaps_common_a11y_back),
                    )
                },
            )
        },
    ) { padding ->
        when (val map = state.map) {
            LCEState.None, LCEState.Loading -> CmpBox(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) { CmpCircularProgressIndicator() }

            is LCEState.Error -> CmpColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                CmpStateBox(
                    icon = CmpIcons.CloudOff,
                    title = stringResource(Strings.string.communitymaps_map_error_load),
                    text = map.error.reason(),
                    tone = CmpStateTone.Error,
                ) {
                    CmpButton(
                        text = stringResource(Strings.string.communitymaps_common_btn_retry),
                        onClick = actions.onRetry,
                        type = CmpButtonType.Secondary,
                        icon = CmpIcons.Refresh,
                        modifier = Modifier.testTag(CommunityMapsTags.RETRY),
                    )
                }
            }

            is LCEState.Content -> {
                MapArticle(map = map.content, actions = actions, contentPadding = padding)
                state.viewer?.let { index -> MapGallery(map.content, index, actions) }
            }
        }
    }
}

@Composable
private fun MapArticle(map: CommunityMap, actions: CommunityMapActions, contentPadding: PaddingValues) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize().testTag(CommunityMapsTags.MAP)) {
        val columns = if (cmpWindowSize.atLeast(CmpWidthClass.Expanded)) 2 else 1
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize().widthIn(max = ArticleMaxWidth).align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = CmpSpacing.space16,
                end = CmpSpacing.space16,
                top = contentPadding.calculateTopPadding() + CmpSpacing.space20,
                bottom = contentPadding.calculateBottomPadding() + CmpSpacing.space32,
            ),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space24),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space20),
        ) {
            header(map, actions)
            itemsIndexed(map.photos, key = { _, photo -> photo.id }) { index, photo ->
                MapPhotoFigure(photo = photo, number = index + 1, onOpen = { actions.onPhotoOpen(index) })
            }
        }
    }
}

private fun LazyGridScope.header(map: CommunityMap, actions: CommunityMapActions) {
    fullWidth(TITLE_KEY) {
        CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
            CmpText(text = map.title, style = CmpTextStyle.Title2)
            CmpText(
                text = mapMeta(map.createdAt, map.photos.size),
                style = CmpTextStyle.Paragraph2,
                color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            )
        }
    }
    fullWidth(VEHICLE_KEY) { MapVehicleRow(map.vehicle) }
    map.description?.let { description ->
        fullWidth(DESCRIPTION_KEY) {
            CmpText(
                text = description,
                style = CmpTextStyle.Paragraph1,
                modifier = Modifier.widthIn(max = TextMaxWidth),
            )
        }
    }
    if (map.files.isNotEmpty()) {
        fullWidth(FILES_KEY) {
            CmpColumn(
                modifier = Modifier.widthIn(max = TextMaxWidth),
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            ) {
                map.files.forEach { file -> MapFileRow(file = file, onOpen = { actions.onOpenFile(file.url) }) }
            }
        }
    }
    if (map.photos.isNotEmpty()) {
        fullWidth(PHOTOS_KEY) {
            CmpText(
                text = stringResource(Strings.string.communitymaps_map_title_photos, map.photos.size),
                style = CmpTextStyle.Headline1,
                modifier = Modifier.fillMaxWidth().padding(top = CmpSpacing.space8),
            )
        }
    }
}

private fun LazyGridScope.fullWidth(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun MapGallery(map: CommunityMap, index: Int, actions: CommunityMapActions) {
    val descriptions = map.photos.mapIndexed { i, photo ->
        photo.caption ?: stringResource(Strings.string.communitymaps_map_a11y_photo, i + 1)
    }
    val images = remember(map, descriptions) {
        map.photos.mapIndexed { i, photo ->
            CmpGalleryImage(url = photo.url, caption = photo.caption, contentDescription = descriptions[i])
        }
    }
    CmpImageGallery(
        images = images,
        initialIndex = index,
        onDismiss = actions.onViewerClose,
        onIndexChange = actions.onViewerChange,
    )
}

private val ArticleMaxWidth = 960.dp
private val TextMaxWidth = 720.dp
private const val TITLE_KEY = "title"
private const val VEHICLE_KEY = "vehicle"
private const val DESCRIPTION_KEY = "description"
private const val FILES_KEY = "files"
private const val PHOTOS_KEY = "photos_title"
