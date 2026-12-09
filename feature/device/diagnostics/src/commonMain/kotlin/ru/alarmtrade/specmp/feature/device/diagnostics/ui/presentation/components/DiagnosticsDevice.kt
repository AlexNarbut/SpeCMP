package ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_format_device
import ru.alarmtrade.specmp.core.localization.resources.diagnostics_common_value_bluetooth
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice

/** Подключённый блок для подзаголовка шапки: модель и ID. */
@Immutable
data class DiagnosticsDevice(val name: String, val id: Long)

fun AlarmDevice.toDiagnosticsDevice(): DiagnosticsDevice = DiagnosticsDevice(name = systemName, id = systemId)

/** Подзаголовок шапки раздела: «Pandora DX-4GS · ID 107131 · Bluetooth» (разделы — только по Bluetooth). */
@Composable
internal fun diagnosticsDeviceSubtitle(device: DiagnosticsDevice?): String? = device?.let {
    stringResource(
        Strings.string.diagnostics_common_format_device,
        it.name,
        it.id,
        stringResource(Strings.string.diagnostics_common_value_bluetooth),
    )
}
