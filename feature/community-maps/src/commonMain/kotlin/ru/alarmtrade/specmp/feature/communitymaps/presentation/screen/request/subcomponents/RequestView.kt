package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request.subcomponents

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.common.phone.PhoneNumbers
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_code
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_name
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_not_set
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_phone
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_untitled_view
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_vehicle
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_label_year
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_about
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_moderator_comment
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_request_title_photos_count
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpFlowRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpCard
import ru.alarmtrade.specmp.core.ui.view.surface.CmpTag
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.icon
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.label
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.note
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.tone

/** Заявка только для чтения: статус и комментарий модератора, «О карте», авто и контакт, фото (тап — галерея). */
@Composable
internal fun RequestView(request: MapRequest, onPhotoOpen: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val twoColumns = fitsTwoColumns(maxWidth - CmpSpacing.space16 * 2)
        CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
            StatusBlock(request)
            ViewCard {
                CmpText(
                    text = stringResource(Strings.string.communitymaps_request_title_about),
                    style = CmpTextStyle.Headline3,
                    color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
                )
                CmpText(
                    text = request.title ?: stringResource(Strings.string.communitymaps_request_label_untitled_view),
                    style = CmpTextStyle.Headline1,
                )
                request.description?.let { CmpText(text = it, style = CmpTextStyle.Paragraph1) }
            }
            ViewCard(gap = 0.dp) { DetailRows(request) }
            if (request.photos.isNotEmpty()) {
                ViewCard {
                    CmpText(
                        text = stringResource(
                            Strings.string.communitymaps_request_title_photos_count,
                            request.photos.size,
                        ),
                        style = CmpTextStyle.Headline2,
                    )
                    RequestPhotoGrid(
                        photos = request.photos.toImmutableList(),
                        columns = if (twoColumns) WIDE_COLUMNS else COLUMNS,
                        onOpen = onPhotoOpen,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBlock(request: MapRequest) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        CmpTag(text = stringResource(request.status.label), tone = request.status.tone, icon = request.status.icon)
        request.status.note()?.let { note ->
            CmpText(text = note, style = CmpTextStyle.Paragraph2)
        }
        request.moderatorComment?.let { comment ->
            CmpBanner(
                text = comment,
                title = stringResource(Strings.string.communitymaps_request_title_moderator_comment),
                tone = if (request.status == MapRequestStatus.REJECTED) CmpBannerTone.Error else CmpBannerTone.Info,
                icon = CmpIcons.Chat,
            )
        }
    }
}

@Composable
private fun DetailRows(request: MapRequest) {
    val vehicle = listOfNotNull(request.vehicle.brand, request.vehicle.model).joinToString(" ").ifEmpty { null }
    val rows = listOf(
        Strings.string.communitymaps_request_label_vehicle to vehicle,
        Strings.string.communitymaps_request_label_year to request.vehicle.year?.toString(),
        Strings.string.communitymaps_request_label_code to request.vehicle.code,
        Strings.string.communitymaps_request_label_name to request.contact.name,
        Strings.string.communitymaps_request_label_phone to request.contact.phone?.let {
            PhoneNumbers.format(PhoneNumbers.fromRaw(it))
        },
    )
    rows.forEachIndexed { index, (label, value) ->
        if (index > 0) CmpDivider()
        DetailRow(label, value)
    }
}

@Composable
private fun DetailRow(label: StringResource, value: String?) {
    val colors = CmpTheme.colors
    CmpFlowRow(
        modifier = Modifier.fillMaxWidth().padding(vertical = CmpSpacing.space12),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
    ) {
        CmpText(
            text = stringResource(label),
            style = CmpTextStyle.Paragraph2,
            color = colors.foregroundOnDarkSecondaryDefault,
            modifier = Modifier.padding(end = CmpSpacing.space8),
        )
        CmpText(
            text = value ?: stringResource(Strings.string.communitymaps_request_label_not_set),
            style = CmpTextStyle.Headline2,
            color = value?.let { colors.foregroundOnDarkPrimaryDefault } ?: colors.foregroundOnDarkSecondaryDefault,
        )
    }
}

@Composable
private fun ViewCard(gap: Dp = CmpSpacing.space12, content: @Composable () -> Unit) {
    CmpCard(
        modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(CmpBorderWidth.listItem, CmpTheme.colors.borderHighlight),
    ) {
        CmpColumn(
            modifier = Modifier.padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) { content() }
    }
}

private const val COLUMNS = 2
private const val WIDE_COLUMNS = 3
