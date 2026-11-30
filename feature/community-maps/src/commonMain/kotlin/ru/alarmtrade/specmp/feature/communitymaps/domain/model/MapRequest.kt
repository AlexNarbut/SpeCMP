package ru.alarmtrade.specmp.feature.communitymaps.domain.model

import kotlinx.datetime.Instant

/**
 * Своя заявка на народную карту. Авто — свободный текст автора (с каталогом сопоставляет модератор); пустые строки
 * сервера — `null`. [photos] — в порядке сервера; запись файла без загруженного файла — фото с `url == null`.
 */
data class MapRequest(
    val id: Int,
    val status: MapRequestStatus,
    val moderatorComment: String?,
    val title: String?,
    val description: String?,
    val vehicle: MapRequestVehicle,
    val contact: MapRequestContact,
    val createdAt: Instant,
    val photos: List<MapRequestPhoto>,
)

/** [code] — код модели из настроек сигнализации, строкой как прочитан. */
data class MapRequestVehicle(val brand: String?, val model: String?, val year: Int?, val code: String?)

/** Контакт для модератора; [phone] — как хранит сервер. */
data class MapRequestContact(val name: String?, val phone: String?)

data class MapRequestPhoto(val id: Int, val url: String?, val caption: String?)

/** Статусы сервера, как их видит монтажник: «Отправлена» и «На модерации» — одно «На проверке». */
enum class MapRequestStatus {
    DRAFT,
    REVIEW,
    REVISION,
    PUBLISHED,
    REJECTED,
    UNKNOWN,
    ;

    /** Черновик и доработка: монтажнику нужно что-то сделать с заявкой. */
    val needsAction: Boolean
        get() = this == DRAFT || this == REVISION

    /** Править и отправлять можно только черновик и доработку. */
    val editable: Boolean
        get() = needsAction
}
