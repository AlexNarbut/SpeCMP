package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.subcomponents

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_map_a11y_full
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_map_a11y_open_file
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_map_a11y_photo
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListItem
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapFile
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapVehicle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.MapImage
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags

/** Авто карты: фото, «Марка Модель», комплектация. */
@Composable
internal fun MapVehicleRow(vehicle: CommunityMapVehicle, modifier: Modifier = Modifier) {
    CmpCard(modifier = modifier.fillMaxWidth()) {
        CmpRow(
            modifier = Modifier.padding(CmpSpacing.space12),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MapImage(
                url = vehicle.imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(VehicleWidth, VehicleHeight).clip(RoundedCornerShape(CmpRadius.cardSmall)),
            )
            CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
                CmpText(
                    text = listOf(vehicle.brand, vehicle.model).filter { it.isNotBlank() }.joinToString(" "),
                    style = CmpTextStyle.Headline2,
                )
                vehicle.equipment?.let {
                    CmpText(
                        text = it,
                        style = CmpTextStyle.Paragraph3,
                        color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                    )
                }
            }
        }
    }
}

/** Файл не-изображение: открывается системным приложением; размера в API нет — только тип. */
@Composable
internal fun MapFileRow(file: CommunityMapFile, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val name = file.description ?: file.fileName
    CmpListItem(
        title = name,
        subtitle = file.extension?.uppercase(),
        icon = CmpIcons.PictureAsPdf,
        titleMaxLines = 2,
        onClick = onOpen,
        trailing = {
            CmpIcon(
                icon = CmpIcons.OpenInNew,
                contentDescription = stringResource(Strings.string.communitymaps_map_a11y_open_file, name),
                tint = CmpTheme.colors.brandPrimaryDefault,
                modifier = Modifier.size(CmpSize.iconM),
            )
        },
        modifier = modifier.fillMaxWidth().testTag(CommunityMapsTags.file(file.id)),
    )
}

/** Лента 3a: фото 4:3 со значком «на весь экран», под ним номер и подпись. */
@Composable
internal fun MapPhotoFigure(photo: CommunityMapPhoto, number: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val description = photo.caption ?: stringResource(Strings.string.communitymaps_map_a11y_photo, number)
    CmpColumn(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        CmpBox(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(PHOTO_RATIO)
                .clip(RoundedCornerShape(CmpRadius.cardMedium))
                .clickable(onClickLabel = stringResource(Strings.string.communitymaps_map_a11y_full), onClick = onOpen)
                .testTag(CommunityMapsTags.photo(number - 1)),
        ) {
            MapImage(url = photo.url, contentDescription = description, modifier = Modifier.fillMaxSize())
            CmpBox(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(CmpSpacing.space8)
                    .size(ZoomBadge)
                    .background(colors.backgroundGlass, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                CmpIcon(
                    icon = CmpIcons.ZoomOutMap,
                    contentDescription = null,
                    tint = colors.foregroundOnDarkPrimaryDefault,
                    modifier = Modifier.size(CmpSize.iconM),
                )
            }
        }
        CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
            CmpBox(
                modifier = Modifier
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
            photo.caption?.let { CmpText(text = it, style = CmpTextStyle.Paragraph1, modifier = Modifier.weight(1f)) }
        }
    }
}

private const val PHOTO_RATIO = 4f / 3f
private val VehicleWidth = 88.dp
private val VehicleHeight = 58.dp
private val ZoomBadge = 40.dp
private val NumberBadge = 28.dp
