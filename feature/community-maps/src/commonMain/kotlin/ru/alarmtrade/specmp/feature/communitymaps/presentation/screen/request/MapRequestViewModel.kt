package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request

import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.getValueIfSuccess
import ru.alarmtrade.specmp.core.common.phone.PhoneNumbers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.viewmodel.BaseViewModel
import ru.alarmtrade.specmp.feature.account.domain.repository.AccountRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequest
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestInvalidException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestNotEditableException
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestNotSavedException
import ru.alarmtrade.specmp.feature.communitymaps.domain.repository.MapRequestsRepository
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestBlockCodeController
import ru.alarmtrade.specmp.feature.communitymaps.domain.service.MapRequestDraftController
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary

/**
 * Форма заявки ([id] `null` — новая) и просмотр. Автосохранение — через [drafts] (скоуп приложения, по одному):
 * дебаунс после правки и при уходе с экрана; новая заявка создаётся первым сохранением с названием.
 */
@Suppress("LongParameterList") // источники формы: заявки, черновик, блок, профиль, часы
internal class MapRequestViewModel(
    private val repository: MapRequestsRepository,
    private val drafts: MapRequestDraftController,
    private val blockCode: MapRequestBlockCodeController,
    private val account: AccountRepository,
    private val clock: Clock,
    private val dispatchers: AppDispatchers,
    id: Int?,
) : BaseViewModel<MapRequestState, MapRequestEffect>(initialRequestState(id)) {

    override suspend fun IntentScope.onStart() {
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

    fun onRetrySave() {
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
        if (currentState.form.code.isEmpty()) launchReplacing(BLOCK_CODE) { prefillBlockCode() }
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

    private companion object {
        const val DEBOUNCE = "debounce"
        const val PROFILE = "profile"
        const val BLOCK_CODE = "block_code"
        const val AUTOSAVE_DELAY_MILLIS = 1_500L
    }
}
