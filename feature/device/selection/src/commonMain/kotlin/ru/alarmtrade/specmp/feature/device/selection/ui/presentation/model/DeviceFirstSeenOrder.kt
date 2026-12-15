package ru.alarmtrade.specmp.feature.device.selection.ui.presentation.model

import androidx.compose.runtime.Immutable

/**
 * Порядок списка поиска — по первому появлению устройства: строки не прыгают между эмитами скана, а пропавшее
 * и вернувшееся устройство встаёт на прежнее место.
 */
@Immutable
internal data class DeviceFirstSeenOrder(private val ids: List<String> = emptyList()) {

    fun with(items: List<DeviceUiItem>): DeviceFirstSeenOrder {
        val known = ids.toSet()
        val added = items.map { it.id }.filter { it !in known }.distinct()
        return if (added.isEmpty()) this else DeviceFirstSeenOrder(ids + added)
    }

    fun arrange(items: List<DeviceUiItem>): List<DeviceUiItem> {
        val position = ids.withIndex().associate { (index, id) -> id to index }
        return items.sortedBy { position[it.id] ?: Int.MAX_VALUE }
    }
}
