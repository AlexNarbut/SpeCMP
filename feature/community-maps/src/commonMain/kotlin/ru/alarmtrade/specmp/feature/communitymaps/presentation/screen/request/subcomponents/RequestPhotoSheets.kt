package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.files.ImageSource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_a11y_delete
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_a11y_previous
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_a11y_replace
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_btn_delete
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_btn_done
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_btn_fullscreen
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_btn_next
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_btn_settings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_hint_caption
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_item_camera
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_item_caption
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_item_delete
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_item_gallery
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_item_move_left
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_item_move_right
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_item_open
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_item_replace
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_label_caption
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_loading_upload
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_msg_camera_denied
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_msg_delete
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_msg_drop
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_msg_room
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_placeholder_caption
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_status_failed
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_subtitle_camera
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_subtitle_gallery
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_title_add
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_title_camera_denied
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_title_delete
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_title_position
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_title_replace
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_btn_cancel
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_format_counter
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpDialog
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.input.CmpTextField
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpLinearProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.sheet.CmpAdaptiveSheet
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListItem
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestLimits
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.MapImage
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.FormPhoto
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.PhotoSheet
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.RequestPhotoActions

/** Лист или диалог фото поверх формы — по [sheet]. */
@Composable
internal fun RequestPhotoSheet(sheet: PhotoSheet, photos: List<FormPhoto>, room: Int, actions: RequestPhotoActions) {
    val index = when (sheet) {
        is PhotoSheet.Menu -> photos.indexOfFirst { it.key == sheet.key }
        is PhotoSheet.Editor -> photos.indexOfFirst { it.key == sheet.key }
        is PhotoSheet.ConfirmDelete -> photos.indexOfFirst { it.key == sheet.key }
        is PhotoSheet.Source, is PhotoSheet.CameraDenied -> 0
    }
    val photo = photos.getOrNull(index)
    when (sheet) {
        is PhotoSheet.Source -> SheetFrame(actions.onSheetDismiss) { SourceContent(sheet.replaceKey, room, actions) }

        is PhotoSheet.CameraDenied -> SheetFrame(actions.onSheetDismiss) { CameraDeniedContent(sheet, actions) }

        is PhotoSheet.Menu -> photo?.let {
            SheetFrame(actions.onSheetDismiss) { MenuContent(it, index, photos.size, actions) }
        }

        is PhotoSheet.Editor -> photo?.let {
            SheetFrame(actions.onSheetDismiss) { EditorContent(it, index, photos.size, actions) }
        }

        is PhotoSheet.ConfirmDelete -> DeleteDialog(index, actions)
    }
}

/** Перетаскивание файлов над окном (desktop): куда отпускать и сколько ещё можно. */
@Composable
internal fun PhotoDropOverlay(room: Int, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardLarge)
    CmpBox(
        modifier = modifier.fillMaxSize().background(colors.backgroundOverlay).padding(CmpSpacing.space24),
        contentAlignment = Alignment.Center,
    ) {
        CmpColumn(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape)
                .background(colors.backgroundPagePrimary)
                .border(DropBorderWidth, colors.brandPrimaryDefault, shape)
                .padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CmpIcon(
                icon = CmpIcons.Download,
                contentDescription = null,
                tint = colors.brandPrimaryDefault,
                modifier = Modifier.size(CmpSize.iconXl),
            )
            CmpText(
                text = stringResource(Strings.string.communitymaps_photo_msg_drop),
                style = CmpTextStyle.Headline1,
                textAlign = TextAlign.Center,
            )
            CmpText(
                text = stringResource(
                    Strings.string.communitymaps_photo_msg_room,
                    room,
                    MapRequestLimits.PHOTOS_MAX_COUNT,
                ),
                style = CmpTextStyle.Paragraph2,
                color = colors.foregroundOnDarkSecondaryDefault,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SheetFrame(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    CmpAdaptiveSheet(onDismissRequest = onDismiss) {
        CmpBox(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            CmpColumn(
                modifier = Modifier
                    .widthIn(max = SheetMaxWidth)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = CmpSpacing.space16)
                    .padding(bottom = CmpSpacing.space16)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun ColumnScope.SourceContent(replaceKey: String?, room: Int, actions: RequestPhotoActions) {
    CmpText(
        text = stringResource(
            if (replaceKey == null) {
                Strings.string.communitymaps_photo_title_add
            } else {
                Strings.string.communitymaps_photo_title_replace
            },
        ),
        style = CmpTextStyle.Headline1,
    )
    if (replaceKey == null) {
        CmpText(
            text = stringResource(Strings.string.communitymaps_photo_msg_room, room, MapRequestLimits.PHOTOS_MAX_COUNT),
            style = CmpTextStyle.Paragraph2,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
        )
    }
    CmpListItem(
        title = stringResource(Strings.string.communitymaps_photo_item_camera),
        subtitle = stringResource(Strings.string.communitymaps_photo_subtitle_camera),
        icon = CmpIcons.PhotoCamera,
        onClick = { actions.onSource(ImageSource.Camera) },
        modifier = Modifier.testTag(CommunityMapsTags.PHOTO_CAMERA),
    )
    CmpListItem(
        title = stringResource(Strings.string.communitymaps_photo_item_gallery),
        subtitle = if (replaceKey ==
            null
        ) {
            stringResource(Strings.string.communitymaps_photo_subtitle_gallery)
        } else {
            null
        },
        icon = CmpIcons.PhotoLibrary,
        onClick = { actions.onSource(ImageSource.Gallery) },
        modifier = Modifier.testTag(CommunityMapsTags.PHOTO_GALLERY),
    )
}

@Composable
private fun ColumnScope.CameraDeniedContent(sheet: PhotoSheet.CameraDenied, actions: RequestPhotoActions) {
    val colors = CmpTheme.colors
    CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        CmpIcon(icon = CmpIcons.NoPhotography, contentDescription = null, tint = colors.warningDefault)
        CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
            CmpText(
                text = stringResource(Strings.string.communitymaps_photo_title_camera_denied),
                style = CmpTextStyle.Headline2,
            )
            CmpText(
                text = stringResource(Strings.string.communitymaps_photo_msg_camera_denied),
                style = CmpTextStyle.Paragraph2,
                color = colors.foregroundOnDarkSecondaryDefault,
            )
        }
    }
    if (sheet.canOpenSettings) {
        CmpButton(
            text = stringResource(Strings.string.communitymaps_photo_btn_settings),
            onClick = actions.onOpenSettings,
            icon = CmpIcons.Settings,
            uppercase = false,
            fullWidth = true,
            type = CmpButtonType.Primary,
        )
    }
    CmpButton(
        text = stringResource(Strings.string.communitymaps_photo_item_gallery),
        onClick = { actions.onSource(ImageSource.Gallery) },
        type = CmpButtonType.Secondary,
        icon = CmpIcons.PhotoLibrary,
        uppercase = false,
        fullWidth = true,
    )
}

/** Меню фото: открыть, подпись, заменить, сдвиг влево/вправо, удалить. */
@Composable
private fun ColumnScope.MenuContent(photo: FormPhoto, index: Int, count: Int, actions: RequestPhotoActions) {
    CmpRow(
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MapImage(
            url = photo.url,
            preview = photo.preview,
            contentDescription = null,
            modifier = Modifier.size(MenuThumbWidth, MenuThumbHeight).clip(RoundedCornerShape(CmpRadius.cardSmall)),
        )
        CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
            CmpText(
                text = stringResource(Strings.string.communitymaps_photo_title_position, index + 1, count),
                style = CmpTextStyle.Headline2,
            )
            if (photo.caption.isNotBlank()) {
                CmpText(
                    text = photo.caption,
                    style = CmpTextStyle.Paragraph3,
                    color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                    maxLines = 1,
                )
            }
        }
    }
    MenuItem(Strings.string.communitymaps_photo_item_open, CmpIcons.ZoomOutMap, enabled = photo.ready) {
        actions.onView(photo.key)
    }
    MenuItem(Strings.string.communitymaps_photo_item_caption, CmpIcons.Edit) { actions.onEdit(photo.key) }
    MenuItem(Strings.string.communitymaps_photo_item_replace, CmpIcons.Autorenew, enabled = photo.id != null) {
        actions.onReplace(photo.key)
    }
    MenuItem(Strings.string.communitymaps_photo_item_move_left, CmpIcons.ArrowBack, enabled = index > 0) {
        actions.onMove(photo.key, -1)
    }
    MenuItem(Strings.string.communitymaps_photo_item_move_right, CmpIcons.ArrowForward, enabled = index < count - 1) {
        actions.onMove(photo.key, 1)
    }
    CmpButton(
        text = stringResource(Strings.string.communitymaps_photo_item_delete),
        onClick = { actions.onDelete(photo.key) },
        type = CmpButtonType.TertiaryDanger,
        icon = CmpIcons.Delete,
        uppercase = false,
        fullWidth = true,
    )
}

@Composable
private fun MenuItem(title: StringResource, icon: CmpIcons, enabled: Boolean = true, onClick: () -> Unit) {
    CmpListItem(title = stringResource(title), icon = icon, flat = true, enabled = enabled, onClick = onClick)
}

/** Редактор фото «Что на фото»: подпись можно писать, пока фото грузится; «Далее» — к следующему фото. */
@Composable
private fun ColumnScope.EditorContent(photo: FormPhoto, index: Int, count: Int, actions: RequestPhotoActions) {
    val colors = CmpTheme.colors
    val last = index >= count - 1
    CmpRow(verticalAlignment = Alignment.CenterVertically) {
        CmpText(
            text = stringResource(Strings.string.communitymaps_photo_title_position, index + 1, count),
            style = CmpTextStyle.Headline1,
            modifier = Modifier.weight(1f),
        )
        if (photo.id != null && !photo.uploading) {
            CmpIconButton(
                onClick = { actions.onReplace(photo.key) },
                icon = CmpIcons.Autorenew,
                contentDescription = stringResource(Strings.string.communitymaps_photo_a11y_replace),
            )
        }
        CmpIconButton(
            onClick = { actions.onDelete(photo.key) },
            icon = CmpIcons.Delete,
            contentDescription = stringResource(Strings.string.communitymaps_photo_a11y_delete),
            tint = colors.errorDefault,
        )
    }
    EditorImage(photo, actions)
    if (photo.failed) EditorFailed(photo, actions)
    CmpTextField(
        value = photo.caption,
        onValueChange = { actions.onCaptionChange(photo.key, it) },
        label = stringResource(Strings.string.communitymaps_photo_label_caption),
        placeholder = stringResource(Strings.string.communitymaps_photo_placeholder_caption),
        minLines = CAPTION_MIN_LINES,
        maxLines = CAPTION_MAX_LINES,
        modifier = Modifier.fillMaxWidth().testTag(CommunityMapsTags.PHOTO_CAPTION),
    )
    CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        CmpText(
            text = stringResource(Strings.string.communitymaps_photo_hint_caption),
            style = CmpTextStyle.Paragraph3,
            color = colors.foregroundOnDarkSecondaryDefault,
            modifier = Modifier.weight(1f),
        )
        CmpText(
            text = stringResource(
                Strings.string.communitymaps_request_format_counter,
                photo.caption.length,
                MapRequestLimits.PHOTO_CAPTION_MAX_LENGTH,
            ),
            style = CmpTextStyle.Paragraph3,
            color = colors.foregroundOnDarkSecondaryDefault,
        )
    }
    CmpRow(
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIconButton(
            onClick = { actions.onEditorStep(-1) },
            icon = CmpIcons.ChevronLeft,
            contentDescription = stringResource(Strings.string.communitymaps_photo_a11y_previous),
            enabled = index > 0,
        )
        CmpButton(
            text = stringResource(
                if (last) Strings.string.communitymaps_photo_btn_done else Strings.string.communitymaps_photo_btn_next,
            ),
            onClick = { actions.onEditorStep(1) },
            icon = if (last) CmpIcons.Check else CmpIcons.ChevronRight,
            uppercase = false,
            fullWidth = true,
            modifier = Modifier.weight(1f).testTag(CommunityMapsTags.PHOTO_NEXT),
            type = CmpButtonType.Accent,
        )
    }
}

@Composable
private fun EditorImage(photo: FormPhoto, actions: RequestPhotoActions) {
    val colors = CmpTheme.colors
    CmpBox(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(PHOTO_RATIO)
            .clip(RoundedCornerShape(CmpRadius.cardMedium))
            .border(CmpBorderWidth.listItem, colors.borderHighlight, RoundedCornerShape(CmpRadius.cardMedium)),
    ) {
        MapImage(url = photo.url, preview = photo.preview, contentDescription = null, modifier = Modifier.fillMaxSize())
        if (photo.ready) {
            CmpButton(
                text = stringResource(Strings.string.communitymaps_photo_btn_fullscreen),
                onClick = { actions.onView(photo.key) },
                type = CmpButtonType.Secondary,
                size = CmpButtonSize.S,
                icon = CmpIcons.ZoomOutMap,
                uppercase = false,
                modifier = Modifier.align(Alignment.TopEnd).padding(CmpSpacing.space8),
            )
        }
        if (photo.uploading) {
            CmpColumn(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(colors.backgroundGlass)
                    .padding(CmpSpacing.space12),
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
            ) {
                CmpText(
                    text = stringResource(Strings.string.communitymaps_photo_loading_upload),
                    style = CmpTextStyle.Additional0,
                )
                CmpLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun EditorFailed(photo: FormPhoto, actions: RequestPhotoActions) {
    val colors = CmpTheme.colors
    CmpRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.errorHighlight, RoundedCornerShape(CmpRadius.cardSmall))
            .padding(horizontal = CmpSpacing.space12, vertical = CmpSpacing.space4),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(icon = CmpIcons.CloudOff, contentDescription = null, tint = colors.errorDefault)
        CmpText(
            text = stringResource(Strings.string.communitymaps_photo_status_failed),
            style = CmpTextStyle.Headline3,
            modifier = Modifier.weight(1f),
        )
        CmpButton(
            text = stringResource(Strings.string.communitymaps_common_btn_retry),
            onClick = { actions.onRetry(photo.key) },
            type = CmpButtonType.Tertiary,
            size = CmpButtonSize.S,
            uppercase = false,
        )
    }
}

@Composable
private fun DeleteDialog(index: Int, actions: RequestPhotoActions) {
    CmpDialog(
        onDismissRequest = actions.onSheetDismiss,
        title = {
            CmpText(
                text = stringResource(Strings.string.communitymaps_photo_title_delete, index + 1),
                style = CmpTextStyle.Headline1,
            )
        },
        text = {
            CmpText(
                text = stringResource(Strings.string.communitymaps_photo_msg_delete),
                style = CmpTextStyle.Paragraph1,
            )
        },
        confirmButton = {
            CmpButton(
                text = stringResource(Strings.string.communitymaps_photo_btn_delete),
                onClick = actions.onDeleteConfirm,
                type = CmpButtonType.Danger,
                size = CmpButtonSize.S,
                modifier = Modifier.testTag(CommunityMapsTags.PHOTO_DELETE_CONFIRM),
            )
        },
        dismissButton = {
            CmpButton(
                text = stringResource(Strings.string.communitymaps_request_btn_cancel),
                onClick = actions.onSheetDismiss,
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
            )
        },
    )
}

private const val CAPTION_MIN_LINES = 3
private const val CAPTION_MAX_LINES = 6
private val SheetMaxWidth = 560.dp
private val MenuThumbWidth = 64.dp
private val MenuThumbHeight = 48.dp
private val DropBorderWidth = 2.dp
