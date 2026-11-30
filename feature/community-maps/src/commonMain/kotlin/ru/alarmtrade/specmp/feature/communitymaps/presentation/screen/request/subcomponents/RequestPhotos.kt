package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_a11y_photo
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_no_caption
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_msg_photos_locked
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_photos_locked
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.MapImage
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags

/**
 * Фото заявки только для просмотра: сетка [columns] колонок, номер на плитке, подпись под ней; тап — галерея.
 * Добавление, подписи и порядок правит редактор фото (этап 4).
 */
@Composable
internal fun RequestPhotoGrid(
    photos: ImmutableList<MapRequestPhoto>,
    columns: Int,
    onOpen: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    CmpColumn(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
        photos.withIndex().chunked(columns).forEach { row ->
            CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
                row.forEach { (index, photo) ->
                    PhotoTile(photo, index, onOpen = { onOpen(index) }, modifier = Modifier.weight(1f))
                }
                repeat(columns - row.size) { Spacer(modifier = Modifier.weight(1f)) }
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
            CmpBox(
                modifier = Modifier
                    .padding(CmpSpacing.space8)
                    .size(NumberBadge)
                    .background(colors.foregroundOnDarkPrimaryDefault, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                CmpText(
                    text = number.toString(),
                    style = CmpTextStyle.Additional0,
                    color = colors.backgroundPagePrimary,
                )
            }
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

private const val PHOTO_RATIO = 4f / 3f
private val NumberBadge = 28.dp
