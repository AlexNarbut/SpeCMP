package ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.card

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.vehicle_cap_label_engine_block
import ru.alarmtrade.specmp.core.localization.resources.vehicle_cap_label_keyless
import ru.alarmtrade.specmp.core.localization.resources.vehicle_card_a11y_copy
import ru.alarmtrade.specmp.core.localization.resources.vehicle_card_btn_archive
import ru.alarmtrade.specmp.core.localization.resources.vehicle_card_label_can
import ru.alarmtrade.specmp.core.localization.resources.vehicle_card_label_years_trim
import ru.alarmtrade.specmp.core.localization.resources.vehicle_notes_btn_collapse
import ru.alarmtrade.specmp.core.localization.resources.vehicle_notes_btn_expand
import ru.alarmtrade.specmp.core.localization.resources.vehicle_notes_btn_expand_count
import ru.alarmtrade.specmp.core.localization.resources.vehicle_notes_item_title_details_num
import ru.alarmtrade.specmp.core.localization.resources.vehicle_notes_title_important
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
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
import ru.alarmtrade.specmp.core.ui.view.text.CmpHtmlText
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.core.ui.view.text.cmpHtmlPlainText
import ru.alarmtrade.specmp.core.ui.view.text.isCmpSimpleHtml
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarCapability
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarCard
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.VehicleTestTags
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.components.CapBadge
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.components.CapTileMinHeight
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.components.CarPhoto
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.components.PHOTO_RATIO
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.model.yearsText
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.CapabilityKind
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.CardActions
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.HtmlSource

private const val NOTE_COLLAPSE_CHARS = 140
private const val NOTE_COLLAPSED_LINES = 3

private val PhotoWidthWide = 200.dp
private val PhotoWidthCompact = 120.dp
private val CanStripMinHeight = 64.dp

@Composable
internal fun CardHeader(
    card: CarCard,
    wide: Boolean,
    notesExpanded: Boolean,
    actions: CardActions,
    modifier: Modifier = Modifier,
) {
    val summary = card.summary
    val colors = CmpTheme.colors
    CmpColumn(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
        CmpRow(
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CarPhoto(
                url = summary.imageUrl,
                modifier = Modifier.width(if (wide) PhotoWidthWide else PhotoWidthCompact).aspectRatio(PHOTO_RATIO),
            )
            CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
                CmpText(
                    text = "${summary.brand} ${summary.model}",
                    style = if (wide) CmpTextStyle.Title2 else CmpTextStyle.Headline1,
                    color = colors.foregroundOnDarkPrimaryDefault,
                    autoSize = true,
                )
                CmpText(
                    text = stringResource(
                        Strings.string.vehicle_card_label_years_trim,
                        yearsText(summary.years),
                        summary.name,
                    ),
                    style = CmpTextStyle.Paragraph2,
                    color = colors.foregroundOnDarkSecondaryDefault,
                    autoSize = true,
                )
            }
        }
        val capabilities = listOfNotNull(
            card.engineBlockByCan?.let { CapabilityKind.ENGINE_BLOCK to it },
            card.keylessBypass?.let { CapabilityKind.KEYLESS_BYPASS to it },
        )
        if (wide && capabilities.isNotEmpty()) {
            CmpRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            ) {
                CanCode(
                    code = summary.canCode,
                    tile = true,
                    onCopy = actions.onCopyCanCode,
                    modifier = Modifier.weight(1f),
                )
                capabilities.forEach { (kind, capability) ->
                    Capability(kind, capability, actions, tile = true, modifier = Modifier.weight(1f))
                }
            }
        } else {
            CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
                CanCode(
                    code = summary.canCode,
                    tile = false,
                    onCopy = actions.onCopyCanCode,
                    modifier = Modifier.fillMaxWidth(),
                )
                capabilities.forEach { (kind, capability) ->
                    Capability(kind, capability, actions, tile = false, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        actions.onOpenFirmwareArchive?.let { onArchive ->
            CmpButton(
                text = stringResource(Strings.string.vehicle_card_btn_archive, summary.canCode),
                onClick = { onArchive(summary.canCode) },
                type = CmpButtonType.Tertiary,
                size = CmpButtonSize.S,
                icon = CmpIcons.History,
                maxLines = 2,
                uppercase = false,
            )
        }
        if (card.notes.isNotEmpty()) {
            Notes(
                notes = card.notes,
                expanded = notesExpanded,
                onToggle = actions.onNotesToggle,
                onOpenDetails = { index -> actions.onHtmlOpen(HtmlSource.Note(index)) },
            )
        }
    }
}

@Composable
private fun Capability(
    kind: CapabilityKind,
    capability: CarCapability,
    actions: CardActions,
    tile: Boolean,
    modifier: Modifier = Modifier,
) {
    val (label, tag) = when (kind) {
        CapabilityKind.ENGINE_BLOCK -> Strings.string.vehicle_cap_label_engine_block to "lock"
        CapabilityKind.KEYLESS_BYPASS -> Strings.string.vehicle_cap_label_keyless to "keyless"
    }
    CapBadge(
        label = stringResource(label),
        capability = capability,
        onNote = { actions.onCapabilityNote(kind) },
        tile = tile,
        modifier = modifier.testTag(VehicleTestTags.capability(tag)),
    )
}

@Composable
private fun CanCode(code: String, tile: Boolean, onCopy: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val label = stringResource(Strings.string.vehicle_card_label_can).uppercase()
    val codeText = AnnotatedString(code, SpanStyle(fontFamily = FontFamily.Monospace))
    val codeStyle = if (tile) CmpTextStyle.Title1 else CmpTextStyle.Title2
    val copy: @Composable () -> Unit = {
        CmpIconButton(
            onClick = onCopy,
            icon = CmpIcons.ContentCopy,
            contentDescription = stringResource(Strings.string.vehicle_card_a11y_copy, code),
            tint = colors.brandPrimaryDefault,
            modifier = Modifier.testTag(VehicleTestTags.CAN_COPY),
        )
    }
    val shape = RoundedCornerShape(CmpRadius.cardSmall)
    val surface = Modifier
        .background(colors.brandPrimaryHighlight, shape)
        .border(CmpBorderWidth.listItem, colors.borderHighlight, shape)
    if (tile) {
        CmpBox(modifier = modifier.heightIn(min = CapTileMinHeight).then(surface)) {
            CmpColumn(
                modifier = Modifier.padding(CmpSpacing.space12),
                verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            ) {
                CmpText(
                    text = label,
                    style = CmpTextStyle.Additional0,
                    color = colors.brandPrimaryDefault,
                    autoSize = true,
                )
                CmpText(
                    text = codeText,
                    style = codeStyle,
                    color = colors.foregroundOnDarkPrimaryDefault,
                    autoSize = true,
                )
            }
            CmpBox(modifier = Modifier.align(Alignment.TopEnd)) { copy() }
        }
    } else {
        CmpRow(
            modifier = modifier
                .heightIn(min = CanStripMinHeight)
                .then(surface)
                .padding(start = CmpSpacing.space16, end = CmpSpacing.space4),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CmpText(text = label, style = CmpTextStyle.Additional0, color = colors.brandPrimaryDefault, autoSize = true)
            CmpText(
                text = codeText,
                style = codeStyle,
                color = colors.foregroundOnDarkPrimaryDefault,
                autoSize = true,
                modifier = Modifier.weight(1f),
            )
            copy()
        }
    }
}

private class NotesSplit(val simple: List<String>, val detailed: List<Int>, val collapsible: Boolean)

private fun splitNotes(notes: List<String>): NotesSplit {
    val (simple, detailed) = notes.indices.partition { isCmpSimpleHtml(notes[it]) }
    val simpleNotes = simple.map { notes[it] }
    val collapsible = simpleNotes.size > 1 ||
        simpleNotes.firstOrNull()?.let { cmpHtmlPlainText(it).length > NOTE_COLLAPSE_CHARS } == true
    return NotesSplit(simpleNotes, detailed, collapsible)
}

@Composable
private fun Notes(notes: List<String>, expanded: Boolean, onToggle: () -> Unit, onOpenDetails: (Int) -> Unit) {
    val colors = CmpTheme.colors
    val split = remember(notes) { splitNotes(notes) }
    val shape = RoundedCornerShape(CmpRadius.cardMedium)
    CmpColumn(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.warningHighlight, shape)
            .border(CmpBorderWidth.listItem, colors.borderHighlight, shape)
            .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space12),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        CmpRow(
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CmpIcon(icon = CmpIcons.PriorityHigh, contentDescription = null, tint = colors.warningDefault)
            CmpText(
                text = stringResource(Strings.string.vehicle_notes_title_important),
                style = CmpTextStyle.Headline2,
                color = colors.foregroundOnDarkPrimaryDefault,
            )
        }
        SimpleNotes(split = split, expanded = expanded, onToggle = onToggle)
        split.detailed.forEachIndexed { position, index ->
            HtmlDetailsItem(
                onClick = { onOpenDetails(index) },
                title = if (split.detailed.size > 1) {
                    stringResource(Strings.string.vehicle_notes_item_title_details_num, position + 1)
                } else {
                    null
                },
                modifier = Modifier.testTag(VehicleTestTags.noteDetails(index)),
            )
        }
    }
}

@Composable
private fun SimpleNotes(split: NotesSplit, expanded: Boolean, onToggle: () -> Unit) {
    val color = CmpTheme.colors.foregroundOnDarkPrimaryDefault
    val first = split.simple.firstOrNull() ?: return
    if (expanded || !split.collapsible) {
        split.simple.forEach { CmpHtmlText(html = it, color = color, style = CmpTextStyle.Paragraph2) }
    } else {
        CmpHtmlText(html = first, maxLines = NOTE_COLLAPSED_LINES, color = color, style = CmpTextStyle.Paragraph2)
    }
    if (split.collapsible) {
        CmpButton(
            text = when {
                expanded -> stringResource(Strings.string.vehicle_notes_btn_collapse)

                split.simple.size > 1 -> stringResource(
                    Strings.string.vehicle_notes_btn_expand_count,
                    split.simple.size,
                )

                else -> stringResource(Strings.string.vehicle_notes_btn_expand)
            },
            onClick = onToggle,
            type = CmpButtonType.Tertiary,
            size = CmpButtonSize.S,
            maxLines = 2,
            uppercase = false,
            modifier = Modifier.testTag(VehicleTestTags.NOTES_TOGGLE),
        )
    }
}
