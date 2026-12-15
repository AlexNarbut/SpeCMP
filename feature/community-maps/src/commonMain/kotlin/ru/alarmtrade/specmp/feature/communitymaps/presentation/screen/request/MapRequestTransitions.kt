package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request

import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.datetime.Instant
import ru.alarmtrade.specmp.core.common.phone.PhoneNumbers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestDraft
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestFieldError
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestLimits
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

internal fun initialRequestState(id: Int?, car: CarSummary? = null): MapRequestState = if (id == null) {
    val empty = MapRequestState(mode = LCEState.Content(MapRequestMode.EDIT))
    if (car == null) empty else empty.withCar(car)
} else {
    MapRequestState(mode = LCEState.Loading, requestId = id)
}

/**
 * Заявка с сервера: форма заполняется ею целиком, правка — только в черновике и доработке; идущие загрузки фото
 * снова ставятся к своим фото.
 */
internal fun MapRequestState.withLoaded(request: MapRequest): MapRequestState {
    val loaded = copy(
        mode = LCEState.Content(if (request.status.editable) MapRequestMode.EDIT else MapRequestMode.VIEW),
        requestId = request.id,
        request = request,
        form = request.toForm(),
        photos = request.photos.map { it.toFormPhoto() }.toImmutableList(),
        save = MapRequestSave.Saved(at = null),
    )
    return loaded.copy(savedDraft = loaded.draft).withUploads(uploads)
}

/**
 * Ответ сохранения [sent]: правки, сделанные за время запроса, остаются несохранёнными. Из файлов сервера в
 * сохранённое — только отправленные: запись, которую тем временем создала загрузка, форма примет из загрузки.
 */
internal fun MapRequestState.withSaved(request: MapRequest, sent: MapRequestDraft, at: Instant): MapRequestState {
    val sentIds = sent.photos.map { it.id }.toSet()
    val saved = copy(
        requestId = request.id,
        request = request,
        photos = photos.withServerFiles(request.photos).toImmutableList(),
        savedDraft = sent.copy(id = request.id, photos = request.photos.filter { it.id in sentIds }),
        saving = false,
    )
    return saved.copy(save = if (saved.dirty) MapRequestSave.Pending else MapRequestSave.Saved(at))
}

internal fun MapRequestState.withValue(field: MapRequestField, value: String): MapRequestState = copy(
    form = form.withValue(field, value),
    edited = (edited + field).toImmutableSet(),
)

internal fun MapRequestState.withErrors(errors: List<MapRequestFieldError>): MapRequestState =
    copy(errors = errors.toImmutableList())

/** Контакт из профиля — только в пустые поля. */
internal fun MapRequestState.withProfile(name: String, phoneDigits: String): MapRequestState {
    var next = form
    if (next.name.isBlank() && name.isNotBlank()) {
        next = next.withSourced(MapRequestField.NAME, name, FieldSource.PROFILE)
    }
    if (next.phoneDigits.isEmpty() && phoneDigits.isNotEmpty()) {
        next = next.withSourced(MapRequestField.PHONE, phoneDigits, FieldSource.PROFILE)
    }
    return copy(form = next)
}

/**
 * Код с блока — в поле, которое монтажник ещё не трогал: пустое или с кодом из каталога (код с блока важнее — он и
 * стоит в блоке, как при выборе авто из каталога после подстановки с блока).
 */
internal fun MapRequestState.withBlockCode(code: String): MapRequestState {
    val value = code.sanitized(MapRequestField.CODE)
    if (value.isEmpty() || !acceptsBlockCode) return this
    return copy(form = form.withSourced(MapRequestField.CODE, value, FieldSource.BLOCK))
}

internal val MapRequestState.acceptsBlockCode: Boolean
    get() = MapRequestField.CODE !in edited &&
        (form.code.isEmpty() || form.sources[MapRequestField.CODE] == FieldSource.CATALOG)

/**
 * Авто из каталога: марка, модель и код модели (`canCode` — тот же код, что блок хранит в `VEHICLE_CODE`); год —
 * только если у авто он один (иначе выбрать нечего). Код с блока не заменяется: он и стоит в блоке; код не в формате
 * «4 символа 0-9A-F» не подставляется.
 */
internal fun MapRequestState.withCar(car: CarSummary): MapRequestState {
    var next = form
        .withSourced(MapRequestField.BRAND, car.brand, FieldSource.CATALOG)
        .withSourced(MapRequestField.MODEL, car.model, FieldSource.CATALOG)
    if (car.years.first == car.years.last) {
        next = next.withSourced(MapRequestField.YEAR, car.years.first.toString(), FieldSource.CATALOG)
    }
    val code = car.canCode.trim().uppercase()
    if (code.isCatalogCode() && next.sources[MapRequestField.CODE] != FieldSource.BLOCK) {
        next = next.withSourced(MapRequestField.CODE, code, FieldSource.CATALOG)
    }
    return copy(form = next, picking = false)
}

private fun String.isCatalogCode(): Boolean =
    length == MapRequestLimits.CODE_LENGTH && all { it in '0'..'9' || it in 'A'..'F' }

private fun MapRequest.toForm(): MapRequestForm = MapRequestForm(
    title = title.orEmpty(),
    description = description.orEmpty(),
    brand = vehicle.brand.orEmpty(),
    model = vehicle.model.orEmpty(),
    year = vehicle.year?.toString().orEmpty(),
    code = vehicle.code.orEmpty(),
    name = contact.name.orEmpty(),
    phoneDigits = PhoneNumbers.fromRaw(contact.phone.orEmpty()),
)

private fun MapRequestForm.withSourced(field: MapRequestField, value: String, source: FieldSource): MapRequestForm {
    val next = withValue(field, value)
    if (next.valueOf(field).isEmpty()) return next
    return next.copy(sources = (next.sources + (field to source)).toImmutableMap())
}

internal fun MapRequestForm.withValue(field: MapRequestField, value: String): MapRequestForm {
    val clean = value.sanitized(field)
    val next = when (field) {
        MapRequestField.TITLE -> copy(title = clean)
        MapRequestField.DESCRIPTION -> copy(description = clean)
        MapRequestField.BRAND -> copy(brand = clean)
        MapRequestField.MODEL -> copy(model = clean)
        MapRequestField.YEAR -> copy(year = clean)
        MapRequestField.CODE -> copy(code = clean)
        MapRequestField.NAME -> copy(name = clean)
        MapRequestField.PHONE -> copy(phoneDigits = clean)
        MapRequestField.PHOTOS, MapRequestField.PHOTO -> this
    }
    return if (field in sources) next.copy(sources = (sources - field).toImmutableMap()) else next
}

internal fun MapRequestForm.valueOf(field: MapRequestField): String = when (field) {
    MapRequestField.TITLE -> title
    MapRequestField.DESCRIPTION -> description
    MapRequestField.BRAND -> brand
    MapRequestField.MODEL -> model
    MapRequestField.YEAR -> year
    MapRequestField.CODE -> code
    MapRequestField.NAME -> name
    MapRequestField.PHONE -> phoneDigits
    MapRequestField.PHOTOS, MapRequestField.PHOTO -> ""
}

/** Ввод сверх лимита обрезается; год — цифры, код — `0-9A-F` в верхнем регистре, телефон — цифры по маске. */
private fun String.sanitized(field: MapRequestField): String = when (field) {
    MapRequestField.TITLE -> take(MapRequestLimits.TITLE_MAX_LENGTH)
    MapRequestField.DESCRIPTION -> take(MapRequestLimits.DESCRIPTION_MAX_LENGTH)
    MapRequestField.BRAND, MapRequestField.MODEL -> take(MapRequestLimits.VEHICLE_TEXT_MAX_LENGTH)
    MapRequestField.YEAR -> filter { it in '0'..'9' }.take(MapRequestLimits.YEAR_LENGTH)
    MapRequestField.CODE -> uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(MapRequestLimits.CODE_LENGTH)
    MapRequestField.NAME -> take(MapRequestLimits.NAME_MAX_LENGTH)
    MapRequestField.PHONE -> PhoneNumbers.fromRaw(this).let { it.take(PhoneNumbers.maxDigits(it)) }
    MapRequestField.PHOTOS, MapRequestField.PHOTO -> this
}

/** Мест с ошибками: фото — одно место, сколько бы фото ни было с ошибкой. */
internal val MapRequestState.invalidCount: Int
    get() = invalidFields.map { if (it.isPhotos) MapRequestField.PHOTOS else it }.distinct().size
