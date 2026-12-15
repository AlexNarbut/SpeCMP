package ru.alarmtrade.specmp.feature.feedback.domain.model

enum class FeedbackField { Rating, Text }

data class FeedbackDraft(val rating: Int, val message: String) {

    val normalizedMessage: String get() = message.trim()

    val errors: Set<FeedbackField>
        get() = buildSet {
            if (rating !in 1..MAX_RATING) add(FeedbackField.Rating)
            if (normalizedMessage.isEmpty()) add(FeedbackField.Text)
        }

    val isEmpty: Boolean get() = rating == 0 && normalizedMessage.isEmpty()

    fun withMessage(value: String): FeedbackDraft = copy(message = value.take(MESSAGE_MAX_LENGTH))

    companion object {
        val Empty = FeedbackDraft(rating = 0, message = "")
        const val MAX_RATING = 5
        const val MESSAGE_MAX_LENGTH = 1000
    }
}
