package ru.alarmtrade.specmp.feature.mountassistantv2.presentation.components

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_value_ble
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_value_serial
import ru.alarmtrade.specmp.core.localization.resources.mountassistant_header_value_usb
import ru.alarmtrade.specmp.feature.mountassistant.domain.model.AssistantTransport

@Composable
internal fun transportText(transport: AssistantTransport): String = stringResource(
    when (transport) {
        AssistantTransport.BLE -> Strings.string.mountassistant_header_value_ble
        AssistantTransport.USB -> Strings.string.mountassistant_header_value_usb
        AssistantTransport.SERIAL -> Strings.string.mountassistant_header_value_serial
    },
)
