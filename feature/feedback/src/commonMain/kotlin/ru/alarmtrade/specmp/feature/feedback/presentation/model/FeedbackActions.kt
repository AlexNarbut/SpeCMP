package ru.alarmtrade.specmp.feature.feedback.presentation.model

import androidx.compose.runtime.Immutable

@Immutable
internal data class FeedbackActions(
    val onBack: () -> Unit,
    val onRatingChange: (Int) -> Unit,
    val onTextChange: (String) -> Unit,
    val onSubmit: () -> Unit,
    val onDone: () -> Unit,
    val onLeaveConfirm: () -> Unit,
    val onLeaveDismiss: () -> Unit,
)

internal object FeedbackTags {
    const val RATING = "feedback_rating"
    const val TEXT = "feedback_text"
    const val SUBMIT = "feedback_submit"
    const val LEAVE_YES = "feedback_leave_yes"
    const val LEAVE_NO = "feedback_leave_no"
}
