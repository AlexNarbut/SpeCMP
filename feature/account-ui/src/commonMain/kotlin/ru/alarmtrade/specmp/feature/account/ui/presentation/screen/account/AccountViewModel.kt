package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.onError
import ru.alarmtrade.specmp.core.common.phone.PhoneNumbers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.asLCEState
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.core.ui.lce.refreshedWith
import ru.alarmtrade.specmp.core.ui.lce.refreshing
import ru.alarmtrade.specmp.core.ui.viewmodel.BaseViewModel
import ru.alarmtrade.specmp.feature.account.domain.model.AccountName
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.account.domain.repository.AccountRepository
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure
import ru.alarmtrade.specmp.feature.authstate.domain.service.AccountDeletionNotice
import ru.alarmtrade.specmp.feature.authstate.domain.usecase.ReleaseAccountStateUseCase

internal class AccountViewModel(
    private val repository: AccountRepository,
    private val releaseAccountState: ReleaseAccountStateUseCase,
    private val deletionNotice: AccountDeletionNotice,
    private val dispatchers: AppDispatchers,
) : BaseViewModel<AccountState, AccountEffect>(AccountState()) {

    override suspend fun IntentScope.onStart() {
        repository.profileUpdates.collectIntoState(onError = { this }) { profile ->
            copy(profile = LCEState.Content(profile))
        }
        load()
    }

    fun onRetry() {
        intent {
            if (currentState.profile !is LCEState.Error) return@intent
            reduce { copy(profile = LCEState.Loading) }
            load()
        }
    }

    fun onRefresh() {
        intent {
            if (currentState.profile !is LCEState.Content) return@intent
            executeWithProceedLock {
                reduce { copy(profile = profile.refreshing()) }
                val response = withContext(dispatchers.io) { repository.refreshProfile() }
                reduce { copy(profile = profile.refreshedWith(response, AccountFailure::from).withoutUpdateError()) }
                if (response is Response.Error) {
                    logger.w(response.exception) { "Account profile is not refreshed" }
                    postSideEffect(AccountEffect.RefreshFailed(AccountFailure.from(response.exception)))
                }
            }
        }
    }

    fun onEditName() {
        intent {
            val profile = currentProfile() ?: return@intent
            reduce { copy(edit = AccountEdit(AccountField.Name, original = profile.name, value = profile.name)) }
        }
    }

    fun onEditPhone() {
        intent {
            val profile = currentProfile() ?: return@intent
            val digits = PhoneNumbers.fromRaw(profile.phone.orEmpty())
            reduce { copy(edit = AccountEdit(AccountField.Phone, original = digits, value = digits)) }
        }
    }

    fun onEditValueChange(value: String) {
        intent {
            reduce {
                val current = edit?.takeUnless { it.saving } ?: return@reduce this
                copy(edit = current.copy(value = value, failure = null))
            }
        }
    }

    fun onEditDismiss() {
        intent { reduce { if (edit?.saving == true) this else copy(edit = null) } }
    }

    fun onEditSave() {
        intent {
            executeWithProceedLock {
                val edit = currentState.edit ?: return@executeWithProceedLock
                val profile = currentProfile() ?: return@executeWithProceedLock
                if (!edit.changed || edit.saving) return@executeWithProceedLock
                reduce { copy(edit = edit.copy(attempted = true)) }
                if (edit.error != null) return@executeWithProceedLock
                reduce { copy(edit = edit.copy(attempted = true, saving = true, failure = null)) }
                val (fullName, phone) = when (edit.field) {
                    AccountField.Name -> AccountName.normalize(edit.value) to profile.phone.orEmpty()
                    AccountField.Phone -> profile.name to PhoneNumbers.toE164(edit.value)
                }
                when (val response = withContext(dispatchers.io) { repository.updateContacts(fullName, phone) }) {
                    is Response.Success -> {
                        reduce { copy(profile = LCEState.Content(response.value), edit = null) }
                        postSideEffect(AccountEffect.Saved)
                    }

                    is Response.Error -> {
                        logger.w(response.exception) { "Contacts are not saved" }
                        val failure = AccountFailure.from(response.exception)
                        reduce { copy(edit = this.edit?.copy(saving = false, failure = failure)) }
                    }
                }
            }
        }
    }

    fun onDeleteClick() {
        intent { reduce { if (profile is LCEState.Content) copy(delete = AccountDelete()) else this } }
    }

    fun onDeleteAgreeChange(agreed: Boolean) {
        intent {
            reduce {
                val current = delete?.takeUnless { it.deleting } ?: return@reduce this
                copy(delete = current.copy(agreed = agreed))
            }
        }
    }

    fun onDeleteDismiss() {
        intent { reduce { if (delete?.deleting == true) this else copy(delete = null) } }
    }

    fun onDeleteConfirm() {
        intent {
            executeWithProceedLock {
                val delete = currentState.delete ?: return@executeWithProceedLock
                if (!delete.agreed || delete.deleting) return@executeWithProceedLock
                reduce { copy(delete = delete.copy(deleting = true, failure = null)) }
                deleteAccount()
            }
        }
    }

    private suspend fun deleteAccount() = subIntent {
        // До запроса: SDK завершает сессию раньше, чем вернёт ответ, и экран входа уже должен знать о сообщении.
        deletionNotice.expect()
        when (val response = withContext(dispatchers.io) { repository.deleteAccount() }) {
            // SDK уже завершил сессию: зона сменится и унесёт эту VM — очистку доводим, даже если её отменят.
            is Response.Success -> withContext(NonCancellable + dispatchers.io) {
                releaseAccountState().onError { logger.w(it) { "Account state is not released after deletion" } }
            }

            is Response.Error -> {
                logger.w(response.exception) { "Account is not deleted" }
                deletionNotice.cancel()
                val failure = AccountFailure.from(response.exception)
                reduce { copy(delete = delete?.copy(deleting = false, failure = failure)) }
            }
        }
    }

    private suspend fun load() = subIntent {
        val response = withContext(dispatchers.io) { repository.currentProfile() }
        if (response is Response.Error) logger.w(response.exception) { "Account profile is not loaded" }
        reduce { copy(profile = response.asLCEState(AccountFailure::from)) }
    }

    private fun currentProfile(): AccountProfile? = currentState.profile.content

    private fun LCEState<AccountProfile, AccountFailure>.withoutUpdateError() =
        if (this is LCEState.Content) copy(updateError = null) else this
}
