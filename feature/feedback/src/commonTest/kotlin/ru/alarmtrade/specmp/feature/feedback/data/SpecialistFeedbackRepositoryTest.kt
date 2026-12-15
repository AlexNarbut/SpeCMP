package ru.alarmtrade.specmp.feature.feedback.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.common.core.exceptions.NetworkIsNotAvailableException
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.interactors.feedback.requests.SendFeedbackRequest
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.appError
import ru.alarmtrade.specmp.feature.feedback.data.datasource.FeedbackDataSource
import ru.alarmtrade.specmp.feature.feedback.data.repository.SpecialistFeedbackRepository

class SpecialistFeedbackRepositoryTest {

    private val source = FakeFeedbackDataSource()
    private val repository = SpecialistFeedbackRepository(source)

    @Test
    fun sendsTextAndRatingAsFloat() = runTest {
        assertIs<Response.Success<Unit>>(repository.send("Отзыв\nв две строки", 4))
        assertEquals(SendFeedbackRequest(feedback = "Отзыв\nв две строки", rating = 4f), source.requests.single())
    }

    @Test
    fun networkErrorBecomesNoConnection() = runTest {
        source.result = SpecialistResponse.Error.Network(NetworkIsNotAvailableException())
        val error = assertIs<Response.Error>(repository.send("x", 5))
        assertEquals(ApiError.NoConnection, error.exception.appError)
    }

    private class FakeFeedbackDataSource : FeedbackDataSource {
        var result: SpecialistResponse<Unit> = SpecialistResponse.Success(Unit)
        val requests = mutableListOf<SendFeedbackRequest>()

        override suspend fun send(request: SendFeedbackRequest): SpecialistResponse<Unit> {
            requests += request
            return result
        }
    }
}
