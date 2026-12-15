package ru.alarmtrade.specmp.feature.communitymaps.domain.model

import kotlinx.datetime.Instant

/**
 * Опубликованная народная карта. Файлы сервера разделены по расширению имени или url: изображения — [photos],
 * остальное (PDF и т. п.) — [files]; оба списка в порядке сервера.
 */
data class CommunityMap(
    val id: Int,
    val title: String,
    val description: String?,
    val createdAt: Instant,
    val vehicle: CommunityMapVehicle,
    val photos: List<CommunityMapPhoto>,
    val files: List<CommunityMapFile>,
)

data class CommunityMapVehicle(val brand: String, val model: String, val equipment: String?, val imageUrl: String?)

data class CommunityMapPhoto(val id: Int, val url: String, val caption: String?)

/** [extension] — в нижнем регистре, `null` — у имени и url его нет. */
data class CommunityMapFile(
    val id: Int,
    val url: String,
    val fileName: String,
    val description: String?,
    val extension: String?,
)

/** [hasMore] даёт SDK: сервер не отдаёт общее количество, конец — по неполной странице. */
data class CommunityMapsPage(val items: List<CommunityMap>, val hasMore: Boolean)
