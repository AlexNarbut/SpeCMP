package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.files.imageFilesDropSupported
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_btn_retry
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_a11y_edit
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_a11y_menu
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_btn_add
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_btn_delete
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_btn_sign_many
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_btn_sign_one
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_hint_drop
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_label_add_caption
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_label_room
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_loading_upload
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_msg_failed
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_photo_title_failed
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_a11y_photo
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_no_caption
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_photos_locked
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_photos_locked
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpLinearProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.MapImage
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.FormPhoto
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.RequestPhotoActions

/** Фото заявки только для просмотра: сетка [columns] колонок, номер на плитке, подпись под ней; тап — галерея. */
@Composable
internal fun RequestPhotoGrid(
    photos: ImmutableList<MapRequestPhoto>,
    columns: Int,
    onOpen: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    PhotoRows(count = photos.size, columns = columns, modifier = modifier) { index, cell ->
        PhotoTile(photos[index], index, onOpen = { onOpen(index) }, modifier = cell)
    }
}

/**
 * Фото формы (плитка 2c): «Подписать фото: N» над сеткой, плитка — фото с номером и подписью текстом (тап — редактор,
 * ⋮ — меню), во время загрузки — «Загрузка…», без файла — карточка «Фото N не загрузилось»; последней — «Добавить
 * фото», пока есть место. [attempted] — была попытка отправить: фото без подписи отмечены ошибкой. Порядок —
 * перетаскиванием ([drag]; долгое нажатие на телефоне, мышь на desktop) или из меню ⋮.
 */
@Suppress("LongParameterList") // сетка формы: фото, место, колонки, попытка отправить, действия, перетаскивание
@Composable
internal fun EditablePhotos(
    photos: ImmutableList<FormPhoto>,
    room: Int,
    columns: Int,
    attempted: Boolean,
    actions: RequestPhotoActions,
    modifier: Modifier = Modifier,
    drag: PhotoDragState = rememberPhotoDragState(),
) {
    val order = remember(photos) { photos.map { it.key } }
    val dragged = drag.key?.let(order::indexOf)?.takeIf { it >= 0 }
    val target = if (dragged == null) null else drag.target(order)
    val tileShape = RoundedCornerShape(CmpRadius.cardMedium)
    CmpColumn(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        val unsigned = photos.count { it.needsCaption }
        if (unsigned > 0) SignBanner(unsigned, attempted, actions.onSign)
        PhotoRows(count = photos.size + if (room > 0) 1 else 0, columns = columns, raised = dragged) { index, cell ->
            val photo = photos.getOrNull(index)
            val tile = if (photo == null) {
                cell
            } else {
                cell
                    .dragLook(
                        lifted = index == dragged,
                        dimmed = dragged != null && index != dragged,
                        drag = drag,
                        shape = tileShape,
                        liftedColor = CmpTheme.colors.backgroundPagePrimary,
                    )
                    .photoDrag(drag, photo.key, order, draggable = photos.size > 1, onDrop = actions.onMoveTo)
            }
            when {
                photo == null -> AddPhotoTile(room, actions.onAdd, cell)
                photo.failed -> FailedPhotoTile(photo, index, actions, tile, dropTarget = index == target)
                else -> EditablePhotoTile(photo, index, attempted, actions, tile, dropTarget = index == target)
            }
        }
        if (imageFilesDropSupported) {
            CmpRow(
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CmpIcon(
                    icon = CmpIcons.Download,
                    contentDescription = null,
                    tint = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                    modifier = Modifier.size(CmpSize.iconS),
                )
                CmpText(
                    text = stringResource(Strings.string.communitymaps_photo_hint_drop),
                    style = CmpTextStyle.Paragraph3,
                    color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                )
            }
        }
    }
}

/** Блок фото до создания заявки: файлу нужен id заявки (п. 0.3). */
@Composable
internal fun PhotosLocked(modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    CmpRow(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.backgroundSurfaceHighlight, shape)
            .border(CmpBorderWidth.listItem, colors.borderHighlight, shape)
            .padding(CmpSpacing.space16),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(
            icon = CmpIcons.PhotoCamera,
            contentDescription = null,
            tint = colors.foregroundOnDarkTertiary,
            modifier = Modifier.size(CmpSize.iconL),
        )
        CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
            CmpText(
                text = stringResource(Strings.string.communitymaps_request_title_photos_locked),
                style = CmpTextStyle.Headline3,
            )
            CmpText(
                text = stringResource(Strings.string.communitymaps_request_msg_photos_locked),
                style = CmpTextStyle.Paragraph3,
                color = colors.foregroundOnDarkSecondaryDefault,
            )
        }
    }
}

/**
 * Сетка [columns] колонок; [cell] — модификатор ячейки (равная ширина, ячейки ряда — одной высоты); ряд с плиткой
 * [raised] рисуется поверх остальных — перетаскиваемая плитка не уходит под соседние ряды.
 */
@Composable
private fun PhotoRows(
    count: Int,
    columns: Int,
    modifier: Modifier = Modifier,
    raised: Int? = null,
    content: @Composable (index: Int, cell: Modifier) -> Unit,
) {
    CmpColumn(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
        for (row in List(count) { it }.chunked(columns)) {
            CmpRow(
                modifier = Modifier.height(IntrinsicSize.Min).zIndex(if (raised in row) 1f else 0f),
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            ) {
                row.forEach { index -> content(index, Modifier.weight(1f).fillMaxHeight()) }
                repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PhotoTile(photo: MapRequestPhoto, index: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val number = index + 1
    val description = photo.caption ?: stringResource(Strings.string.communitymaps_request_a11y_photo, number)
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        CmpBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(PHOTO_RATIO)
                .clip(RoundedCornerShape(CmpRadius.cardMedium))
                .clickable(enabled = photo.url != null, onClick = onOpen)
                .testTag(CommunityMapsTags.requestPhoto(index)),
        ) {
            MapImage(url = photo.url, contentDescription = description, modifier = Modifier.fillMaxSize())
            NumberBadge(number)
        }
        CmpText(
            text = photo.caption ?: stringResource(Strings.string.communitymaps_request_label_no_caption),
            style = CmpTextStyle.Paragraph2,
            color = if (photo.caption == null) {
                colors.foregroundOnDarkSecondaryDefault
            } else {
                colors.foregroundOnDarkPrimaryDefault
            },
        )
    }
}

@Composable
private fun EditablePhotoTile(
    photo: FormPhoto,
    index: Int,
    attempted: Boolean,
    actions: RequestPhotoActions,
    modifier: Modifier = Modifier,
    dropTarget: Boolean = false,
) {
    val colors = CmpTheme.colors
    val number = index + 1
    val missing = attempted && photo.needsCaption
    CmpCard(
        modifier = modifier
            .clip(RoundedCornerShape(CmpRadius.cardMedium))
            .clickable { actions.onEdit(photo.key) }
            .testTag(CommunityMapsTags.requestPhoto(index)),
        border = when {
            dropTarget -> BorderStroke(ErrorBorderWidth, colors.brandPrimaryDefault)
            missing -> BorderStroke(ErrorBorderWidth, colors.errorDefault)
            else -> BorderStroke(CmpBorderWidth.listItem, colors.borderHighlight)
        },
    ) {
        CmpBox(modifier = Modifier.fillMaxWidth().aspectRatio(PHOTO_RATIO)) {
            MapImage(
                url = photo.url,
                preview = photo.preview,
                contentDescription = stringResource(Strings.string.communitymaps_photo_a11y_edit, number),
                modifier = Modifier.fillMaxSize(),
            )
            NumberBadge(number)
            if (photo.ready) {
                CmpIconButton(
                    onClick = { actions.onMenu(photo.key) },
                    icon = CmpIcons.MoreVert,
                    contentDescription = stringResource(Strings.string.communitymaps_photo_a11y_menu),
                    tint = colors.foregroundOnDarkPrimaryDefault,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(CmpSpacing.space4)
                        .background(colors.backgroundPagePrimary, CircleShape)
                        .testTag(CommunityMapsTags.photoMenu(index)),
                )
            }
            if (photo.uploading) UploadingBar(Modifier.align(Alignment.BottomStart))
        }
        CaptionLine(photo.caption, missing)
    }
}

@Composable
private fun CaptionLine(caption: String, missing: Boolean) {
    val colors = CmpTheme.colors
    CmpBox(modifier = Modifier.fillMaxWidth().heightIn(min = CaptionMinHeight).padding(CmpSpacing.space12)) {
        if (caption.isNotBlank()) {
            CmpText(text = caption, style = CmpTextStyle.Paragraph2, maxLines = CAPTION_LINES)
        } else {
            val tint = if (missing) colors.errorDefault else colors.warningDefault
            CmpRow(
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CmpIcon(
                    icon = CmpIcons.EditNote,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(CmpSize.iconM),
                )
                CmpText(
                    text = stringResource(Strings.string.communitymaps_photo_label_add_caption),
                    style = CmpTextStyle.Headline3,
                    color = tint,
                )
            }
        }
    }
}

/** Прогресса SDK не отдаёт — полоса без процента. */
@Composable
private fun UploadingBar(modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    CmpColumn(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.backgroundGlass)
            .padding(horizontal = CmpSpacing.space8, vertical = CmpSpacing.space8),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
    ) {
        CmpText(
            text = stringResource(Strings.string.communitymaps_photo_loading_upload),
            style = CmpTextStyle.Additional0,
        )
        CmpLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
}

/** Фото без файла (п. 0.13): без превью, «Повторить» и «Удалить» друг под другом — плитка узкая. */
@Composable
private fun FailedPhotoTile(
    photo: FormPhoto,
    index: Int,
    actions: RequestPhotoActions,
    modifier: Modifier = Modifier,
    dropTarget: Boolean = false,
) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    CmpColumn(
        modifier = modifier
            .background(colors.errorHighlight, shape)
            .border(
                if (dropTarget) ErrorBorderWidth else CmpBorderWidth.listItem,
                if (dropTarget) colors.brandPrimaryDefault else colors.errorDefault,
                shape,
            )
            .padding(CmpSpacing.space12)
            .testTag(CommunityMapsTags.requestPhoto(index)),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
            CmpIcon(
                icon = CmpIcons.CloudOff,
                contentDescription = null,
                tint = colors.errorDefault,
                modifier = Modifier.size(CmpSize.iconM),
            )
            CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
                CmpText(
                    text = stringResource(Strings.string.communitymaps_photo_title_failed, index + 1),
                    style = CmpTextStyle.Headline3,
                )
                CmpText(
                    text = stringResource(Strings.string.communitymaps_photo_msg_failed),
                    style = CmpTextStyle.Paragraph3,
                    color = colors.foregroundOnDarkSecondaryDefault,
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        CmpButton(
            text = stringResource(Strings.string.communitymaps_common_btn_retry),
            onClick = { actions.onRetry(photo.key) },
            size = CmpButtonSize.S,
            icon = CmpIcons.Refresh,
            uppercase = false,
            fullWidth = true,
            modifier = Modifier.testTag(CommunityMapsTags.photoRetry(index)),
            type = CmpButtonType.Secondary,
        )
        CmpButton(
            text = stringResource(Strings.string.communitymaps_photo_btn_delete),
            onClick = { actions.onDelete(photo.key) },
            type = CmpButtonType.TertiaryDanger,
            size = CmpButtonSize.S,
            icon = CmpIcons.Delete,
            uppercase = false,
            fullWidth = true,
            modifier = Modifier.testTag(CommunityMapsTags.photoDelete(index)),
        )
    }
}

@Composable
private fun AddPhotoTile(room: Int, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    CmpColumn(
        modifier = modifier
            .heightIn(min = AddTileMinHeight)
            .clip(shape)
            .background(colors.brandPrimaryHighlight)
            .border(CmpBorderWidth.listItem, colors.brandPrimaryDefault, shape)
            .clickable(onClick = onAdd)
            .padding(CmpSpacing.space12)
            .testTag(CommunityMapsTags.PHOTO_ADD),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CmpIcon(
            icon = CmpIcons.AddAPhoto,
            contentDescription = null,
            tint = colors.brandPrimaryDefault,
            modifier = Modifier.size(CmpSize.iconL),
        )
        CmpText(
            text = stringResource(Strings.string.communitymaps_photo_btn_add),
            style = CmpTextStyle.Headline3,
            color = colors.brandPrimaryDefault,
        )
        CmpText(
            text = stringResource(Strings.string.communitymaps_photo_label_room, room),
            style = CmpTextStyle.Paragraph3,
            color = colors.foregroundOnDarkSecondaryDefault,
        )
    }
}

/** «Подписать фото: N» — до попытки отправить предупреждение, после — ошибка. */
@Composable
private fun SignBanner(unsigned: Int, attempted: Boolean, onSign: () -> Unit) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    val tint: Color = if (attempted) colors.errorDefault else colors.warningDefault
    CmpRow(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (attempted) colors.errorHighlight else colors.warningHighlight)
            .clickable(onClick = onSign)
            .heightIn(min = CmpSize.touchMin)
            .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space8)
            .testTag(CommunityMapsTags.PHOTO_SIGN),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(icon = CmpIcons.EditNote, contentDescription = null, tint = tint)
        CmpText(
            text = if (unsigned == 1) {
                stringResource(Strings.string.communitymaps_photo_btn_sign_one)
            } else {
                stringResource(Strings.string.communitymaps_photo_btn_sign_many, unsigned)
            },
            style = CmpTextStyle.Headline3,
            modifier = Modifier.weight(1f),
        )
        CmpIcon(icon = CmpIcons.ChevronRight, contentDescription = null)
    }
}

@Composable
private fun NumberBadge(number: Int) {
    val colors = CmpTheme.colors
    CmpBox(
        modifier = Modifier
            .padding(CmpSpacing.space8)
            .size(NumberBadgeSize)
            .background(colors.foregroundOnDarkPrimaryDefault, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        CmpText(text = number.toString(), style = CmpTextStyle.Additional0, color = colors.backgroundPagePrimary)
    }
}

/**
 * Поднятая плитка — за пальцем или курсором, крупнее, с наклоном и тенью, на непрозрачном фоне (карточка в тёмной
 * теме полупрозрачна); остальные чуть бледнее.
 */
private fun Modifier.dragLook(
    lifted: Boolean,
    dimmed: Boolean,
    drag: PhotoDragState,
    shape: Shape,
    liftedColor: Color,
): Modifier = when {
    lifted -> zIndex(1f).graphicsLayer {
        translationX = drag.offset.x
        translationY = drag.offset.y
        scaleX = LIFT_SCALE
        scaleY = LIFT_SCALE
        rotationZ = LIFT_ROTATION
        shadowElevation = LiftElevation.toPx()
        this.shape = shape
    }.background(liftedColor, shape)

    dimmed -> alpha(DIMMED_ALPHA)

    else -> this
}

internal const val PHOTO_RATIO = 4f / 3f
private const val LIFT_SCALE = 1.04f
private const val LIFT_ROTATION = -1.5f
private const val DIMMED_ALPHA = 0.85f
private val LiftElevation = 12.dp
private const val CAPTION_LINES = 2
private val NumberBadgeSize = 28.dp
private val CaptionMinHeight = 64.dp
private val AddTileMinHeight = 160.dp
private val ErrorBorderWidth = 2.dp
