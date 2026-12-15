package ru.alarmtrade.specmp.feature.feedback.data.datasource

import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.interactors.feedback.AppFeedbackInteractor
import ru.alarmtrade.specialist.interactors.feedback.requests.SendFeedbackRequest

internal interface FeedbackDataSource {
    suspend fun send(request: SendFeedbackRequest): SpecialistResponse<Unit>
}

internal class SpecialistFeedbackDataSource(private val interactor: AppFeedbackInteractor) : FeedbackDataSource {
    override suspend fun send(request: SendFeedbackRequest): SpecialistResponse<Unit> =
        interactor.sendFeedbackUseCase.execute(request)
}
