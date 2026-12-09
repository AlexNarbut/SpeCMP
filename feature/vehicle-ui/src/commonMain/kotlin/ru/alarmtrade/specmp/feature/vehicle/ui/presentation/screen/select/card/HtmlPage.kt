package ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.card

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.vehicle_cap_label_engine_block
import ru.alarmtrade.specmp.core.localization.resources.vehicle_cap_label_keyless
import ru.alarmtrade.specmp.core.localization.resources.vehicle_notes_item_subtitle_details
import ru.alarmtrade.specmp.core.localization.resources.vehicle_notes_item_title_details
import ru.alarmtrade.specmp.core.localization.resources.vehicle_notes_title_important
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.core.ui.view.html.CmpHtmlPage
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.surface.CmpListItem
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarCapability
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarCard
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.CapabilityKind
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.HtmlSource
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select.VehicleSelectState

@Composable
internal fun htmlPageOf(state: VehicleSelectState, source: HtmlSource): CmpHtmlPage? {
    val card = state.card.content ?: return null
    val html = when (source) {
        is HtmlSource.Note -> card.notes.getOrNull(source.index)
        is HtmlSource.Capability -> card.capability(source.kind)?.note
    } ?: return null
    val title = when (source) {
        is HtmlSource.Note -> stringResource(Strings.string.vehicle_notes_title_important)
        is HtmlSource.Capability -> capabilityTitle(source.kind)
    }
    return CmpHtmlPage(title = title, html = html, baseUrl = state.htmlBaseUrl)
}

@Composable
internal fun HtmlDetailsItem(onClick: () -> Unit, modifier: Modifier = Modifier, title: String? = null) {
    CmpListItem(
        title = title ?: stringResource(Strings.string.vehicle_notes_item_title_details),
        subtitle = stringResource(Strings.string.vehicle_notes_item_subtitle_details),
        icon = CmpIcons.Description,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
internal fun capabilityTitle(kind: CapabilityKind): String = stringResource(
    when (kind) {
        CapabilityKind.ENGINE_BLOCK -> Strings.string.vehicle_cap_label_engine_block
        CapabilityKind.KEYLESS_BYPASS -> Strings.string.vehicle_cap_label_keyless
    },
)

private fun CarCard.capability(kind: CapabilityKind): CarCapability? = when (kind) {
    CapabilityKind.ENGINE_BLOCK -> engineBlockByCan
    CapabilityKind.KEYLESS_BYPASS -> keylessBypass
}
