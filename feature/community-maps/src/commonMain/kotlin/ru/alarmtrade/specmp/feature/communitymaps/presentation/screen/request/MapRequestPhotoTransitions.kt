package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request

import kotlinx.collections.immutable.toImmutableList
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestLimits
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUpload
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUploadStatus

internal fun MapRequestPhoto.toFormPhoto(): FormPhoto =
    FormPhoto(key = "$SERVER_KEY_PREFIX$id", id = id, url = url, caption = caption.orEmpty())

/** Файлы с сервера: адрес файла — его, подпись и порядок — формы (их правки ещё могут не дойти до сервера). */
internal fun List<FormPhoto>.withServerFiles(server: List<MapRequestPhoto>): List<FormPhoto> {
    val byId = server.associateBy { it.id }
    return map { photo -> photo.id?.let(byId::get)?.let { photo.copy(url = it.url) } ?: photo }
}

/**
 * Загрузки контроллера: к своему фото — по ключу, затем по записи файла (замена файла); новые — в конец с ключом
 * загрузки (по нему [withAdded] их узнает). Завершённая становится фото с файлом, подпись остаётся из формы. Запись
 * файла, созданная загрузкой, сразу попадает в то, что сохранено на сервере: иначе её появление считалось бы правкой.
 */
internal fun MapRequestState.withUploads(uploads: List<MapRequestPhotoUpload>): MapRequestState {
    val items = photos.toMutableList()
    var saved = savedDraft
    uploads.forEach { upload ->
        val index = items.indexOfFirst { it.key == upload.key }.takeIf { it >= 0 }
            ?: upload.fileId?.let { id -> items.indexOfFirst { it.id == id } }?.takeIf { it >= 0 }
        val current = index?.let(items::get)
        val status = upload.status
        val next = if (status is MapRequestPhotoUploadStatus.Done) {
            (current ?: status.photo.toFormPhoto().copy(key = upload.key))
                .copy(id = status.photo.id, url = status.photo.url, upload = null)
        } else {
            (current ?: FormPhoto(key = upload.key, id = null, url = null, caption = ""))
                .copy(id = upload.fileId ?: current?.id, upload = upload)
        }
        if (index == null) items += next else items[index] = next
        saved = saved?.withServerPhoto(status, upload.fileId)
    }
    return copy(photos = items.distinctBy { it.key }.toImmutableList(), uploads = uploads.toImmutableList())
        .copy(savedDraft = saved)
}

private fun MapRequestDraft.withServerPhoto(status: MapRequestPhotoUploadStatus, fileId: Int?): MapRequestDraft {
    val photo = when {
        status is MapRequestPhotoUploadStatus.Done -> status.photo
        fileId != null && photos.none { it.id == fileId } -> MapRequestPhoto(fileId, url = null, caption = null)
        else -> return this
    }
    val index = photos.indexOfFirst { it.id == photo.id }
    return copy(photos = if (index < 0) photos + photo else photos.toMutableList().also { it[index] = photo })
}

/**
 * Новые фото в конец, с превью до первого ответа контроллера; замена — загрузка у того же фото. Поток загрузок мог
 * поставить их раньше ([withUploads]): такие не добавляются второй раз, у замены убирается её копия в конце.
 */
internal fun MapRequestState.withAdded(added: List<MapRequestPhotoUpload>, replaceKey: String?): MapRequestState {
    val next = if (replaceKey == null) {
        val known = photos.map { it.key }.toSet()
        photos + added.filter { it.key !in known }.map {
            FormPhoto(key = it.key, id = null, url = null, caption = "", upload = it)
        }
    } else {
        val upload = added.firstOrNull()
        val replaced = photos.firstOrNull { it.key == replaceKey }
        val raced = upload?.key?.takeIf { it != replaceKey && replaced?.id == null }
        photos.filterNot { raced != null && it.key == raced }.map { photo ->
            when {
                photo.key != replaceKey -> photo
                raced != null -> photo.copy(key = raced, upload = upload)
                else -> photo.copy(upload = upload)
            }
        }
    }
    val opened = if (replaceKey == null) added.firstOrNull()?.let { PhotoSheet.Editor(it.key) } else null
    return copy(photos = next.toImmutableList(), photoSheet = opened)
}

internal fun MapRequestState.withCaption(key: String, caption: String): MapRequestState = copy(
    photos = photos.map {
        if (it.key == key) it.copy(caption = caption.take(MapRequestLimits.PHOTO_CAPTION_MAX_LENGTH)) else it
    }.toImmutableList(),
)

/** Сдвиг на [offset] мест в пределах списка. */
internal fun MapRequestState.withMoved(key: String, offset: Int): MapRequestState {
    val from = photos.indexOfFirst { it.key == key }
    return if (from < 0) this else withMovedTo(key, from + offset)
}

/** Фото [key] — на место [to]; остальные сдвигаются, место вне сетки — без изменений. */
internal fun MapRequestState.withMovedTo(key: String, to: Int): MapRequestState {
    val from = photos.indexOfFirst { it.key == key }
    if (from < 0 || to !in photos.indices || from == to) return this
    val next = photos.toMutableList().apply { add(to, removeAt(from)) }
    return copy(photos = next.toImmutableList())
}

/** Фото убрано из формы; из сохранённого на сервере — тоже, если его запись удаляется. */
internal fun MapRequestState.withoutPhoto(key: String): MapRequestState {
    val removed = photos.firstOrNull { it.key == key } ?: return this
    return copy(
        photos = photos.filterNot { it.key == key }.toImmutableList(),
        savedDraft = savedDraft?.let { saved -> saved.copy(photos = saved.photos.filterNot { it.id == removed.id }) },
        photoSheet = null,
    )
}

internal fun MapRequestState.withRestored(photo: FormPhoto, index: Int): MapRequestState = copy(
    photos = photos.toMutableList().apply { add(index.coerceIn(0, size), photo) }.toImmutableList(),
)

/** Редактор подписи — следующее фото ([step] = 1) или предыдущее; за последним — закрыть. */
internal fun MapRequestState.withEditorStep(step: Int): MapRequestState {
    val key = (photoSheet as? PhotoSheet.Editor)?.key ?: return this
    val next = photos.getOrNull(photos.indexOfFirst { it.key == key } + step)
    return copy(photoSheet = next?.let { PhotoSheet.Editor(it.key) })
}

/** Фото в галерее — только загруженные: номер в галерее по ключу фото формы. */
internal fun MapRequestState.galleryIndexOf(key: String): Int? =
    photos.filter { it.ready }.indexOfFirst { it.key == key }.takeIf { it >= 0 }

private const val SERVER_KEY_PREFIX = "file-"
