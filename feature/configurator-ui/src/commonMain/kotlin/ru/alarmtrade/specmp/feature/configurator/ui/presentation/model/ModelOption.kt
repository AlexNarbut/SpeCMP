package ru.alarmtrade.specmp.feature.configurator.ui.presentation.model

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.core.common.device.DeviceModel
import ru.alarmtrade.specmp.core.common.device.displayNameOf

/** [systemName] — значение фильтра, [name] — подпись. */
@Immutable
internal data class ModelOption(val systemName: String, val name: String)

internal fun <T> List<T>.modelOptions(
    catalog: List<DeviceModel>,
    selected: String?,
    deviceName: (T) -> String,
): List<ModelOption> = (map(deviceName) + listOfNotNull(selected)).distinct()
    .map { ModelOption(systemName = it, name = catalog.displayNameOf(it)) }
    .sortedWith(compareBy<ModelOption> { it.name.lowercase() }.thenBy { it.systemName })

internal fun matchesModel(deviceName: String, filter: String?): Boolean =
    filter == null || deviceName.equals(filter, ignoreCase = true)
