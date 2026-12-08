package ru.alarmtrade.specmp.feature.mountassistant.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_block_msg_factory_can
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_a11y_collapse
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_a11y_expand
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_btn_can_update
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_value_ble
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_value_can
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_value_can_code
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_value_can_factory
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_value_firmware
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_value_offline
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_value_serial
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_value_unknown_model
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_value_usb
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBanner
import ru.alarmtrade.specmp.core.ui.view.banner.CmpBannerTone
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpFlowRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.surface.CmpTag
import ru.alarmtrade.specmp.core.ui.view.surface.CmpTagTone
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.AssistantTransport
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.DeviceFacts

internal const val HEADER_TAG = "mountassistant_header"

/** [wide] — в колонке пульта на Expanded: без фона и свёртки. [onToggle] `null` — не сворачивается. */
@Composable
internal fun DeviceHeader(
    facts: DeviceFacts,
    collapsed: Boolean,
    wide: Boolean,
    onToggle: (() -> Unit)?,
    onCanUpdate: () -> Unit,
) {
    if (collapsed && onToggle != null) {
        CollapsedHeader(facts, onToggle)
        return
    }
    val colors = CmpTheme.colors
    CmpColumn(
        modifier = Modifier.fillMaxWidth().testTag(HEADER_TAG)
            .then(
                if (wide) {
                    Modifier
                } else {
                    Modifier.background(colors.backgroundSurfaceUltraHighlight)
                        .padding(
                            start = CmpSpacing.screenPaddingH,
                            end = CmpSpacing.space12,
                            top = CmpSpacing.space12,
                            bottom = CmpSpacing.space12,
                        )
                },
            ),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
    ) {
        CmpRow(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            CmpText(text = facts.title, modifier = Modifier.weight(1f), style = CmpTextStyle.Headline1)
            if (onToggle != null) {
                CmpIconButton(
                    onClick = onToggle,
                    icon = CmpIcons.KeyboardArrowUp,
                    contentDescription = stringResource(Strings.string.mountassistant_header_a11y_collapse),
                )
            }
        }
        CmpFlowRow(
            modifier = Modifier.padding(end = if (wide) 0.dp else CmpSpacing.space12),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        ) {
            CmpTag(text = transportText(facts.transport), icon = transportIcon(facts.transport))
            CmpTag(
                text = stringResource(Strings.string.mountassistant_header_value_firmware, facts.firmwareVersion),
                icon = CmpIcons.Memory,
            )
            CanPill(facts)
            if (!facts.online) {
                CmpTag(
                    text = stringResource(Strings.string.mountassistant_header_value_offline),
                    icon = CmpIcons.CloudOff,
                )
            }
        }
        if (facts.factoryCan) {
            CmpBanner(
                text = stringResource(Strings.string.mountassistant_block_msg_factory_can),
                modifier = Modifier.padding(end = if (wide) 0.dp else CmpSpacing.space12),
                tone = CmpBannerTone.Warning,
                icon = CmpIcons.Lock,
                actionLabel = stringResource(Strings.string.mountassistant_header_btn_can_update),
                onAction = onCanUpdate,
            )
        }
    }
    if (!wide) CmpDivider()
}

@Composable
private fun CanPill(facts: DeviceFacts) {
    val can = facts.can
    when {
        !facts.inDatabase -> CmpTag(
            text = stringResource(Strings.string.mountassistant_header_value_unknown_model),
            tone = CmpTagTone.Warning,
            icon = CmpIcons.HelpOutline,
        )

        can == null -> Unit

        can.factory -> CmpTag(
            text = stringResource(Strings.string.mountassistant_header_value_can_factory),
            tone = CmpTagTone.Warning,
            icon = CmpIcons.Warning,
        )

        else -> CmpTag(
            text = if (can.code != null && can.version != null) {
                stringResource(Strings.string.mountassistant_header_value_can_code, can.version, can.code)
            } else {
                stringResource(Strings.string.mountassistant_header_value_can, can.version ?: can.code.orEmpty())
            },
            tone = CmpTagTone.Success,
            icon = CmpIcons.CheckCircle,
        )
    }
}

@Composable
private fun CollapsedHeader(facts: DeviceFacts, onToggle: () -> Unit) {
    val colors = CmpTheme.colors
    val description = stringResource(Strings.string.mountassistant_header_a11y_expand)
    CmpRow(
        modifier = Modifier.fillMaxWidth().heightIn(min = CmpSize.touchMin + CmpSpacing.space8).testTag(HEADER_TAG)
            .background(colors.backgroundSurfaceUltraHighlight)
            .clickable(onClickLabel = description, onClick = onToggle)
            .padding(horizontal = CmpSpacing.screenPaddingH),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CmpIcon(
            icon = transportIcon(facts.transport),
            contentDescription = null,
            modifier = Modifier.size(CmpSize.iconM),
            tint = colors.brandPrimaryDefault,
        )
        CmpRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CmpText(
                text = facts.title,
                modifier = Modifier.weight(1f, fill = false),
                style = CmpTextStyle.Headline3,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            CmpText(
                text = facts.firmwareVersion + facts.can?.version?.let { " · CAN $it" }.orEmpty(),
                style = CmpTextStyle.Paragraph3,
                color = colors.foregroundOnDarkSecondaryDefault,
                maxLines = 1,
            )
        }
        if (facts.factoryCan) {
            CmpIcon(icon = CmpIcons.Warning, contentDescription = null, tint = colors.warningDefault)
        }
        if (!facts.online) {
            CmpIcon(
                icon = CmpIcons.CloudOff,
                contentDescription = null,
                tint = colors.foregroundOnDarkSecondaryDefault,
            )
        }
        CmpIcon(
            icon = CmpIcons.KeyboardArrowDown,
            contentDescription = null,
            modifier = Modifier.size(CmpSize.iconM),
            tint = colors.foregroundOnDarkSecondaryDefault,
        )
    }
    CmpDivider()
}

@Composable
internal fun transportText(transport: AssistantTransport): String = stringResource(
    when (transport) {
        AssistantTransport.BLE -> Strings.string.mountassistant_header_value_ble
        AssistantTransport.USB -> Strings.string.mountassistant_header_value_usb
        AssistantTransport.SERIAL -> Strings.string.mountassistant_header_value_serial
    },
)

private fun transportIcon(transport: AssistantTransport): CmpIcons = when (transport) {
    AssistantTransport.BLE -> CmpIcons.Bluetooth
    AssistantTransport.USB, AssistantTransport.SERIAL -> CmpIcons.Usb
}
