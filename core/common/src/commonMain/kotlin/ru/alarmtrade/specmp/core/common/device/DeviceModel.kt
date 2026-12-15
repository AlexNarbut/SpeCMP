package ru.alarmtrade.specmp.core.common.device

/**
 * [systemName] — в запросы и сохранение; [name] — только для показа: «Продуктовое (systemName)».
 * [subsystemId] и [title] — подсистема и её продуктовое имя, если модель из дерева подсистем.
 */
data class DeviceModel(
    val systemName: String,
    val name: String,
    val subsystemId: Long? = null,
    val title: String? = null,
) {
    companion object {
        fun of(systemName: String, title: String, subsystemId: Long? = null): DeviceModel {
            val product = title.trim()
            val name = if (product.isEmpty() || product == systemName) systemName else "$product ($systemName)"
            return DeviceModel(
                systemName = systemName,
                name = name,
                subsystemId = subsystemId,
                title = product.takeIf { it.isNotEmpty() },
            )
        }
    }
}

/** Полное имя, если [systemName] однозначно сопоставлен одной модели списка; иначе — как есть. */
fun List<DeviceModel>.displayNameOf(systemName: String): String {
    if (systemName.isBlank()) return systemName
    return filter { it.systemName.equals(systemName, ignoreCase = true) }
        .map { it.name }
        .distinct()
        .singleOrNull() ?: systemName
}

/** Сохранённое продуктовое имя [productName] важнее списка; его нет — [displayNameOf] по списку. */
fun List<DeviceModel>.displayNameOf(systemName: String, productName: String?): String =
    if (productName.isNullOrBlank()) displayNameOf(systemName) else DeviceModel.of(systemName, productName).name
