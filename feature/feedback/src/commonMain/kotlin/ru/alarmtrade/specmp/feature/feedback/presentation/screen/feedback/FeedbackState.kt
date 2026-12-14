package ru.alarmtrade.specmp.feature.feedback.presentation.screen.feedback

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.feedback.domain.model.FeedbackDraft
import ru.alarmtrade.specmp.feature.feedback.domain.model.FeedbackField
import ru.alarmtrade.specmp.feature.feedback.presentation.model.FeedbackFailure

internal enum class FeedbackPhase { Form, Sending, Done }

@Immutable
internal data class FeedbackState(
    val draft: FeedbackDraft = FeedbackDraft.Empty,
    val attempted: Boolean = false,
    val phase: FeedbackPhase = FeedbackPhase.Form,
    val failure: FeedbackFailure? = null,
    val leaveDialog: Boolean = false,
) {
    val errors: Set<FeedbackField> get() = if (attempted) draft.errors else emptySet()

    val sending: Boolean get() = phase == FeedbackPhase.Sending
}

internal sealed interface FeedbackEffect {
    data object Close : FeedbackEffect
}
