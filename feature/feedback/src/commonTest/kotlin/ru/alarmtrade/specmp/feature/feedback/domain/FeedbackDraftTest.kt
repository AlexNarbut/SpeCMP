package ru.alarmtrade.specmp.feature.feedback.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import ru.alarmtrade.specmp.feature.feedback.domain.model.FeedbackDraft
import ru.alarmtrade.specmp.feature.feedback.domain.model.FeedbackField

class FeedbackDraftTest {

    @Test
    fun `empty draft has rating and text errors`() {
        assertEquals(setOf(FeedbackField.Rating, FeedbackField.Text), FeedbackDraft.Empty.errors)
        assertTrue(FeedbackDraft.Empty.isEmpty)
    }

    @Test
    fun `blank text is an error, rating 1 to 5 is valid`() {
        assertEquals(setOf(FeedbackField.Text), FeedbackDraft(rating = 1, message = "  \n ").errors)
        assertEquals(emptySet(), FeedbackDraft(rating = 5, message = "ok").errors)
        assertEquals(setOf(FeedbackField.Rating), FeedbackDraft(rating = 6, message = "ok").errors)
    }

    @Test
    fun `text is trimmed but line breaks inside are kept`() {
        assertEquals("first\n\nsecond", FeedbackDraft(rating = 3, message = "  first\n\nsecond \n").normalizedMessage)
    }

    @Test
    fun `input over the limit is cut`() {
        val draft = FeedbackDraft.Empty.withMessage("a".repeat(FeedbackDraft.MESSAGE_MAX_LENGTH + 5))
        assertEquals(FeedbackDraft.MESSAGE_MAX_LENGTH, draft.message.length)
    }
}
