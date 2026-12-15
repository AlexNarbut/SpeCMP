package ru.alarmtrade.specmp.feature.communitymaps.data.mapper

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import ru.alarmtrade.specialist.domain.userManuals.UserManual
import ru.alarmtrade.specialist.domain.userManuals.UserManualFile
import ru.alarmtrade.specialist.domain.userManuals.UserManualsPage
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapFile
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapVehicle
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMapsPage

private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif")

internal fun UserManualsPage.toDomain(): CommunityMapsPage = CommunityMapsPage(items.map { it.toDomain() }, hasMore)

// Сервер отдаёт дату без пояса; считаем её UTC, как у заявок на техпомощь.
internal fun UserManual.toDomain(): CommunityMap {
    val (images, others) = files.filter { it.fileUrl.isNotBlank() }.sortedBy { it.order }.partition { it.isImage() }
    return CommunityMap(
        id = id,
        title = title,
        description = description.ifBlank { null },
        createdAt = createDate.toInstant(TimeZone.UTC),
        vehicle = CommunityMapVehicle(
            brand = vehicleBrand,
            model = vehicleModel,
            equipment = vehicleEquipment.ifBlank { null },
            imageUrl = vehicleImageUrl.ifBlank { null },
        ),
        photos = images.map { CommunityMapPhoto(it.id, it.fileUrl, it.description.ifBlank { null }) },
        files = others.map {
            CommunityMapFile(it.id, it.fileUrl, it.fileName, it.description.ifBlank { null }, it.extension())
        },
    )
}

private fun UserManualFile.isImage(): Boolean = extension() in IMAGE_EXTENSIONS

private fun UserManualFile.extension(): String? =
    extensionOf(fileName) ?: extensionOf(fileUrl.substringBefore('?').substringBefore('#'))

private fun extensionOf(name: String): String? =
    name.substringAfterLast('/').substringAfterLast('.', missingDelimiterValue = "").lowercase().ifBlank { null }
