package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password

import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.ui.viewmodel.BaseViewModel
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordField
import ru.alarmtrade.specmp.feature.account.domain.model.WrongCurrentPasswordException
import ru.alarmtrade.specmp.feature.account.domain.repository.AccountRepository
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure

internal class PasswordViewModel(private val repository: AccountRepository, private val dispatchers: AppDispatchers) :
    BaseViewModel<PasswordState, PasswordEffect>(PasswordState()) {

    fun onValueChange(field: PasswordField, value: String) {
        intent {
            reduce {
                if (saving) return@reduce this
                when (field) {
                    PasswordField.Current -> copy(draft = draft.copy(current = value), wrongCurrent = false)
                    PasswordField.New -> copy(draft = draft.copy(new = value))
                    PasswordField.Repeat -> copy(draft = draft.copy(repeat = value))
                }
            }
        }
    }

    fun onVisibilityToggle(field: PasswordField) {
        intent { reduce { copy(visible = if (field in visible) visible - field else visible + field) } }
    }

    fun onBack() {
        intent { if (!currentState.saving) postSideEffect(PasswordEffect.Close) }
    }

    fun onSubmit() {
        intent {
            executeWithProceedLock {
                if (currentState.saving) return@executeWithProceedLock
                reduce { copy(attempted = true) }
                val draft = currentState.draft
                if (draft.errors.isNotEmpty() || currentState.wrongCurrent) return@executeWithProceedLock
                reduce { copy(saving = true, failure = null) }
                val response = withContext(dispatchers.io) {
                    repository.changePassword(draft.current, draft.normalizedNew)
                }
                when (response) {
                    is Response.Success -> postSideEffect(PasswordEffect.Changed)

                    is Response.Error -> {
                        logger.w(response.exception) { "Password is not changed" }
                        reduce {
                            if (response.exception is WrongCurrentPasswordException) {
                                copy(saving = false, wrongCurrent = true)
                            } else {
                                copy(saving = false, failure = AccountFailure.from(response.exception))
                            }
                        }
                    }
                }
            }
        }
    }
}
