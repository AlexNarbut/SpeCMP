package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.datetime.Instant
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestErrorCode
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestFieldError
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestLimits
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhoto
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUpload
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUploadStatus
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError

/** Форма — черновик и доработка; просмотр — остальные статусы. */
internal enum class MapRequestMode { EDIT, VIEW }

/** Откуда подставлено значение поля; правка поля снимает метку. */
internal enum class FieldSource { CATALOG, BLOCK, PROFILE }

/** Поля формы как введены: год и код — строкой, телефон — цифрами с кодом страны. */
@Immutable
internal data class MapRequestForm(
    val title: String = "",
    val description: String = "",
    val brand: String = "",
    val model: String = "",
    val year: String = "",
    val code: String = "",
    val name: String = "",
    val phoneDigits: String = "",
    val sources: ImmutableMap<MapRequestField, FieldSource> = persistentMapOf(),
)

/** Индикатор автосохранения в шапке формы; [Saved.at] `null` — сохранено раньше, время неизвестно. */
@Immutable
internal sealed interface MapRequestSave {
    data object NeedsTitle : MapRequestSave

    data object Pending : MapRequestSave

    data class Saved(val at: Instant?) : MapRequestSave

    data class Failed(val error: CommunityMapsError) : MapRequestSave
}

internal enum class MapRequestSubmit { IDLE, CONFIRM, SENDING }

/**
 * Фото формы в порядке монтажника: запись файла на сервере ([id], [url] — файл загружен) и/или загрузка ([upload] —
 * идёт или с ошибкой, её байты — превью). Запись без файла и без загрузки — недозагруженное фото (п. 0.13).
 */
@Immutable
internal data class FormPhoto(
    val key: String,
    val id: Int?,
    val url: String?,
    val caption: String,
    val upload: MapRequestPhotoUpload? = null,
) {
    val uploading: Boolean
        get() = upload?.status == MapRequestPhotoUploadStatus.Uploading

    /** Файла нет и он не грузится: загрузка с ошибкой или запись без файла. */
    val failed: Boolean
        get() = upload?.status is MapRequestPhotoUploadStatus.Failed || (upload == null && url == null)

    /** Повтор из памяти; иначе (байтов нет — запись без файла с прошлого раза) фото выбирают заново. */
    val retryable: Boolean
        get() = upload?.status is MapRequestPhotoUploadStatus.Failed

    val ready: Boolean
        get() = upload == null && url != null

    val needsCaption: Boolean
        get() = !failed && caption.isBlank()

    /** Локальный JPEG, пока файл грузится или не загрузился. */
    val preview: ByteArray?
        get() = upload?.bytes?.takeIf { it.isNotEmpty() }
}

/** Что мешает отправить фото: показывается у блока «Фото» после попытки отправить. */
internal enum class PhotosProblem { EMPTY, TOO_MANY, UPLOADING, NOT_UPLOADED, NO_CAPTION }

/** Листы и диалоги фото: [replaceKey] — заменить файл этого фото, иначе добавить новые. */
@Immutable
internal sealed interface PhotoSheet {
    data class Source(val replaceKey: String?) : PhotoSheet

    data class CameraDenied(val canOpenSettings: Boolean, val replaceKey: String?) : PhotoSheet

    data class Menu(val key: String) : PhotoSheet

    data class Editor(val key: String) : PhotoSheet

    data class ConfirmDelete(val key: String) : PhotoSheet
}

/**
 * [requestId] — заявка уже есть на сервере (может быть известна раньше [request], если создание удалось, а
 * сохранение полей — нет); [savedDraft] — что сохранено на сервере (с чем сравнивать для автосохранения);
 * [saving] — сохранение идёт; [edited] — поля, которые правил монтажник, [touched] — правленные и покинутые: у них
 * ошибки видны сразу, у остальных — после [attempted] (попытки отправить); [codeRead] — читали настройки блока.
 * [photos] — фото формы, [uploads] — последние загрузки контроллера (к ним снова приводятся [photos] после
 * перечитывания заявки); [dropHover] — над окном перетаскивают файлы (desktop).
 */
@Immutable
internal data class MapRequestState(
    val mode: LCEState<MapRequestMode, CommunityMapsError>,
    val requestId: Int? = null,
    val request: MapRequest? = null,
    val form: MapRequestForm = MapRequestForm(),
    val savedDraft: MapRequestDraft? = null,
    val save: MapRequestSave = MapRequestSave.NeedsTitle,
    val saving: Boolean = false,
    val errors: ImmutableList<MapRequestFieldError> = persistentListOf(),
    val edited: ImmutableSet<MapRequestField> = persistentSetOf(),
    val touched: ImmutableSet<MapRequestField> = persistentSetOf(),
    val attempted: Boolean = false,
    val submit: MapRequestSubmit = MapRequestSubmit.IDLE,
    val picking: Boolean = false,
    val viewer: Int? = null,
    val codeRead: Boolean = false,
    val photos: ImmutableList<FormPhoto> = persistentListOf(),
    val uploads: ImmutableList<MapRequestPhotoUpload> = persistentListOf(),
    val photoSheet: PhotoSheet? = null,
    val dropHover: Boolean = false,
) {
    val draft: MapRequestDraft
        get() = MapRequestDraft(
            id = requestId,
            title = form.title,
            description = form.description,
            brand = form.brand,
            model = form.model,
            year = form.year.toIntOrNull(),
            code = form.code.ifEmpty { null },
            name = form.name,
            phoneDigits = form.phoneDigits,
            photos = photos.mapNotNull { photo ->
                photo.id?.let { MapRequestPhoto(it, photo.url, photo.caption.trim().ifEmpty { null }) }
            },
        )

    val isEditing: Boolean
        get() = (mode as? LCEState.Content)?.content == MapRequestMode.EDIT

    /** Черновик сохраняется, когда заявка уже есть или указано название (п. 0.3). */
    val canSave: Boolean
        get() = requestId != null || form.title.isNotBlank()

    val dirty: Boolean
        get() = draft != savedDraft

    /**
     * Сохранить ли правки при уходе. Создание, оборванное уходом, доведёт контроллер сам; без id повторное сохранение
     * создало бы вторую заявку.
     */
    val savesOnLeave: Boolean
        get() = isEditing && canSave && dirty && !(saving && requestId == null)

    /** Ошибка поля, которую пора показать. */
    fun errorOf(field: MapRequestField): MapRequestErrorCode? =
        errors.firstOrNull { it.field == field && it.photoId == null }
            ?.takeIf { attempted || field in touched }
            ?.code

    /** Фото можно добавлять, когда заявка уже есть на сервере (файлу нужен её id, п. 0.3). */
    val photosLocked: Boolean
        get() = requestId == null

    /** Фото правятся в форме заявки, которая уже есть на сервере, пока она не отправляется. */
    val canEditPhotos: Boolean
        get() = isEditing && !photosLocked && submit != MapRequestSubmit.SENDING

    val photosRoom: Int
        get() = (MapRequestLimits.PHOTOS_MAX_COUNT - photos.size).coerceAtLeast(0)

    /** Проверка фото по форме (загрузки видны только ей), иначе — что нашла проверка SDK. */
    val photosProblem: PhotosProblem?
        get() = when {
            photos.isEmpty() -> PhotosProblem.EMPTY
            photos.size > MapRequestLimits.PHOTOS_MAX_COUNT -> PhotosProblem.TOO_MANY
            photos.any { it.uploading } -> PhotosProblem.UPLOADING
            photos.any { it.failed } -> PhotosProblem.NOT_UPLOADED
            photos.any { it.needsCaption } -> PhotosProblem.NO_CAPTION
            else -> errors.firstOrNull { it.field.isPhotos }?.let { photosProblem(it.code, it.field) }
        }

    /** Ошибки фото видны только после попытки отправить. */
    val photosError: PhotosProblem?
        get() = if (attempted) photosProblem else null

    /** Поля с ошибками в порядке формы: первое — куда прокрутить. */
    val invalidFields: List<MapRequestField>
        get() = MapRequestField.entries.filter { field ->
            when (field) {
                MapRequestField.PHOTOS -> photosProblem != null
                MapRequestField.PHOTO -> false
                else -> errors.any { it.field == field }
            }
        }
}

/** Ошибка фото от проверки SDK: [MapRequestField.PHOTOS] — набор фото, [MapRequestField.PHOTO] — одно фото. */
internal fun photosProblem(code: MapRequestErrorCode, field: MapRequestField): PhotosProblem = when {
    code == MapRequestErrorCode.TOO_MANY -> PhotosProblem.TOO_MANY
    code == MapRequestErrorCode.NOT_UPLOADED -> PhotosProblem.NOT_UPLOADED
    field == MapRequestField.PHOTOS -> PhotosProblem.EMPTY
    else -> PhotosProblem.NO_CAPTION
}

internal val MapRequestField.isPhotos: Boolean
    get() = this == MapRequestField.PHOTOS || this == MapRequestField.PHOTO
