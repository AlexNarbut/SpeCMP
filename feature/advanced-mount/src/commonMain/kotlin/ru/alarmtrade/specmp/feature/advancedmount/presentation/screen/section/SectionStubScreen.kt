package ru.alarmtrade.specmp.feature.advancedmount.presentation.screen.section

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_common_a11y_back
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_extras_title_remote_sync
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_msg_stub
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_assistant
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_bypass_learning
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_can_diagnostics
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_check_state
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_climate
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_clone
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_community_maps
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_configurator
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_dynamic_devices
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_event_history
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_firmware_update
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_fuel_calibration
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_heater
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_mount_passport
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_outputs_diagnostics
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_settings
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_signal_log
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_support_chat
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_system_devices
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_tech_requests
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_vehicles
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_subtitle_voice_firmware
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_assistant
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_bypass_learning
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_can_diagnostics
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_check_state
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_climate
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_clone
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_community_maps
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_configurator
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_dynamic_devices
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_event_history
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_firmware_update
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_fuel_calibration
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_heater
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_mount_passport
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_outputs_diagnostics
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_settings
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_signal_log
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_support_chat
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_system_devices
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_tech_requests
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_vehicles
import ru.alarmtrade.specmp.core.localization.resources.advancedmount_sections_title_voice_firmware
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpIconButton
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.navigation.CmpTopAppBar
import ru.alarmtrade.specmp.core.ui.view.scaffold.CmpScaffold
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.advancedmount.presentation.model.MountExtra
import ru.alarmtrade.specmp.feature.advancedmount.presentation.model.MountSection
import specmp.feature.advanced_mount.generated.resources.Res
import specmp.feature.advanced_mount.generated.resources.mount_remote_sync
import specmp.feature.advanced_mount.generated.resources.mount_section_assistant
import specmp.feature.advanced_mount.generated.resources.mount_section_bypass_learning
import specmp.feature.advanced_mount.generated.resources.mount_section_can_diagnostics
import specmp.feature.advanced_mount.generated.resources.mount_section_check_state
import specmp.feature.advanced_mount.generated.resources.mount_section_climate
import specmp.feature.advanced_mount.generated.resources.mount_section_clone
import specmp.feature.advanced_mount.generated.resources.mount_section_community_maps
import specmp.feature.advanced_mount.generated.resources.mount_section_configurator
import specmp.feature.advanced_mount.generated.resources.mount_section_dynamic_devices
import specmp.feature.advanced_mount.generated.resources.mount_section_event_history
import specmp.feature.advanced_mount.generated.resources.mount_section_firmware_update
import specmp.feature.advanced_mount.generated.resources.mount_section_fuel_calibration
import specmp.feature.advanced_mount.generated.resources.mount_section_heater
import specmp.feature.advanced_mount.generated.resources.mount_section_mount_passport
import specmp.feature.advanced_mount.generated.resources.mount_section_outputs_diagnostics
import specmp.feature.advanced_mount.generated.resources.mount_section_settings
import specmp.feature.advanced_mount.generated.resources.mount_section_signal_log
import specmp.feature.advanced_mount.generated.resources.mount_section_support_chat
import specmp.feature.advanced_mount.generated.resources.mount_section_system_devices
import specmp.feature.advanced_mount.generated.resources.mount_section_tech_requests
import specmp.feature.advanced_mount.generated.resources.mount_section_vehicles
import specmp.feature.advanced_mount.generated.resources.mount_section_voice_firmware

private class SectionRes(val title: StringResource, val subtitle: StringResource, val icon: DrawableResource)

private val MountSection.res: SectionRes
    get() = when (this) {
        MountSection.ASSISTANT -> SectionRes(
            Strings.string.advancedmount_sections_title_assistant,
            Strings.string.advancedmount_sections_subtitle_assistant,
            Res.drawable.mount_section_assistant,
        )

        MountSection.FIRMWARE_UPDATE -> SectionRes(
            Strings.string.advancedmount_sections_title_firmware_update,
            Strings.string.advancedmount_sections_subtitle_firmware_update,
            Res.drawable.mount_section_firmware_update,
        )

        MountSection.SETTINGS -> SectionRes(
            Strings.string.advancedmount_sections_title_settings,
            Strings.string.advancedmount_sections_subtitle_settings,
            Res.drawable.mount_section_settings,
        )

        MountSection.CONFIGURATOR -> SectionRes(
            Strings.string.advancedmount_sections_title_configurator,
            Strings.string.advancedmount_sections_subtitle_configurator,
            Res.drawable.mount_section_configurator,
        )

        MountSection.BYPASS_LEARNING -> SectionRes(
            Strings.string.advancedmount_sections_title_bypass_learning,
            Strings.string.advancedmount_sections_subtitle_bypass_learning,
            Res.drawable.mount_section_bypass_learning,
        )

        MountSection.CLONE -> SectionRes(
            Strings.string.advancedmount_sections_title_clone,
            Strings.string.advancedmount_sections_subtitle_clone,
            Res.drawable.mount_section_clone,
        )

        MountSection.SYSTEM_DEVICES -> SectionRes(
            Strings.string.advancedmount_sections_title_system_devices,
            Strings.string.advancedmount_sections_subtitle_system_devices,
            Res.drawable.mount_section_system_devices,
        )

        MountSection.MOUNT_PASSPORT -> SectionRes(
            Strings.string.advancedmount_sections_title_mount_passport,
            Strings.string.advancedmount_sections_subtitle_mount_passport,
            Res.drawable.mount_section_mount_passport,
        )

        MountSection.SIGNAL_LOG -> SectionRes(
            Strings.string.advancedmount_sections_title_signal_log,
            Strings.string.advancedmount_sections_subtitle_signal_log,
            Res.drawable.mount_section_signal_log,
        )

        MountSection.DYNAMIC_DEVICES -> SectionRes(
            Strings.string.advancedmount_sections_title_dynamic_devices,
            Strings.string.advancedmount_sections_subtitle_dynamic_devices,
            Res.drawable.mount_section_dynamic_devices,
        )

        MountSection.CLIMATE -> SectionRes(
            Strings.string.advancedmount_sections_title_climate,
            Strings.string.advancedmount_sections_subtitle_climate,
            Res.drawable.mount_section_climate,
        )

        MountSection.CAN_DIAGNOSTICS -> SectionRes(
            Strings.string.advancedmount_sections_title_can_diagnostics,
            Strings.string.advancedmount_sections_subtitle_can_diagnostics,
            Res.drawable.mount_section_can_diagnostics,
        )

        MountSection.OUTPUTS_DIAGNOSTICS -> SectionRes(
            Strings.string.advancedmount_sections_title_outputs_diagnostics,
            Strings.string.advancedmount_sections_subtitle_outputs_diagnostics,
            Res.drawable.mount_section_outputs_diagnostics,
        )

        MountSection.HEATER -> SectionRes(
            Strings.string.advancedmount_sections_title_heater,
            Strings.string.advancedmount_sections_subtitle_heater,
            Res.drawable.mount_section_heater,
        )

        MountSection.FUEL_CALIBRATION -> SectionRes(
            Strings.string.advancedmount_sections_title_fuel_calibration,
            Strings.string.advancedmount_sections_subtitle_fuel_calibration,
            Res.drawable.mount_section_fuel_calibration,
        )

        MountSection.CHECK_STATE -> SectionRes(
            Strings.string.advancedmount_sections_title_check_state,
            Strings.string.advancedmount_sections_subtitle_check_state,
            Res.drawable.mount_section_check_state,
        )

        MountSection.EVENT_HISTORY -> SectionRes(
            Strings.string.advancedmount_sections_title_event_history,
            Strings.string.advancedmount_sections_subtitle_event_history,
            Res.drawable.mount_section_event_history,
        )

        MountSection.TECH_REQUESTS -> SectionRes(
            Strings.string.advancedmount_sections_title_tech_requests,
            Strings.string.advancedmount_sections_subtitle_tech_requests,
            Res.drawable.mount_section_tech_requests,
        )

        MountSection.SUPPORT_CHAT -> SectionRes(
            Strings.string.advancedmount_sections_title_support_chat,
            Strings.string.advancedmount_sections_subtitle_support_chat,
            Res.drawable.mount_section_support_chat,
        )

        MountSection.VOICE_FIRMWARE -> SectionRes(
            Strings.string.advancedmount_sections_title_voice_firmware,
            Strings.string.advancedmount_sections_subtitle_voice_firmware,
            Res.drawable.mount_section_voice_firmware,
        )

        MountSection.COMMUNITY_MAPS -> SectionRes(
            Strings.string.advancedmount_sections_title_community_maps,
            Strings.string.advancedmount_sections_subtitle_community_maps,
            Res.drawable.mount_section_community_maps,
        )

        MountSection.VEHICLES -> SectionRes(
            Strings.string.advancedmount_sections_title_vehicles,
            Strings.string.advancedmount_sections_subtitle_vehicles,
            Res.drawable.mount_section_vehicles,
        )
    }

@Composable
internal fun sectionTitle(section: MountSection): String = stringResource(section.res.title)

@Composable
internal fun sectionSubtitle(section: MountSection): String = stringResource(section.res.subtitle)

@Composable
internal fun sectionPainter(section: MountSection): Painter = painterResource(section.res.icon)

@Composable
private fun extraTitle(extra: MountExtra): String = stringResource(
    when (extra) {
        MountExtra.REMOTE_SYNC -> Strings.string.advancedmount_extras_title_remote_sync
    },
)

@Composable
internal fun SectionStubScreen(section: MountSection, deviceTitle: String, onBack: () -> Unit) {
    StubScreen(
        title = sectionTitle(section),
        deviceTitle = deviceTitle,
        icon = sectionPainter(section),
        onBack = onBack,
    )
}

@Composable
internal fun ExtraStubScreen(extra: MountExtra, deviceTitle: String, onBack: () -> Unit) {
    val icon = when (extra) {
        MountExtra.REMOTE_SYNC -> painterResource(Res.drawable.mount_remote_sync)
    }
    StubScreen(title = extraTitle(extra), deviceTitle = deviceTitle, icon = icon, onBack = onBack)
}

@Composable
private fun StubScreen(title: String, deviceTitle: String, icon: Painter?, onBack: () -> Unit) {
    val colors = CmpTheme.colors
    CmpScaffold(
        topBar = {
            CmpTopAppBar(
                title = title,
                subtitle = deviceTitle.takeIf { it.isNotBlank() },
                navigationIcon = {
                    CmpIconButton(
                        onClick = onBack,
                        icon = CmpIcons.ArrowBack,
                        contentDescription = stringResource(Strings.string.advancedmount_common_a11y_back),
                    )
                },
            )
        },
    ) { padding ->
        CmpColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(CmpSpacing.screenPaddingH),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16, Alignment.CenterVertically),
        ) {
            CmpBox(
                modifier = Modifier.size(StubHeroSize).background(colors.brandPrimaryHighlight, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (icon != null) {
                    CmpIcon(
                        painter = icon,
                        contentDescription = null,
                        modifier = Modifier.size(CmpSize.iconXl),
                        tint = colors.brandPrimaryDefault,
                    )
                } else {
                    CmpIcon(icon = CmpIcons.Info, contentDescription = null, tint = colors.brandPrimaryDefault)
                }
            }
            CmpText(
                text = stringResource(Strings.string.advancedmount_sections_msg_stub),
                style = CmpTextStyle.Paragraph2,
                color = colors.foregroundOnDarkSecondaryDefault,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private val StubHeroSize = 88.dp
