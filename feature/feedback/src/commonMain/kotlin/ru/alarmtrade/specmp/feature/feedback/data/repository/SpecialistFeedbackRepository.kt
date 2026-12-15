package ru.alarmtrade.specmp.feature.feedback.data.repository

import ru.alarmtrade.specialist.interactors.feedback.requests.SendFeedbackRequest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse
import ru.alarmtrade.specmp.feature.feedback.data.datasource.FeedbackDataSource
import ru.alarmtrade.specmp.feature.feedback.domain.repository.FeedbackRepository

internal class SpecialistFeedbackRepository(private val dataSource: FeedbackDataSource) : FeedbackRepository {
    override suspend fun send(text: String, rating: Int): Response<Unit> =
        dataSource.send(SendFeedbackRequest(feedback = text, rating = rating.toFloat())).toResponse()
}
