package ru.alarmtrade.specmp.assistant

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.specialist.voice.VoiceAvailability as SdkVoiceAvailability
import ru.alarmtrade.specialist.voice.VoiceContext
import ru.alarmtrade.specialist.voice.VoiceEndReason as SdkVoiceEndReason
import ru.alarmtrade.specialist.voice.VoiceError as SdkVoiceError
import ru.alarmtrade.specialist.voice.VoiceEvent as SdkVoiceEvent
import ru.alarmtrade.specialist.voice.VoiceInteractor
import ru.alarmtrade.specialist.voice.VoiceState
import ru.alarmtrade.specialist.voice.VoiceStatus
import ru.alarmtrade.specialist.voice.VoiceTimeoutStage
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.AssistantVoiceException
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEndReason
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceRequest

@OptIn(ExperimentalCoroutinesApi::class)
class AppAssistantVoiceRepositoryTest {

    private val interactor = Interactor()
    private val repository = AppAssistantVoiceRepository(interactor)

    private fun TestScope.phrase(
        request: VoiceRequest = VoiceRequest("ru"),
    ): Pair<MutableList<Response<VoiceEvent>>, Job> {
        val items = mutableListOf<Response<VoiceEvent>>()
        val job = launch(UnconfinedTestDispatcher(testScheduler), CoroutineStart.UNDISPATCHED) {
            repository.recognize(request).toList(items)
        }
        runCurrent()
        return items to job
    }

    private val List<Response<VoiceEvent>>.events get() = map { assertIs<Response.Success<VoiceEvent>>(it).value }

    @Test
    fun subscriptionStartsOnePhraseWithLanguageAndConversation() = runTest {
        val (_, job) = phrase(VoiceRequest("en", "conversation-1"))

        assertEquals(listOf(VoiceContext("en", "conversation-1")), interactor.started)
        job.cancel()
    }

    @Test
    fun statesAndEventsBecomeOnePhraseThatEndsWithFinal() = runTest {
        val (items, job) = phrase()

        interactor.state.value = VoiceState.Connecting
        interactor.state.value = VoiceState.Listening
        interactor.state.value = VoiceState.Hearing
        interactor.events.emit(SdkVoiceEvent.InputLevel(0.1f))
        interactor.events.emit(SdkVoiceEvent.Partial(1, "покажи", 0))
        interactor.state.value = VoiceState.Listening
        interactor.events.emit(SdkVoiceEvent.Final("Покажи.", SdkVoiceEndReason.Silence))
        runCurrent()

        assertEquals(
            listOf(
                VoiceEvent.Listening,
                VoiceEvent.Speech(active = true),
                VoiceEvent.Level(1f),
                VoiceEvent.Partial("покажи", 0),
                VoiceEvent.Speech(active = false),
                VoiceEvent.Final("Покажи.", VoiceEndReason.SILENCE),
            ),
            items.events,
        )
        assertTrue(job.isCompleted)
    }

    @Test
    fun speechSeenBeforeListeningStillReportsListeningFirst() = runTest {
        val (items, job) = phrase()

        interactor.state.value = VoiceState.Hearing
        runCurrent()

        assertEquals(listOf(VoiceEvent.Listening, VoiceEvent.Speech(active = true)), items.events)
        job.cancel()
    }

    @Test
    fun errorEndsThePhraseWithVoiceException() = runTest {
        val (items, job) = phrase()

        interactor.events.emit(SdkVoiceEvent.Error(SdkVoiceError.Timeout(VoiceTimeoutStage.Ready)))
        runCurrent()

        val exception = assertIs<AssistantVoiceException>(assertIs<Response.Error>(items.single()).exception)
        assertEquals(VoiceFailure.TIMEOUT, exception.failure)
        assertTrue(job.isCompleted)
    }

    @Test
    fun resultOfThePreviousPhraseIsNotReplayed() = runTest {
        interactor.state.value = VoiceState.Completed("Старое.", SdkVoiceEndReason.Silence)

        val (items, job) = phrase()

        assertTrue(items.isEmpty())
        assertEquals(1, interactor.started.size)
        job.cancel()
    }

    @Test
    fun newPhraseWaitsUntilTheCancelledOneIsGone() = runTest {
        interactor.state.value = VoiceState.Hearing

        val (items, job) = phrase()
        assertTrue(interactor.started.isEmpty())

        interactor.state.value = VoiceState.Idle
        runCurrent()

        assertEquals(1, interactor.started.size)
        assertTrue(items.isEmpty())
        job.cancel()
    }

    @Test
    fun cancellingTheSubscriptionCancelsThePhrase() = runTest {
        val (_, job) = phrase()

        job.cancel()
        runCurrent()

        assertEquals(1, interactor.cancels)
    }

    @Test
    fun stopAndRefreshGoToTheInteractor() = runTest {
        assertIs<Response.Success<Unit>>(repository.stop())
        assertIs<Response.Success<Unit>>(repository.refreshAvailability())

        assertEquals(1, interactor.stops)
        assertEquals(1, interactor.refreshes)
    }

    @Test
    fun availabilitySkipsUnknownAndFollowsTheInteractor() = runTest {
        val items = mutableListOf<Response<VoiceAvailability>>()
        val job = launch(UnconfinedTestDispatcher(testScheduler)) { repository.availability().toList(items) }
        runCurrent()
        assertTrue(items.isEmpty())

        interactor.availability.value = SdkVoiceAvailability(VoiceStatus.Ok)
        runCurrent()

        assertEquals(listOf<Response<VoiceAvailability>>(Response.Success(VoiceAvailability.Available())), items)
        job.cancel()
    }

    private class Interactor : VoiceInteractor {
        override val state = MutableStateFlow<VoiceState>(VoiceState.Idle)
        override val events = MutableSharedFlow<SdkVoiceEvent>()
        override val availability = MutableStateFlow(SdkVoiceAvailability())
        val started = mutableListOf<VoiceContext>()
        var stops = 0
        var cancels = 0
        var refreshes = 0

        override suspend fun refreshAvailability() {
            refreshes++
        }

        override suspend fun startRecording(context: VoiceContext) {
            started += context
        }

        override suspend fun stopRecording() {
            stops++
        }

        override fun cancel() {
            cancels++
        }
    }
}
