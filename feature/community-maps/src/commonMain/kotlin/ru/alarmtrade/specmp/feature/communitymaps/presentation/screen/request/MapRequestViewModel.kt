package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request

import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.getValueIfSuccess
import ru.alarmtrade.specmp.core.common.phone.PhoneNumbers
import ru.alarmtrade.specmp.core.files.ImagePickResult
import ru.alarmtrade.specmp.core.files.ImagePicker
import ru.alarmtrade.specmp.core.files.ImagePrepareResult
import ru.alarmtrade.specmp.core.files.ImageSource
import ru.alarmtrade.specmp.core.permissions.PermissionResult
import ru.alarmtrade.specmp.core.permissions.PermissionsProvider
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.viewmodel.BaseViewModel
import ru.alarmtrade.specmp.feature.account.domain.repository.AccountRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestInvalidException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestLimits
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestNotEditableException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestNotSavedException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoFile
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUpload
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUploadStatus
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.MapRequestsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestBlockCodeController
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestDraftController
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestPhotoController
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

/**
 * Форма заявки ([id] `null` — новая) и просмотр. Автосохранение — через [drafts] (скоуп приложения, по одному):
 * дебаунс после правки и при уходе с экрана; новая заявка создаётся первым сохранением с названием. Фото грузит
 * [photos] (скоуп приложения): форма показывает его загрузки и ставит их результат к своим фото.
 */
@Suppress("LongParameterList") // источники формы: заявки, черновик, фото, блок, профиль, часы, пикер, разрешения
internal class MapRequestViewModel(
    private val repository: MapRequestsRepository,
    private val drafts: MapRequestDraftController,
    private val photos: MapRequestPhotoController,
    private val blockCode: MapRequestBlockCodeController,
    private val account: AccountRepository,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
    private val imagePicker: ImagePicker,
    private val permissions: PermissionsProvider,
    id: Int?,
    car: CarSummary? = null,
) : BaseViewModel<MapRequestState, MapRequestEffect>(initialRequestState(id, car)) {

    override suspend fun IntentScope.onStart() {
        launchReplacing(UPLOADS) { observeUploads() }
        val id = currentState.requestId
        if (id == null) prefill() else load(id)
    }

    override fun onCleared() {
        val state = currentState
        if (state.savesOnLeave) drafts.saveInBackground(state.draft)
        if (state.codeRead) blockCode.release()
        super.onCleared()
    }

    fun onRetry() {
        intent {
            val id = currentState.requestId ?: return@intent
            reduce { copy(mode = LCEState.Loading) }
            load(id)
        }
    }

    fun onFieldChange(field: MapRequestField, value: String) {
        intent {
            if (!currentState.isEditing || currentState.submit == MapRequestSubmit.SENDING) return@intent
            reduce { withValue(field, value) }
            revalidate()
            scheduleSave()
        }
    }

    fun onFieldBlur(field: MapRequestField) {
        intent {
            reduce { if (field in edited) copy(touched = (touched + field).toImmutableSet()) else this }
        }
    }

    fun onPickVehicle() {
        intent { reduce { if (isEditing) copy(picking = true) else this } }
    }

    fun onVehiclePicked(car: CarSummary) {
        intent {
            reduce { withCar(car) }
            revalidate()
            scheduleSave()
        }
    }

    fun onPickerDismiss() {
        intent { reduce { copy(picking = false) } }
    }

    fun onRetrySave() = onSaveNow()

    /** Сохранить сейчас, не дожидаясь дебаунса (Ctrl/Cmd+S); сохранённое не отправляется повторно. */
    fun onSaveNow() {
        intent {
            cancelLaunched(DEBOUNCE)
            executeWithProceedLock(needSkipAnother = false) { persist() }
        }
    }

    fun onSubmit() {
        intent {
            if (!currentState.isEditing || currentState.submit != MapRequestSubmit.IDLE) return@intent
            reduce { copy(attempted = true) }
            revalidate()
            val first = currentState.invalidFields.firstOrNull()
            if (first != null) {
                postSideEffect(MapRequestEffect.Invalid(currentState.invalidCount, first))
                return@intent
            }
            reduce { copy(submit = MapRequestSubmit.CONFIRM) }
        }
    }

    fun onSubmitDismiss() {
        intent { reduce { if (submit == MapRequestSubmit.CONFIRM) copy(submit = MapRequestSubmit.IDLE) else this } }
    }

    fun onSubmitConfirm() {
        intent {
            if (currentState.submit != MapRequestSubmit.CONFIRM) return@intent
            reduce { copy(submit = MapRequestSubmit.SENDING) }
            cancelLaunched(DEBOUNCE)
            executeWithProceedLock(needSkipAnother = false) { send() }
        }
    }

    fun onPhotoOpen(index: Int) {
        intent { reduce { copy(viewer = index) } }
    }

    fun onViewerChange(index: Int) {
        intent { reduce { if (viewer == null) this else copy(viewer = index) } }
    }

    fun onViewerClose() {
        intent { reduce { copy(viewer = null) } }
    }

    fun onAddPhoto() {
        intent { openSource(replaceKey = null) }
    }

    fun onPhotoSource(source: ImageSource) {
        intent {
            val replaceKey = when (val sheet = currentState.photoSheet) {
                is PhotoSheet.Source -> sheet.replaceKey
                is PhotoSheet.CameraDenied -> sheet.replaceKey
                else -> null
            }
            when (source) {
                ImageSource.Gallery -> pick(source, replaceKey)

                ImageSource.Camera -> when (val access = permissions.requestCameraPermission()) {
                    PermissionResult.Granted -> pick(source, replaceKey)

                    is PermissionResult.Denied -> reduce {
                        copy(photoSheet = PhotoSheet.CameraDenied(access.canOpenSettings, replaceKey))
                    }
                }
            }
        }
    }

    fun onOpenAppSettings() {
        intent {
            permissions.openAppSettings()
            reduce { copy(photoSheet = null) }
        }
    }

    fun onPhotoSheetDismiss() {
        intent { reduce { copy(photoSheet = null) } }
    }

    fun onPhotoMenu(key: String) {
        intent { reduce { if (canEditPhotos) copy(photoSheet = PhotoSheet.Menu(key)) else this } }
    }

    fun onPhotoEdit(key: String) {
        intent { reduce { if (canEditPhotos) copy(photoSheet = PhotoSheet.Editor(key)) else this } }
    }

    /** «Подписать фото: N» — редактор на первом фото без подписи. */
    fun onSignPhotos() {
        intent {
            reduce {
                val first = photos.firstOrNull { it.needsCaption } ?: return@reduce this
                if (canEditPhotos) copy(photoSheet = PhotoSheet.Editor(first.key)) else this
            }
        }
    }

    fun onEditorStep(step: Int) {
        intent { reduce { withEditorStep(step) } }
    }

    fun onCaptionChange(key: String, caption: String) {
        intent {
            if (!currentState.canEditPhotos) return@intent
            reduce { withCaption(key, caption) }
            revalidate()
            scheduleSave()
        }
    }

    fun onPhotoMove(key: String, offset: Int) {
        intent {
            if (!currentState.canEditPhotos) return@intent
            reduce { withMoved(key, offset).copy(photoSheet = null) }
            revalidate()
            scheduleSave()
        }
    }

    /** Перетаскивание: фото встаёт на место [to], порядок сохранит автосохранение. */
    fun onPhotoMoveTo(key: String, to: Int) {
        intent {
            if (!currentState.canEditPhotos) return@intent
            val before = currentState.photos
            reduce { withMovedTo(key, to) }
            if (currentState.photos == before) return@intent
            revalidate()
            scheduleSave()
        }
    }

    fun onPhotoReplace(key: String) {
        intent { openSource(replaceKey = key) }
    }

    /** Повтор из памяти; запись без файла (байтов уже нет) — выбрать фото заново. */
    fun onPhotoRetry(key: String) {
        intent {
            val photo = currentState.photos.firstOrNull { it.key == key } ?: return@intent
            val upload = photo.upload
            if (photo.retryable && upload != null) photos.retry(upload.key) else openSource(replaceKey = key)
        }
    }

    fun onPhotoDelete(key: String) {
        intent { reduce { if (canEditPhotos) copy(photoSheet = PhotoSheet.ConfirmDelete(key)) else this } }
    }

    fun onPhotoDeleteConfirm() {
        intent {
            val key = (currentState.photoSheet as? PhotoSheet.ConfirmDelete)?.key ?: return@intent
            reduce { copy(photoSheet = null) }
            // Не между отправкой черновика и его ответом: ответ вернул бы удалённое фото.
            executeWithProceedLock(needSkipAnother = false) { deletePhoto(key) }
        }
    }

    /** На весь экран: галерея листает только загруженные фото. */
    fun onPhotoView(key: String) {
        intent { reduce { galleryIndexOf(key)?.let { copy(viewer = it, photoSheet = null) } ?: this } }
    }

    fun onDropHover(hover: Boolean) {
        intent { reduce { copy(dropHover = hover && canEditPhotos) } }
    }

    fun onFilesDropped(paths: List<String>) {
        intent {
            reduce { copy(dropHover = false) }
            if (!currentState.canEditPhotos || paths.isEmpty()) return@intent
            val room = currentState.photosRoom
            val results = if (room > 0) imagePicker.read(paths.take(room)) else emptyList()
            addPicked(results, replaceKey = null, overLimit = (paths.size - room).coerceAtLeast(0))
        }
    }

    private suspend fun load(id: Int) = subIntent {
        when (val response = withContext(dispatchers.io) { repository.request(id) }) {
            is Response.Success -> {
                reduce { withLoaded(response.value) }
                if (currentState.isEditing) prefill()
            }

            is Response.Error -> {
                val error = CommunityMapsError.from(response.exception)
                val cached = if (error.isOffline) cached(id) else null
                if (cached == null) {
                    reduce { copy(mode = LCEState.Error(error)) }
                } else {
                    reduce { withLoaded(cached) }
                    if (currentState.isEditing) prefill()
                }
            }
        }
    }

    /** Без сети — заявка из уже загруженного списка (в памяти, п. 0.12). */
    private suspend fun cached(id: Int): MapRequest? =
        withContext(dispatchers.io) { repository.requests().first() }.getValueIfSuccess()?.firstOrNull { it.id == id }

    private suspend fun prefill() = subIntent {
        launchReplacing(PROFILE) { prefillProfile() }
        if (currentState.acceptsBlockCode) launchReplacing(BLOCK_CODE) { prefillBlockCode() }
    }

    private suspend fun prefillProfile() = subIntent {
        when (val profile = withContext(dispatchers.io) { account.currentProfile() }) {
            is Response.Success -> reduce {
                withProfile(profile.value.name, PhoneNumbers.fromRaw(profile.value.phone.orEmpty()))
            }

            is Response.Error -> logger.w(profile.exception) { "Profile for the map request form is unavailable" }
        }
        revalidate()
    }

    private suspend fun prefillBlockCode() = subIntent {
        reduce { copy(codeRead = true) }
        when (val code = withContext(dispatchers.io) { blockCode.read() }) {
            is Response.Success -> code.value?.let { value -> reduce { withBlockCode(value) } }
            is Response.Error -> logger.w(code.exception) { "Vehicle code of the connected block is unavailable" }
        }
        revalidate()
    }

    private suspend fun revalidate() = subIntent {
        // Без смены потока: проверка мгновенная, а ответы разных правок не должны прийти не по порядку.
        repository.validate(currentState.draft).getValueIfSuccess()?.let { reduce { withErrors(it) } }
    }

    private suspend fun scheduleSave() = subIntent {
        val state = currentState
        when {
            !state.canSave -> {
                cancelLaunched(DEBOUNCE)
                reduce { copy(save = MapRequestSave.NeedsTitle) }
            }

            state.dirty -> {
                reduce { copy(save = MapRequestSave.Pending) }
                launchReplacing(DEBOUNCE) {
                    delay(AUTOSAVE_DELAY_MILLIS)
                    // Своя корутина: следующая правка перезапускает дебаунс, но не обрывает начатое сохранение.
                    intent { executeWithProceedLock(needSkipAnother = false) { persist() } }
                }
            }

            else -> Unit
        }
    }

    /** `true` — на сервере то же, что в форме. */
    private suspend fun persist(): Boolean = subIntent {
        val state = currentState
        if (!state.isEditing || !state.canSave) return@subIntent false
        if (!state.dirty) return@subIntent true
        val draft = state.draft
        reduce { copy(saving = true, save = MapRequestSave.Pending) }
        when (val response = drafts.save(draft)) {
            is Response.Success -> {
                reduce { withSaved(response.value, draft, clock.now()) }
                revalidate()
                !currentState.dirty
            }

            is Response.Error -> {
                onSaveFailed(response.exception)
                false
            }
        }
    }

    private suspend fun onSaveFailed(exception: Throwable) = subIntent {
        when (exception) {
            is MapRequestNotEditableException -> becameNotEditable()

            is MapRequestNotSavedException -> reduce {
                copy(
                    requestId = exception.requestId,
                    saving = false,
                    save = MapRequestSave.Failed(CommunityMapsError.from(exception.cause ?: exception)),
                )
            }

            else -> reduce {
                copy(saving = false, save = MapRequestSave.Failed(CommunityMapsError.from(exception)))
            }
        }
    }

    private suspend fun send() = subIntent {
        if (!persist()) {
            reduce { copy(submit = MapRequestSubmit.IDLE) }
            val failed = currentState.save as? MapRequestSave.Failed
            if (failed != null) postSideEffect(MapRequestEffect.SubmitFailed(failed.error))
            return@subIntent
        }
        val id = currentState.requestId ?: return@subIntent reduce { copy(submit = MapRequestSubmit.IDLE) }
        when (val response = withContext(dispatchers.io) { repository.submit(id) }) {
            is Response.Success -> {
                reduce { withLoaded(response.value).copy(submit = MapRequestSubmit.IDLE, attempted = false) }
                postSideEffect(MapRequestEffect.Submitted(id))
            }

            is Response.Error -> onSubmitFailed(response.exception)
        }
    }

    private suspend fun onSubmitFailed(exception: Throwable) = subIntent {
        reduce { copy(submit = MapRequestSubmit.IDLE) }
        when (exception) {
            is MapRequestInvalidException -> {
                reduce { withErrors(exception.errors).copy(attempted = true) }
                val first = currentState.invalidFields.firstOrNull() ?: MapRequestField.PHOTOS
                postSideEffect(MapRequestEffect.Invalid(currentState.invalidCount.coerceAtLeast(1), first))
            }

            is MapRequestNotEditableException -> becameNotEditable()

            else -> postSideEffect(MapRequestEffect.SubmitFailed(CommunityMapsError.from(exception)))
        }
    }

    private suspend fun becameNotEditable() = subIntent {
        cancelLaunched(DEBOUNCE)
        reduce { copy(saving = false, submit = MapRequestSubmit.IDLE) }
        postSideEffect(MapRequestEffect.NotEditable)
        currentState.requestId?.let { id ->
            reduce { copy(mode = LCEState.Loading) }
            load(id)
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun observeUploads() = subIntent {
        select { requestId }.filterNotNull().flatMapLatest { photos.uploads(it) }.collect { response ->
            val uploads = response.getValueIfSuccess() ?: return@collect
            val before = currentState.draft.photos
            reduce { withUploads(uploads) }
            uploads.filter { it.status is MapRequestPhotoUploadStatus.Done }.forEach { photos.consume(it.key) }
            revalidate()
            if (currentState.isEditing && currentState.draft.photos != before) scheduleSave()
        }
    }

    private suspend fun openSource(replaceKey: String?) = subIntent {
        val state = currentState
        if (!state.canEditPhotos) return@subIntent
        when {
            replaceKey == null && state.photosRoom == 0 ->
                postSideEffect(MapRequestEffect.PhotosSkipped(overLimit = 1, unreadable = 0, tooLarge = 0))

            imagePicker.canTakePhoto -> reduce { copy(photoSheet = PhotoSheet.Source(replaceKey)) }

            else -> pick(ImageSource.Gallery, replaceKey)
        }
    }

    /** Камера и замена — одно фото, галерея — сколько осталось мест. */
    private suspend fun pick(source: ImageSource, replaceKey: String?) = subIntent {
        reduce { copy(photoSheet = null) }
        val results = if (source == ImageSource.Camera || replaceKey != null) {
            listOf(imagePicker.pick(source)).filterNot { it == ImagePickResult.Cancelled }
        } else {
            imagePicker.pickMany(currentState.photosRoom.coerceAtLeast(1))
        }
        addPicked(results, replaceKey, overLimit = 0)
    }

    /** Выбранное — в JPEG и в очередь загрузки; что не вошло, не открылось или слишком велико — одним сообщением. */
    private suspend fun addPicked(results: List<ImagePickResult>, replaceKey: String?, overLimit: Int) = subIntent {
        val requestId = currentState.requestId ?: return@subIntent
        val replaced = replaceKey?.let { key -> currentState.photos.firstOrNull { it.key == key } }
        if (replaceKey != null && replaced == null) return@subIntent
        val images = results.filterIsInstance<ImagePickResult.Picked>().map { it.image }
        val room = if (replaced != null) 1 else currentState.photosRoom
        val prepared = images.take(room).map { imagePicker.prepare(it, crop = null, maxSide = PHOTO_MAX_SIDE) }
        val jpegs = prepared.filterIsInstance<ImagePrepareResult.Prepared>()
        val fitting = jpegs.filter { it.bytes.size <= MapRequestLimits.PHOTO_MAX_BYTES }
        val accepted = if (replaced != null) fitting.take(1) else fitting.take(currentState.photosRoom)
        if (accepted.isNotEmpty()) enqueue(requestId, accepted, replaced)
        val skipped = MapRequestEffect.PhotosSkipped(
            overLimit = overLimit + (images.size - room).coerceAtLeast(0) + (fitting.size - accepted.size),
            unreadable = results.count { it == ImagePickResult.Failed } + (prepared.size - jpegs.size),
            tooLarge = jpegs.size - fitting.size,
        )
        if (skipped.overLimit + skipped.unreadable + skipped.tooLarge > 0) postSideEffect(skipped)
    }

    private suspend fun enqueue(requestId: Int, jpegs: List<ImagePrepareResult.Prepared>, replaced: FormPhoto?) =
        subIntent {
            val base = currentState.photos.size
            val replacedAt = replaced?.let { currentState.photos.indexOf(it) }
            val files = jpegs.mapIndexed { index, jpeg ->
                MapRequestPhotoFile(
                    fileId = replaced?.id,
                    order = replacedAt ?: (base + index),
                    caption = replaced?.caption?.trim().orEmpty(),
                    fileName = jpeg.name,
                    bytes = jpeg.bytes,
                )
            }
            val keys = photos.upload(requestId, files).getValueIfSuccess() ?: return@subIntent
            val added = keys.zip(files) { key, file ->
                MapRequestPhotoUpload(key, requestId, file.fileId, file.bytes, MapRequestPhotoUploadStatus.Uploading)
            }
            reduce { withAdded(added, replaced?.key) }
            revalidate()
        }

    /**
     * Загрузку — снять (созданную ей запись удалит контроллер); фото с записью — удалить на сервере, при ошибке
     * вернуть на место.
     */
    private suspend fun deletePhoto(key: String) = subIntent {
        val index = currentState.photos.indexOfFirst { it.key == key }
        val photo = currentState.photos.getOrNull(index) ?: return@subIntent
        val upload = photo.upload
        val saved = currentState.savedDraft
        reduce { withoutPhoto(key) }
        val id = photo.id
        val response = when {
            upload != null -> {
                photos.cancel(upload.key)
                Response.Success(Unit)
            }

            id != null -> photos.delete(id)

            else -> Response.Success(Unit)
        }
        when (response) {
            is Response.Success -> postSideEffect(MapRequestEffect.PhotoDeleted)

            is Response.Error -> {
                reduce { withRestored(photo, index).copy(savedDraft = saved) }
                postSideEffect(MapRequestEffect.PhotoDeleteFailed(CommunityMapsError.from(response.exception)))
            }
        }
        revalidate()
        scheduleSave()
    }

    private companion object {
        const val DEBOUNCE = "debounce"
        const val PROFILE = "profile"
        const val BLOCK_CODE = "block_code"
        const val UPLOADS = "uploads"
        const val AUTOSAVE_DELAY_MILLIS = 1_500L

        /** Сторона фото для карты: детали проводки читаются; это и предел превью пикера (п. 0.6). */
        const val PHOTO_MAX_SIDE = 2048
    }
}
