package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.subcomponents

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.Instant
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_format_date_time
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_format_more
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_format_vehicle_year
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_label_no_description
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_label_number
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_label_untitled
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_requests_title_moderator_comment
import ru.alarmtrade.specmp.core.ui.format.rememberCmpDateLabeler
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.time.currentTimeZone
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpFlowRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpSkeleton
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpClickableCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpTag
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestVehicle
import ru.alarmtrade.specmp.feature.communitymaps.presentation.components.MapImage
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsTags
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.icon
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.label
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.tone

/**
 * Карточка заявки (макет 1a): «Заявка № · дата» и статус, название, описание, авто, до трёх миниатюр и «+N»,
 * комментарий модератора у доработки и отклонённой. [onClick] `null` — карточка не нажимается.
 */
@Composable
internal fun MapRequestCard(
    request: MapRequest,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val cardModifier = modifier.fillMaxWidth().testTag(CommunityMapsTags.request(request.id))
    val border = if (selected) {
        BorderStroke(SelectedBorderWidth, CmpTheme.colors.brandPrimaryDefault)
    } else {
        BorderStroke(CmpBorderWidth.listItem, CmpTheme.colors.borderHighlight)
    }
    if (onClick == null) {
        CmpCard(modifier = cardModifier, border = border) { CardContent(request) }
    } else {
        CmpClickableCard(onClick = onClick, modifier = cardModifier, border = border) { CardContent(request) }
    }
}

@Composable
private fun CardContent(request: MapRequest) {
    val colors = CmpTheme.colors
    CmpColumn(
        modifier = Modifier.padding(CmpSpacing.space16),
        verticalArrangement = Arrangement.spacedBy(CardGap),
    ) {
        CmpFlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            CmpText(
                text = stringResource(
                    Strings.string.communitymaps_requests_label_number,
                    request.id.toString(),
                    requestDate(request.createdAt),
                ),
                style = CmpTextStyle.Paragraph3,
                color = colors.foregroundOnDarkSecondaryDefault,
                modifier = Modifier.padding(end = CmpSpacing.space8),
            )
            CmpTag(text = stringResource(request.status.label), tone = request.status.tone, icon = request.status.icon)
        }
        CmpText(
            text = request.title ?: stringResource(Strings.string.communitymaps_requests_label_untitled),
            style = CmpTextStyle.Headline2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        CmpText(
            text = request.description ?: stringResource(Strings.string.communitymaps_requests_label_no_description),
            style = CmpTextStyle.Paragraph2,
            color = colors.foregroundOnDarkSecondaryDefault,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        vehicleText(request.vehicle)?.let { VehicleLine(it) }
        Thumbnails(request)
        request.moderatorComment?.takeIf { request.status.showsComment }?.let { comment ->
            CmpBanner(
                text = comment,
                title = stringResource(Strings.string.communitymaps_requests_title_moderator_comment),
                tone = if (request.status == MapRequestStatus.REJECTED) CmpBannerTone.Error else CmpBannerTone.Warning,
                icon = CmpIcons.Chat,
            )
        }
    }
}

@Composable
private fun VehicleLine(text: String) {
    val color = CmpTheme.colors.foregroundOnDarkSecondaryDefault
    CmpRow(
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(
            icon = CmpIcons.DirectionsCar,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(CmpSize.iconS),
        )
        CmpText(
            text = text,
            style = CmpTextStyle.Paragraph3,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Thumbnails(request: MapRequest) {
    val urls = request.photos.mapNotNull { it.url }
    if (urls.isEmpty()) return
    val shape = RoundedCornerShape(CmpRadius.cardSmall)
    CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
        urls.take(MAX_THUMBNAILS).forEach { url ->
            MapImage(
                url = url,
                contentDescription = null,
                modifier = Modifier.size(ThumbWidth, ThumbHeight).clip(shape),
            )
        }
        val more = urls.size - MAX_THUMBNAILS
        if (more > 0) {
            CmpBox(
                modifier = Modifier.size(
                    ThumbWidth,
                    ThumbHeight,
                ).background(CmpTheme.colors.backgroundSurfaceHighlight, shape),
                contentAlignment = Alignment.Center,
            ) {
                CmpText(
                    text = stringResource(Strings.string.communitymaps_requests_format_more, more),
                    style = CmpTextStyle.Headline3,
                    color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                )
            }
        }
    }
}

@Composable
internal fun MapRequestCardSkeleton(modifier: Modifier = Modifier) {
    CmpCard(
        modifier = modifier.fillMaxWidth(),
        border = BorderStroke(CmpBorderWidth.listItem, CmpTheme.colors.borderHighlight),
    ) {
        CmpColumn(
            modifier = Modifier.padding(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            CmpRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                CmpSkeleton(Modifier.fillMaxWidth(SKELETON_HEAD).height(CmpSpacing.space16))
                CmpSkeleton(Modifier.size(SkeletonTagWidth, CmpSize.tag), shape = RoundedCornerShape(CmpRadius.tags))
            }
            CmpSkeleton(Modifier.fillMaxWidth(SKELETON_TITLE).height(CmpSpacing.space20))
            CmpSkeleton(Modifier.fillMaxWidth(SKELETON_LINE).height(CmpSpacing.space16))
            CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
                repeat(MAX_THUMBNAILS) {
                    CmpSkeleton(Modifier.size(ThumbWidth, ThumbHeight), shape = RoundedCornerShape(CmpRadius.cardSmall))
                }
            }
        }
    }
}

private val MapRequestStatus.showsComment: Boolean
    get() = this == MapRequestStatus.REVISION || this == MapRequestStatus.REJECTED

/** «Kia Sportage, 2024»; без марки, модели и года — `null`. */
@Composable
private fun vehicleText(vehicle: MapRequestVehicle): String? {
    val name = listOfNotNull(vehicle.brand, vehicle.model).joinToString(" ")
    val year = vehicle.year
    return when {
        year == null -> name.ifBlank { null }
        name.isBlank() -> year.toString()
        else -> stringResource(Strings.string.communitymaps_requests_format_vehicle_year, name, year)
    }
}

/** «26 ноября, 14:05»; год — если не текущий. */
@Composable
private fun requestDate(createdAt: Instant): String {
    val local = createdAt.toLocalDateTime(currentTimeZone())
    val day = rememberCmpDateLabeler()(local.date)
    val time = "${local.hour.toString().padStart(2, '0')}:${local.minute.toString().padStart(2, '0')}"
    return stringResource(Strings.string.communitymaps_requests_format_date_time, day, time)
}

private val CardGap = 10.dp
private val ThumbWidth = 72.dp
private val ThumbHeight = 54.dp
private val SkeletonTagWidth = 110.dp
private const val MAX_THUMBNAILS = 3
private const val SKELETON_HEAD = 0.4f
private const val SKELETON_TITLE = 0.85f
private const val SKELETON_LINE = 0.65f

private val SelectedBorderWidth = 2.dp
