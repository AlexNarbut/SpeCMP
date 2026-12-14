package ru.alarmtrade.specmp.feature.feedback.domain.repository

import ru.alarmtrade.specmp.core.common.Response

interface FeedbackRepository {
    suspend fun send(text: String, rating: Int): Response<Unit>
}
