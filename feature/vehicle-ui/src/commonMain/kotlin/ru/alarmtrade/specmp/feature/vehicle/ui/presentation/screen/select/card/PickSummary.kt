package ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.card

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.vehicle_card_item_subtitle_details
import ru.alarmtrade.specmp.core.localization.resources.vehicle_card_item_title_details
import ru.alarmtrade.specmp.core.localization.resources.vehicle_card_label_can
import ru.alarmtrade.specmp.core.localization.resources.vehicle_card_label_years_trim
import ru.alarmtrade.specmp.core.localization.resources.vehicle_notes_label_count
import ru.alarmtrade.specmp.core.localization.resources.vehicle_notes_title_important
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.effect.cmpPressable
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.image.CMP_CAR_PHOTO_RATIO
import ru.alarmtrade.specmp.core.ui.view.image.CmpCarPhoto
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListItem
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarCard
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.VehicleTestTags
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.model.yearsText
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.CardActions
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.tabs

private val PhotoWidthCompact = 80.dp
private val PhotoWidthWide = 160.dp

/** Сводка выбора: всё, по чему выбирают, — прямо на фоне экрана; вкладки и примечания целиком — за строками. */
@Composable
internal fun PickSummary(
    card: CarCard,
    wide: Boolean,
    actions: CardActions,
    padding: Dp,
    modifier: Modifier = Modifier,
) {
    val hasDetails = card.notes.isNotEmpty() ||
        card.tabs(withEmptyManuals = actions.onProposeUserManual != null).isNotEmpty()
    CmpColumn(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = padding, end = padding, top = padding, bottom = padding + CmpSpacing.space8),
    ) {
        Identity(summary = card.summary, wide = wide, onCopy = actions.onCopyCanCode)
        CmpDivider(modifier = Modifier.padding(top = CmpSpacing.space12))
        card.capabilities().forEach { (kind, capability) ->
            Capability(kind, capability, actions, tile = false, flat = true, modifier = Modifier.fillMaxWidth())
            CmpDivider()
        }
        if (card.notes.isNotEmpty()) {
            NotesRow(
                count = card.notes.size,
                onClick = actions.onNotesOpen,
                modifier = Modifier.padding(top = CmpSpacing.space12),
            )
        }
        if (hasDetails) {
            CmpListItem(
                title = stringResource(Strings.string.vehicle_card_item_title_details),
                subtitle = stringResource(Strings.string.vehicle_card_item_subtitle_details),
                icon = CmpIcons.Description,
                onClick = actions.onDetailsOpen,
                flat = true,
                titleMaxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = CmpSpacing.space8)
                    .testTag(VehicleTestTags.CARD_DETAILS),
            )
        }
    }
}

@Composable
private fun Identity(summary: CarSummary, wide: Boolean, onCopy: () -> Unit) {
    val colors = CmpTheme.colors
    CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
        CmpCarPhoto(
            url = summary.imageUrl,
            modifier = Modifier
                .padding(top = CmpSpacing.space4)
                .width(if (wide) PhotoWidthWide else PhotoWidthCompact)
                .aspectRatio(CMP_CAR_PHOTO_RATIO),
        )
        CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
            CmpText(
                text = "${summary.brand} ${summary.model}",
                style = if (wide) CmpTextStyle.Title2 else CmpTextStyle.Headline2,
                color = colors.foregroundOnDarkPrimaryDefault,
            )
            CmpText(
                text = stringResource(
                    Strings.string.vehicle_card_label_years_trim,
                    yearsText(summary.years),
                    summary.name,
                ),
                style = CmpTextStyle.Paragraph3,
                color = colors.foregroundOnDarkSecondaryDefault,
            )
            CmpRow(
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CmpText(
                    text = stringResource(Strings.string.vehicle_card_label_can).uppercase(),
                    style = CmpTextStyle.Additional0,
                    color = colors.foregroundOnDarkSecondaryDefault,
                )
                CmpText(
                    text = AnnotatedString(summary.canCode, SpanStyle(fontFamily = FontFamily.Monospace)),
                    style = CmpTextStyle.Headline2,
                    color = colors.foregroundOnDarkPrimaryDefault,
                )
                CanCopyButton(code = summary.canCode, onCopy = onCopy)
            }
        }
    }
}

@Composable
private fun NotesRow(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardSmall)
    CmpRow(
        modifier = modifier
            .fillMaxWidth()
            .cmpPressable(onClick = onClick, shape = shape)
            .background(colors.warningHighlight, shape)
            .border(CmpBorderWidth.listItem, colors.borderHighlight, shape)
            .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space12)
            .testTag(VehicleTestTags.NOTES_ROW),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(
            icon = CmpIcons.Warning,
            contentDescription = null,
            tint = colors.warningDefault,
            modifier = Modifier.size(CmpSize.iconM),
        )
        CmpColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
            CmpText(
                text = stringResource(Strings.string.vehicle_notes_title_important),
                style = CmpTextStyle.Headline3,
                color = colors.foregroundOnDarkPrimaryDefault,
            )
            CmpText(
                text = pluralStringResource(Strings.plurals.vehicle_notes_label_count, count, count),
                style = CmpTextStyle.Paragraph3,
                color = colors.foregroundOnDarkSecondaryDefault,
            )
        }
        CmpIcon(
            icon = CmpIcons.ChevronRight,
            contentDescription = null,
            tint = colors.warningDefault,
            modifier = Modifier.size(CmpSize.iconM),
        )
    }
}
