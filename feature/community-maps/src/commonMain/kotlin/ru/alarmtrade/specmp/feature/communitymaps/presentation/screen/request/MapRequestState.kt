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
 * [requestId] — заявка уже есть на сервере (может быть известна раньше [request], если создание удалось, а
 * сохранение полей — нет); [savedDraft] — что сохранено на сервере (с чем сравнивать для автосохранения);
 * [saving] — сохранение идёт; [edited] — поля, которые правил монтажник, [touched] — правленные и покинутые: у них
 * ошибки видны сразу, у остальных — после [attempted] (попытки отправить); [codeRead] — читали настройки блока.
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
            photos = request?.photos.orEmpty(),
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

    /** Ошибки фото видны только после попытки отправить. */
    val photosError: MapRequestErrorCode?
        get() = if (attempted) errors.firstOrNull { it.field.isPhotos }?.code else null

    /** Поля с ошибками в порядке формы: первое — куда прокрутить. */
    val invalidFields: List<MapRequestField>
        get() = MapRequestField.entries.filter { field -> errors.any { it.field == field } }
}

internal val MapRequestField.isPhotos: Boolean
    get() = this == MapRequestField.PHOTOS || this == MapRequestField.PHOTO
