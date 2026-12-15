package ru.alarmtrade.specmp.feature.feedback.presentation.screen.feedback

import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.ui.viewmodel.BaseViewModel
import ru.alarmtrade.specmp.feature.feedback.domain.repository.FeedbackRepository
import ru.alarmtrade.specmp.feature.feedback.presentation.model.FeedbackFailure

internal class FeedbackViewModel(private val repository: FeedbackRepository, private val dispatchers: AppDispatchers) :
    BaseViewModel<FeedbackState, FeedbackEffect>(FeedbackState()) {

    fun onRatingChange(rating: Int) {
        intent { reduce { if (sending) this else copy(draft = draft.copy(rating = rating)) } }
    }

    fun onTextChange(text: String) {
        intent { reduce { if (sending) this else copy(draft = draft.withMessage(text)) } }
    }

    fun onSubmit() {
        intent {
            executeWithProceedLock {
                if (currentState.phase != FeedbackPhase.Form) return@executeWithProceedLock
                reduce { copy(attempted = true) }
                val draft = currentState.draft
                if (draft.errors.isNotEmpty()) return@executeWithProceedLock
                reduce { copy(phase = FeedbackPhase.Sending, failure = null) }
                val response = withContext(dispatchers.io) { repository.send(draft.normalizedMessage, draft.rating) }
                when (response) {
                    is Response.Success -> reduce { FeedbackState(phase = FeedbackPhase.Done) }

                    is Response.Error -> {
                        logger.w(response.exception) { "Feedback is not sent" }
                        reduce { copy(phase = FeedbackPhase.Form, failure = FeedbackFailure.from(response.exception)) }
                    }
                }
            }
        }
    }

    fun onBack() {
        intent {
            val state = currentState
            when {
                state.sending -> Unit
                state.phase == FeedbackPhase.Form && !state.draft.isEmpty -> reduce { copy(leaveDialog = true) }
                else -> postSideEffect(FeedbackEffect.Close)
            }
        }
    }

    fun onDone() {
        intent { postSideEffect(FeedbackEffect.Close) }
    }

    fun onLeaveConfirm() {
        intent {
            reduce { copy(leaveDialog = false) }
            postSideEffect(FeedbackEffect.Close)
        }
    }

    fun onLeaveDismiss() {
        intent { reduce { copy(leaveDialog = false) } }
    }
}
