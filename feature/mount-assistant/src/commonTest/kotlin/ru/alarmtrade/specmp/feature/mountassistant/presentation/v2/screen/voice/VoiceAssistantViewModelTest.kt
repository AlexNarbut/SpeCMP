package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.localization.AppLocale
import ru.alarmtrade.specmp.core.permissions.PermissionResult
import ru.alarmtrade.specmp.core.speech.VoiceFeedbackCue
import ru.alarmtrade.specmp.core.testing.FakeAppForegroundProvider
import ru.alarmtrade.specmp.core.testing.FakeVoiceFeedback
import ru.alarmtrade.specmp.core.testing.FakeVoiceFeedbackSettings
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEndReason
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceLimits
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason
import ru.alarmtrade.specmp.feature.mountassistant.testing.v2.FakeAppLocaleStore
import ru.alarmtrade.specmp.feature.mountassistant.testing.v2.FakeAssistantVoiceRepository
import ru.alarmtrade.specmp.feature.mountassistant.testing.v2.FakeVoicePermissions

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceAssistantViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val voice = FakeAssistantVoiceRepository()
    private val permissions = FakeVoicePermissions()
    private val foreground = FakeAppForegroundProvider()
    private val feedback = FakeVoiceFeedback()
    private val feedbackSettings = FakeVoiceFeedbackSettings()
    private val viewModels = mutableListOf<VoiceAssistantViewModel>()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun test(block: suspend TestScope.() -> Unit): TestResult = runTest(dispatcher) {
        try {
            block()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun TestScope.viewModel(
        locale: AppLocale = AppLocale.Russian,
    ): Pair<VoiceAssistantViewModel, MutableList<VoiceAssistantEffect>> {
        val vm = VoiceAssistantViewModel(
            voice,
            permissions,
            foreground,
            FakeAppLocaleStore(locale),
            feedback,
            feedbackSettings,
        )
            .also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        val effects = mutableListOf<VoiceAssistantEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        runCurrent()
        return vm to effects
    }

    private val VoiceAssistantViewModel.now: VoiceAssistantState get() = state.value

    /** Запись идёт и сервер слушает: «Подключаюсь» не показывалось. */
    private fun TestScope.listening(vm: VoiceAssistantViewModel) {
        vm.onMicClick()
        voice.emit(VoiceEvent.Listening)
        runCurrent()
        assertEquals(VoicePhase.Listening(hearing = false), vm.now.phase)
    }

    /** Достаточно долго и со звуком, но сервер ещё ничего не сообщил: «Готово» дойдёт до сервера. */
    private fun TestScope.loudEnough() {
        advanceTimeBy(500.milliseconds)
        voice.emit(VoiceEvent.Level(0.8f))
        runCurrent()
    }

    @Test
    fun `starts idle and asks the server once`() = test {
        val (vm, effects) = viewModel()

        assertEquals(VoicePhase.Idle(), vm.now.phase)
        assertEquals(VoiceAvailability.Available(), vm.now.availability)
        assertEquals(1, voice.refreshes)
        assertTrue(effects.isEmpty())
        assertEquals(VoiceTag.READY, vm.now.scene().tag)
    }

    @Test
    fun `server limits come from availability`() = test {
        voice.availability.value = Response.Success(
            VoiceAvailability.Available(VoiceLimits(maxUtterance = 30.seconds, noSpeech = 3.seconds)),
        )
        val (vm, _) = viewModel()

        assertEquals(30.seconds, vm.now.limits.maxUtterance)
        assertEquals(3.seconds, vm.now.limits.noSpeech)
    }

    @Test
    fun `mic without permission shows the rationale before the system dialog`() = test {
        permissions.granted = false
        val (vm, _) = viewModel()

        vm.onMicClick()

        assertEquals(VoicePhase.Permission, vm.now.phase)
        assertEquals(0, permissions.requests)
        assertTrue(voice.requests.isEmpty())
        assertEquals(VoiceTag.MIC_ACCESS, vm.now.scene().tag)
    }

    @Test
    fun `rationale continue with grant starts recording`() = test {
        permissions.granted = false
        val (vm, _) = viewModel()
        vm.onMicClick()

        vm.onPermissionContinue()

        assertEquals(1, permissions.requests)
        assertEquals(listOf("ru"), voice.requests.map { it.language })
        assertTrue(vm.now.recording)
    }

    @Test
    fun `rationale not now returns to idle without asking`() = test {
        permissions.granted = false
        val (vm, _) = viewModel()
        vm.onMicClick()

        vm.onPermissionDismiss()

        assertEquals(VoicePhase.Idle(), vm.now.phase)
        assertEquals(0, permissions.requests)
    }

    @Test
    fun `denied permission offers settings and recovers on return`() = test {
        permissions.granted = false
        permissions.requestResult = PermissionResult.Denied(canOpenSettings = true)
        val (vm, _) = viewModel()
        vm.onMicClick()
        vm.onPermissionContinue()

        assertEquals(VoicePhase.PermissionDenied, vm.now.phase)
        assertEquals(VoiceMicKind.OFF, vm.now.scene().mic)
        vm.onMicClick()
        assertTrue(voice.requests.isEmpty())

        vm.onOpenSettingsClick()
        assertEquals(1, permissions.settingsOpened)
        foreground.foregroundReturns.emit(Unit)
        assertEquals(VoicePhase.PermissionDenied, vm.now.phase)

        permissions.granted = true
        foreground.foregroundReturns.emit(Unit)
        assertEquals(VoicePhase.Idle(), vm.now.phase)
    }

    @Test
    fun `english app language goes to the request`() = test {
        val (vm, _) = viewModel(AppLocale.English)

        vm.onMicClick()

        assertEquals(listOf("en"), voice.requests.map { it.language })
    }

    @Test
    fun `fast connection goes straight to listening`() = test {
        val (vm, _) = viewModel()

        vm.onMicClick()
        assertTrue(vm.now.starting)
        assertEquals(VoicePhase.Idle(), vm.now.phase)
        advanceTimeBy(200.milliseconds)
        voice.emit(VoiceEvent.Listening)
        runCurrent()

        assertEquals(VoicePhase.Listening(), vm.now.phase)
        assertFalse(vm.now.starting)
        advanceTimeBy(2.seconds)
        assertIs<VoicePhase.Listening>(vm.now.phase)
        assertEquals(VoiceTag.LISTENING, vm.now.scene().tag)
    }

    @Test
    fun `slow connection shows connecting after 300 ms and holds it for 400 ms`() = test {
        val (vm, _) = viewModel()

        vm.onMicClick()
        advanceTimeBy(299.milliseconds)
        assertEquals(VoicePhase.Idle(), vm.now.phase)
        advanceTimeBy(2.milliseconds)
        assertEquals(VoicePhase.Connecting(), vm.now.phase)
        assertEquals(VoiceMicKind.CONNECT, vm.now.scene().mic)

        voice.emit(VoiceEvent.Listening)
        runCurrent()
        assertEquals(VoicePhase.Connecting(held = true, ready = true), vm.now.phase)
        advanceTimeBy(400.milliseconds)
        assertEquals(VoicePhase.Listening(), vm.now.phase)
    }

    @Test
    fun `connecting longer than the hold switches on ready`() = test {
        val (vm, _) = viewModel()

        vm.onMicClick()
        advanceTimeBy(1.seconds)
        assertEquals(VoicePhase.Connecting(held = false), vm.now.phase)
        voice.emit(VoiceEvent.Listening)
        runCurrent()

        assertEquals(VoicePhase.Listening(), vm.now.phase)
    }

    @Test
    fun `taps are ignored while connecting`() = test {
        val (vm, _) = viewModel()

        vm.onMicClick()
        vm.onMicClick()
        advanceTimeBy(350.milliseconds)
        vm.onMicClick()

        assertEquals(1, voice.requests.size)
        assertEquals(0, voice.stops)
    }

    @Test
    fun `speech moves silence to hearing with stable start and pale tail`() = test {
        val (vm, _) = viewModel()
        listening(vm)

        voice.emit(VoiceEvent.Speech(active = true))
        runCurrent()
        assertEquals(VoicePhase.Listening(hearing = true), vm.now.phase)

        voice.emit(VoiceEvent.Partial("покажи время работы", stableChars = 7))
        runCurrent()
        assertEquals("покажи ", vm.now.transcript.stable)
        assertEquals("время работы", vm.now.transcript.tail)
        assertEquals("покажи время работы", vm.now.transcript.full)
        assertEquals(VoiceTag.HEARING, vm.now.scene().tag)
        assertTrue(vm.now.scene().wave)
    }

    @Test
    fun `partial text alone marks hearing and level is kept`() = test {
        val (vm, _) = viewModel()
        listening(vm)

        voice.emit(VoiceEvent.Partial("покажи", stableChars = 0))
        voice.emit(VoiceEvent.Level(0.8f))
        runCurrent()

        assertEquals(VoicePhase.Listening(hearing = true), vm.now.phase)
        assertEquals(0.8f, vm.now.level)
    }

    @Test
    fun `recording time ticks while listening`() = test {
        val (vm, _) = viewModel()
        listening(vm)

        advanceTimeBy(4.seconds + 100.milliseconds)

        assertEquals(4, vm.now.elapsedSeconds)
    }

    @Test
    fun `second mic tap finishes and the final text goes to search`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Partial("покажи время", stableChars = 6))
        runCurrent()

        vm.onMicClick()
        assertEquals(VoicePhase.Processing, vm.now.phase)
        assertEquals(1, voice.stops)
        assertEquals(VoiceMicKind.BUSY, vm.now.scene().mic)
        assertEquals("покажи время", vm.now.transcript.full)

        voice.emit(VoiceEvent.Final("Покажи время автозапуска.", VoiceEndReason.CLIENT_STOP))
        runCurrent()

        assertEquals(VoicePhase.Done("Покажи время автозапуска.", spoken = true), vm.now.phase)
        assertEquals(listOf<VoiceAssistantEffect>(VoiceAssistantEffect.Search("Покажи время автозапуска.")), effects)
        assertFalse(vm.now.recording)
        assertEquals(0, voice.cancelled)
    }

    @Test
    fun `pause on the server ends the phrase without the second tap`() = test {
        val (vm, effects) = viewModel()
        listening(vm)

        voice.emit(VoiceEvent.Final("Где турботаймер", VoiceEndReason.SILENCE))
        runCurrent()

        assertEquals(VoicePhase.Done("Где турботаймер", spoken = true), vm.now.phase)
        assertEquals(1, effects.size)
        assertEquals(0, voice.stops)
    }

    @Test
    fun `cleaned text goes to search and the verbatim one is shown under it`() = test {
        val (vm, effects) = viewModel()
        listening(vm)

        voice.emit(
            VoiceEvent.Final("ну это покажи время автозапуска", VoiceEndReason.SILENCE, "Покажи время автозапуска"),
        )
        runCurrent()

        assertEquals(
            VoicePhase.Done("Покажи время автозапуска", spoken = true, verbatim = "ну это покажи время автозапуска"),
            vm.now.phase,
        )
        assertEquals(listOf<VoiceAssistantEffect>(VoiceAssistantEffect.Search("Покажи время автозапуска")), effects)

        vm.onEditClick()
        assertEquals(VoicePhase.TextEntry(TextOrigin.EDIT, "ну это покажи время автозапуска"), vm.now.phase)
        assertEquals("Покажи время автозапуска", vm.now.draft)
    }

    @Test
    fun `verbatim is hidden when cleanup changed nothing`() = test {
        val (vm, _) = viewModel()
        listening(vm)

        voice.emit(VoiceEvent.Final("Покажи время", VoiceEndReason.SILENCE, "Покажи время"))
        runCurrent()

        assertEquals(VoicePhase.Done("Покажи время", spoken = true), vm.now.phase)
        vm.onEditClick()
        assertEquals(VoicePhase.TextEntry(TextOrigin.EDIT), vm.now.phase)
    }

    @Test
    fun `typed beginning joins both the cleaned and the verbatim text`() = test {
        val (vm, effects) = viewModel()
        vm.onTextClick()
        vm.onDraftChange("Где турботаймер")
        vm.onMicClick()
        runCurrent()
        voice.emit(VoiceEvent.Listening)
        runCurrent()

        voice.emit(VoiceEvent.Final("ну и как его включить", VoiceEndReason.SILENCE, "И как его включить"))
        runCurrent()

        assertEquals(
            VoicePhase.Done(
                "Где турботаймер И как его включить",
                spoken = true,
                verbatim = "Где турботаймер ну и как его включить",
            ),
            vm.now.phase,
        )
        assertEquals(VoiceAssistantEffect.Search("Где турботаймер И как его включить"), effects.last())
    }

    @Test
    fun `server shutdown keeps what was recognized`() = test {
        val (vm, _) = viewModel()
        listening(vm)

        voice.emit(VoiceEvent.Final("Покажи время", VoiceEndReason.SERVER_SHUTDOWN))
        runCurrent()

        assertEquals(VoicePhase.Done("Покажи время", spoken = true), vm.now.phase)
    }

    @Test
    fun `no speech is not an error and sends nothing`() = test {
        val (vm, effects) = viewModel()
        listening(vm)

        voice.emit(VoiceEvent.Final("", VoiceEndReason.NO_SPEECH))
        runCurrent()

        assertEquals(VoicePhase.NothingHeard, vm.now.phase)
        assertEquals(VoiceTone.OFF, vm.now.scene().tone)
        assertTrue(effects.isEmpty())

        vm.onRetryClick()
        assertEquals(2, voice.requests.size)
    }

    @Test
    fun `phrases of one screen share a conversation id and another screen gets its own`() = test {
        val (vm, _) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Final("", VoiceEndReason.NO_SPEECH))
        runCurrent()
        vm.onRetryClick()
        val (other, _) = viewModel()
        listening(other)

        val ids = voice.requests.map { it.conversationId }
        assertEquals(3, ids.size)
        assertTrue(ids.all { !it.isNullOrBlank() })
        assertEquals(ids[0], ids[1])
        assertTrue(ids[2] != ids[0])
    }

    @Test
    fun `blank final after a stop is nothing heard`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        loudEnough()
        vm.onMicClick()

        voice.emit(VoiceEvent.Final("  ", VoiceEndReason.CLIENT_STOP))
        runCurrent()

        assertEquals(VoicePhase.NothingHeard, vm.now.phase)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `cancel returns to idle and sends nothing`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Partial("покажи", stableChars = 0))
        runCurrent()

        vm.onCancelClick()

        assertEquals(VoicePhase.Idle(IdleNotice.CANCELLED), vm.now.phase)
        assertEquals(1, voice.cancelled)
        assertEquals(VoiceTranscript(), vm.now.transcript)
        assertTrue(effects.isEmpty())
        advanceTimeBy(3.seconds)
        assertEquals(0, vm.now.elapsedSeconds)
    }

    @Test
    fun `cancel while processing drops the result`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        loudEnough()
        vm.onMicClick()

        vm.onCancelClick()
        voice.emit(VoiceEvent.Final("Покажи время", VoiceEndReason.CLIENT_STOP))
        runCurrent()

        assertEquals(VoicePhase.Idle(IdleNotice.CANCELLED), vm.now.phase)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `server pause moves to processing while the text is cleaned`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Partial("ну это покажи время", stableChars = 10))
        runCurrent()

        voice.emit(VoiceEvent.Processing)
        runCurrent()

        assertEquals(VoicePhase.Processing, vm.now.phase)
        assertEquals(VoiceTag.PROCESSING, vm.now.scene().tag)
        assertEquals(VoiceMicKind.BUSY, vm.now.scene().mic)
        assertEquals(VoiceCoreMode.BUSY, vm.now.scene().coreMode)
        assertEquals("ну это покажи время", vm.now.transcript.full)
        assertEquals(0f, vm.now.level)
        assertEquals(0, voice.stops)
        assertTrue(effects.isEmpty())
        assertEquals(listOf(VoiceFeedbackCue.RECORDING_STARTED), feedback.cues)
        vm.onMicClick()
        vm.onHoldEnd()
        assertEquals(0, voice.stops)
        advanceTimeBy(3.seconds)
        val elapsed = vm.now.elapsedSeconds

        voice.emit(VoiceEvent.Final("ну это покажи время", VoiceEndReason.SILENCE, "Покажи время"))
        runCurrent()

        assertEquals(VoicePhase.Done("Покажи время", spoken = true, verbatim = "ну это покажи время"), vm.now.phase)
        assertEquals(listOf<VoiceAssistantEffect>(VoiceAssistantEffect.Search("Покажи время")), effects)
        assertEquals(0, elapsed)
    }

    @Test
    fun `processing after the done button keeps one end cue`() = test {
        val (vm, _) = viewModel()
        listening(vm)
        loudEnough()

        vm.onMicClick()
        voice.emit(VoiceEvent.Processing)
        runCurrent()

        assertEquals(VoicePhase.Processing, vm.now.phase)
        assertEquals(1, voice.stops)
        assertEquals(listOf(VoiceFeedbackCue.RECORDING_STARTED, VoiceFeedbackCue.RECORDING_ENDED), feedback.cues)

        voice.emit(VoiceEvent.Final("Покажи время", VoiceEndReason.CLIENT_STOP))
        runCurrent()

        assertEquals(VoicePhase.Done("Покажи время", spoken = true), vm.now.phase)
        assertEquals(
            listOf(
                VoiceFeedbackCue.RECORDING_STARTED,
                VoiceFeedbackCue.RECORDING_ENDED,
                VoiceFeedbackCue.UNDERSTOOD,
            ),
            feedback.cues,
        )
    }

    @Test
    fun `failed cleanup goes straight to done with the raw text`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Processing)
        runCurrent()

        voice.emit(VoiceEvent.Final("ну покажи время", VoiceEndReason.SILENCE))
        runCurrent()

        assertEquals(VoicePhase.Done("ну покажи время", spoken = true), vm.now.phase)
        assertEquals(listOf<VoiceAssistantEffect>(VoiceAssistantEffect.Search("ну покажи время")), effects)
    }

    @Test
    fun `cancel during server processing drops the phrase`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Partial("покажи", stableChars = 0))
        voice.emit(VoiceEvent.Processing)
        runCurrent()

        vm.onCancelClick()

        assertEquals(VoicePhase.Idle(IdleNotice.CANCELLED), vm.now.phase)
        assertEquals(1, voice.cancelled)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `processing outside of a phrase is ignored`() = test {
        val (vm, _) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Final("Покажи время", VoiceEndReason.SILENCE))
        runCurrent()

        assertEquals(VoicePhase.Done("Покажи время", spoken = true), vm.now.processingStarted().phase)
    }

    @Test
    fun `duration limit keeps the text and offers send or add more`() = test {
        val (vm, effects) = viewModel()
        listening(vm)

        voice.emit(VoiceEvent.Final("Значит смотри", VoiceEndReason.MAX_DURATION))
        runCurrent()

        assertEquals(VoicePhase.LimitReached, vm.now.phase)
        assertEquals("Значит смотри", vm.now.transcript.full)
        assertEquals(VoiceTone.WARNING, vm.now.scene().tone)
        assertTrue(effects.isEmpty())

        vm.onSendRecognizedClick()
        assertEquals(VoicePhase.Done("Значит смотри", spoken = true), vm.now.phase)
        assertEquals(listOf<VoiceAssistantEffect>(VoiceAssistantEffect.Search("Значит смотри")), effects)
    }

    @Test
    fun `add more after the limit continues the same phrase`() = test {
        val (vm, _) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Final("Значит смотри", VoiceEndReason.MAX_DURATION))
        runCurrent()

        vm.onAddMoreClick()
        voice.emit(VoiceEvent.Listening)
        runCurrent()
        assertEquals("Значит смотри", vm.now.transcript.prefix)
        assertEquals(VoiceTag.DICTATING, vm.now.scene().tag)
        voice.emit(VoiceEvent.Final("на этой машине", VoiceEndReason.SILENCE))
        runCurrent()

        assertEquals(VoicePhase.Done("Значит смотри на этой машине", spoken = true), vm.now.phase)
    }

    @Test
    fun `overload blocks the mic for the server pause and then allows a retry`() = test {
        val (vm, _) = viewModel()
        vm.onMicClick()

        voice.fail(VoiceFailure.OVERLOADED, retryAfter = 12.seconds)
        runCurrent()

        assertEquals(VoicePhase.Failed(VoiceError.Overloaded(12)), vm.now.phase)
        assertEquals(VoiceTone.WARNING, vm.now.scene().tone)
        vm.onMicClick()
        vm.onRetryClick()
        assertEquals(1, voice.requests.size)

        advanceTimeBy(5.seconds + 10.milliseconds)
        assertEquals(VoicePhase.Failed(VoiceError.Overloaded(7)), vm.now.phase)
        advanceTimeBy(7.seconds)
        assertEquals(VoicePhase.Failed(VoiceError.Overloaded(0)), vm.now.phase)
        advanceTimeBy(5.seconds)
        assertEquals(VoicePhase.Failed(VoiceError.Overloaded(0)), vm.now.phase)

        vm.onRetryClick()
        assertEquals(2, voice.requests.size)
    }

    @Test
    fun `overload without a pause waits three seconds`() = test {
        val (vm, _) = viewModel()
        vm.onMicClick()

        voice.fail(VoiceFailure.OVERLOADED)
        runCurrent()

        assertEquals(VoicePhase.Failed(VoiceError.Overloaded(3)), vm.now.phase)
    }

    @Test
    fun `dropped connection keeps the text and can send it as is`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Partial("Поставь время автозапуска", stableChars = 8))
        runCurrent()

        voice.fail(VoiceFailure.CONNECTION_LOST)
        runCurrent()

        assertEquals(VoicePhase.Failed(VoiceError.ConnectionLost), vm.now.phase)
        assertEquals("Поставь время автозапуска", vm.now.transcript.full)
        assertEquals(VoiceTone.ERROR, vm.now.scene().tone)
        assertEquals(VoiceTag.ERROR, vm.now.scene().tag)

        vm.onSendRecognizedClick()
        assertEquals(listOf<VoiceAssistantEffect>(VoiceAssistantEffect.Search("Поставь время автозапуска")), effects)
    }

    @Test
    fun `timeout keeps the text for the text mode`() = test {
        val (vm, _) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Partial("Поставь время", stableChars = 0))
        vm.onMicClick()

        voice.fail(VoiceFailure.TIMEOUT)
        runCurrent()
        assertEquals(VoicePhase.Failed(VoiceError.Timeout), vm.now.phase)

        vm.onTextClick()
        assertEquals(VoicePhase.TextEntry(TextOrigin.MANUAL), vm.now.phase)
        assertEquals("Поставь время", vm.now.draft)
    }

    @Test
    fun `recognition failures map to their own states`() = test {
        val cases = mapOf(
            VoiceFailure.NOT_RECOGNIZED to VoiceError.NotRecognized,
            VoiceFailure.MICROPHONE_BUSY to VoiceError.MicrophoneBusy,
            VoiceFailure.OTHER to VoiceError.Other,
        )
        cases.forEach { (failure, error) ->
            val (vm, _) = viewModel()
            vm.onMicClick()

            voice.fail(failure)
            runCurrent()

            assertEquals(VoicePhase.Failed(error), vm.now.phase)
            assertFalse(vm.now.recording)
        }
    }

    @Test
    fun `phrase that ends without a result is an error`() = test {
        val (vm, _) = viewModel()
        listening(vm)

        voice.complete()
        runCurrent()

        assertEquals(VoicePhase.Failed(VoiceError.Other), vm.now.phase)
    }

    @Test
    fun `failed stop is an error`() = test {
        val (vm, _) = viewModel()
        listening(vm)
        loudEnough()
        voice.stopResult = Response.Error(IllegalStateException("closed"))

        vm.onMicClick()

        assertEquals(VoicePhase.Failed(VoiceError.Other), vm.now.phase)
        assertEquals(1, voice.cancelled)
    }

    @Test
    fun `unavailable phrase switches voice off and rechecks at 5 15 60 seconds`() = test {
        val (vm, _) = viewModel()
        vm.onMicClick()

        voice.fail(VoiceFailure.UNAVAILABLE)
        runCurrent()

        assertEquals(VoicePhase.Idle(), vm.now.phase)
        assertEquals(VoiceUnavailableReason.SERVICE_DOWN, vm.now.unavailable)
        assertEquals(VoiceMicKind.OFF, vm.now.scene().mic)
        assertEquals(VoiceCoreMode.DEAD, vm.now.scene().coreMode)
        assertEquals(5, vm.now.nextCheckSeconds)
        vm.onMicClick()
        assertEquals(1, voice.requests.size)

        voice.availability.value =
            Response.Success(VoiceAvailability.Unavailable(VoiceUnavailableReason.SERVICE_DOWN))
        advanceTimeBy(5.seconds + 10.milliseconds)
        assertEquals(2, voice.refreshes)
        assertEquals(15, vm.now.nextCheckSeconds)
        advanceTimeBy(15.seconds)
        assertEquals(3, voice.refreshes)
        assertEquals(60, vm.now.nextCheckSeconds)
        advanceTimeBy(60.seconds)
        assertEquals(4, voice.refreshes)
        assertEquals(60, vm.now.nextCheckSeconds)

        voice.availability.value = Response.Success(VoiceAvailability.Available())
        runCurrent()
        assertNull(vm.now.unavailable)
        assertNull(vm.now.nextCheckSeconds)
        assertEquals(VoiceMicKind.IDLE, vm.now.scene().mic)
        advanceTimeBy(120.seconds)
        assertEquals(4, voice.refreshes)
    }

    @Test
    fun `mic returns by itself when the recheck finds the service`() = test {
        val (vm, _) = viewModel()
        vm.onMicClick()
        voice.fail(VoiceFailure.UNAVAILABLE)
        runCurrent()

        advanceTimeBy(5.seconds + 10.milliseconds)

        assertNull(vm.now.unavailable)
        vm.onMicClick()
        assertEquals(2, voice.requests.size)
    }

    @Test
    fun `server pause for the unavailable service replaces the growing one`() = test {
        voice.availability.value = Response.Success(
            VoiceAvailability.Unavailable(VoiceUnavailableReason.SERVICE_DOWN, retryAfter = 60.seconds),
        )
        val (vm, _) = viewModel()

        assertEquals(60, vm.now.nextCheckSeconds)
        advanceTimeBy(59.seconds)
        assertEquals(1, voice.refreshes)
        advanceTimeBy(2.seconds)
        assertEquals(2, voice.refreshes)
    }

    @Test
    fun `no network keeps typing and explains by a mic tap`() = test {
        voice.availability.value =
            Response.Success(VoiceAvailability.Unavailable(VoiceUnavailableReason.NO_NETWORK))
        val (vm, effects) = viewModel()

        assertEquals(VoiceTag.UNAVAILABLE, vm.now.scene().tag)
        assertEquals(VoiceHint.TAP_FOR_REASON, vm.now.scene().hint)
        assertNull(vm.now.nextCheckSeconds)
        vm.onMicClick()
        assertTrue(voice.requests.isEmpty())
        advanceTimeBy(120.seconds)
        assertEquals(1, voice.refreshes)

        vm.onDraftChange("Где турботаймер")
        vm.onSendClick()
        assertEquals(VoicePhase.Done("Где турботаймер", spoken = false), vm.now.phase)
        assertEquals(listOf<VoiceAssistantEffect>(VoiceAssistantEffect.Search("Где турботаймер")), effects)
        assertEquals(VoiceMicKind.OFF, vm.now.scene().mic)

        vm.onMicClick()
        assertEquals(VoicePhase.Idle(), vm.now.phase)
    }

    @Test
    fun `availability error counts as the service down`() = test {
        voice.availability.value = Response.Error(IllegalStateException("no answer"))
        val (vm, _) = viewModel()

        assertEquals(VoiceUnavailableReason.SERVICE_DOWN, vm.now.unavailable)
    }

    @Test
    fun `text mode types and sends a query`() = test {
        val (vm, effects) = viewModel()

        vm.onTextClick()
        assertEquals(VoicePhase.TextEntry(TextOrigin.MANUAL), vm.now.phase)
        assertEquals(VoiceTag.TEXT, vm.now.scene().tag)
        assertNull(vm.now.scene().mic)
        assertEquals(VoiceHint.BACK_TO_VOICE, vm.now.scene().hint)

        vm.onSendClick()
        assertTrue(effects.isEmpty())

        vm.onDraftChange("  Где турботаймер ")
        assertNull(vm.now.scene().hint)
        vm.onSendClick()

        assertEquals(VoicePhase.Done("Где турботаймер", spoken = false), vm.now.phase)
        assertEquals("", vm.now.draft)
        assertEquals(listOf<VoiceAssistantEffect>(VoiceAssistantEffect.Search("Где турботаймер")), effects)
    }

    @Test
    fun `mic in the text mode keeps the typed text and dictates further`() = test {
        val (vm, effects) = viewModel()
        vm.onTextClick()
        vm.onDraftChange("Где турботаймер")

        vm.onMicClick()
        voice.emit(VoiceEvent.Listening)
        runCurrent()

        assertEquals("Где турботаймер", vm.now.transcript.prefix)
        assertEquals("", vm.now.draft)
        assertEquals(VoiceTag.DICTATING, vm.now.scene().tag)
        assertEquals(VoiceHint.TYPED_KEPT, vm.now.scene().hint)

        voice.emit(VoiceEvent.Partial("и как его", stableChars = 1))
        runCurrent()
        assertEquals("Где турботаймер и", vm.now.transcript.stableText)
        assertEquals("Где турботаймер и как его", vm.now.transcript.full)

        voice.emit(VoiceEvent.Final("и как его включить", VoiceEndReason.SILENCE))
        runCurrent()
        assertEquals(VoicePhase.Done("Где турботаймер и как его включить", spoken = true), vm.now.phase)
        assertEquals(1, effects.size)
    }

    @Test
    fun `cancel of a dictation returns the typed text to the field`() = test {
        val (vm, _) = viewModel()
        vm.onTextClick()
        vm.onDraftChange("Где турботаймер")
        vm.onMicClick()
        voice.emit(VoiceEvent.Listening)
        runCurrent()

        vm.onCancelClick()

        assertEquals(VoicePhase.TextEntry(TextOrigin.MANUAL), vm.now.phase)
        assertEquals("Где турботаймер", vm.now.draft)
    }

    @Test
    fun `text button while recording stops it and moves the text to the field`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        assertEquals(VoiceDockSide.TEXT, vm.now.scene().right)
        voice.emit(VoiceEvent.Partial("Поставь время автозапуска двадцать", stableChars = 25))
        runCurrent()

        vm.onTextClick()

        assertEquals(VoicePhase.TextEntry(TextOrigin.RECORDING), vm.now.phase)
        assertEquals("Поставь время автозапуска двадцать", vm.now.draft)
        assertEquals(VoiceTag.RECORDING_STOPPED, vm.now.scene().tag)
        assertEquals(VoiceHint.MOVED, vm.now.scene().hint)
        assertEquals(1, voice.cancelled)
        assertFalse(vm.now.recording)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `text button before any speech opens a plain text mode`() = test {
        val (vm, _) = viewModel()
        listening(vm)

        vm.onTextClick()

        assertEquals(VoicePhase.TextEntry(TextOrigin.MANUAL), vm.now.phase)
        assertEquals(1, voice.cancelled)
    }

    @Test
    fun `recognized text can be edited and sent again`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Final("Поставь время автозапуска", VoiceEndReason.SILENCE))
        runCurrent()

        vm.onEditClick()
        assertEquals(VoicePhase.TextEntry(TextOrigin.EDIT), vm.now.phase)
        assertEquals("Поставь время автозапуска", vm.now.draft)
        assertEquals(VoiceTag.EDITING, vm.now.scene().tag)
        assertEquals(VoiceHint.FIX, vm.now.scene().hint)

        vm.onDraftChange("Покажи время автозапуска")
        vm.onSendClick()
        assertEquals(VoicePhase.Done("Покажи время автозапуска", spoken = false), vm.now.phase)
        assertEquals(2, effects.size)
    }

    @Test
    fun `example phrase is sent as a query`() = test {
        val (vm, effects) = viewModel()

        vm.onExampleClick("Какая прошивка стоит")

        assertEquals(VoicePhase.Done("Какая прошивка стоит", spoken = false), vm.now.phase)
        assertEquals(listOf<VoiceAssistantEffect>(VoiceAssistantEffect.Search("Какая прошивка стоит")), effects)
    }

    @Test
    fun `app going to background stops the recording and keeps the text`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Partial("Поставь время автозапуска", stableChars = 8))
        runCurrent()

        foreground.backgroundEntries.emit(Unit)

        assertEquals(VoicePhase.Idle(IdleNotice.MINIMIZED), vm.now.phase)
        assertEquals("Поставь время автозапуска", vm.now.draft)
        assertEquals(1, voice.cancelled)
        assertFalse(vm.now.recording)
        assertTrue(effects.isEmpty())
        assertEquals(VoiceCoreSize.SMALL, vm.now.scene().core)

        vm.onSendClick()
        assertEquals(VoicePhase.Done("Поставь время автозапуска", spoken = false), vm.now.phase)
    }

    @Test
    fun `background without a recording changes nothing`() = test {
        val (vm, _) = viewModel()
        vm.onTextClick()
        vm.onDraftChange("Где")

        foreground.backgroundEntries.emit(Unit)

        assertEquals(VoicePhase.TextEntry(TextOrigin.MANUAL), vm.now.phase)
        assertEquals("Где", vm.now.draft)
    }

    @Test
    fun `background while connecting cancels the phrase`() = test {
        val (vm, _) = viewModel()
        vm.onMicClick()

        foreground.backgroundEntries.emit(Unit)
        advanceTimeBy(2.seconds)

        assertEquals(VoicePhase.Idle(IdleNotice.MINIMIZED), vm.now.phase)
        assertEquals(1, voice.cancelled)
    }

    @Test
    fun `feed button stops the recording and opens the feed`() = test {
        val (vm, effects) = viewModel()
        listening(vm)

        vm.onFeedClick()

        assertEquals(VoicePhase.Idle(), vm.now.phase)
        assertEquals(1, voice.cancelled)
        assertEquals(listOf<VoiceAssistantEffect>(VoiceAssistantEffect.OpenFeed), effects)
    }

    @Test
    fun `new recording after done starts a fresh phrase`() = test {
        val (vm, _) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Final("Покажи время", VoiceEndReason.SILENCE))
        runCurrent()

        vm.onMicClick()
        voice.emit(VoiceEvent.Listening)
        runCurrent()

        assertEquals(VoicePhase.Listening(), vm.now.phase)
        assertEquals(VoiceTranscript(), vm.now.transcript)
        assertEquals(0, vm.now.elapsedSeconds)
    }

    @Test
    fun `recording survives the screen without a subscriber`() = test {
        val vm = VoiceAssistantViewModel(
            voice,
            permissions,
            foreground,
            FakeAppLocaleStore(),
            feedback,
            feedbackSettings,
        )
            .also { viewModels += it }
        val subscriber = launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()
        vm.onMicClick()
        voice.emit(VoiceEvent.Listening)
        runCurrent()

        subscriber.cancel()
        advanceTimeBy(10.seconds)
        voice.emit(VoiceEvent.Final("Покажи время", VoiceEndReason.SILENCE))
        runCurrent()

        assertEquals(1, voice.requests.size)
        assertEquals(0, voice.cancelled)
    }

    @Test
    fun `done sooner than 400 ms is cancelled with a hint and sends nothing`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        advanceTimeBy(399.milliseconds)
        voice.emit(VoiceEvent.Level(0.9f))
        runCurrent()

        vm.onMicClick()

        assertEquals(VoicePhase.Idle(IdleNotice.TOO_SHORT), vm.now.phase)
        assertEquals(0, voice.stops)
        assertEquals(1, voice.cancelled)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `long done without voice is nothing heard without waiting for the server`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        advanceTimeBy(3.seconds)
        voice.emit(VoiceEvent.Level(0.29f))
        runCurrent()

        vm.onMicClick()

        assertEquals(VoicePhase.NothingHeard, vm.now.phase)
        assertEquals(0, voice.stops)
        assertEquals(1, voice.cancelled)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `quiet phrase with partial text is never discarded`() = test {
        val (vm, effects) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Level(0.05f))
        voice.emit(VoiceEvent.Partial("покажи", stableChars = 0))
        runCurrent()

        vm.onMicClick()

        assertEquals(VoicePhase.Processing, vm.now.phase)
        assertEquals(1, voice.stops)
        voice.emit(VoiceEvent.Final("Покажи", VoiceEndReason.CLIENT_STOP))
        runCurrent()
        assertEquals(listOf<VoiceAssistantEffect>(VoiceAssistantEffect.Search("Покажи")), effects)
    }

    @Test
    fun `quiet short phrase the server heard as speech is never discarded`() = test {
        val (vm, _) = viewModel()
        listening(vm)
        voice.emit(VoiceEvent.Speech(active = true))
        voice.emit(VoiceEvent.Speech(active = false))
        runCurrent()

        vm.onMicClick()

        assertEquals(VoicePhase.Processing, vm.now.phase)
        assertEquals(1, voice.stops)
    }

    @Test
    fun `loud long phrase without server text goes to the server`() = test {
        val (vm, _) = viewModel()
        listening(vm)
        advanceTimeBy(400.milliseconds)
        voice.emit(VoiceEvent.Level(0.3f))
        runCurrent()

        vm.onMicClick()

        assertEquals(VoicePhase.Processing, vm.now.phase)
        assertEquals(1, voice.stops)
    }

    @Test
    fun `holding the key records and releasing it is done`() = test {
        val (vm, effects) = viewModel()

        vm.onHoldStart()
        voice.emit(VoiceEvent.Listening)
        repeat(5) { vm.onHoldStart() }
        voice.emit(VoiceEvent.Partial("покажи время", stableChars = 6))
        runCurrent()
        assertEquals(1, voice.requests.size)
        assertEquals(VoicePhase.Listening(hearing = true), vm.now.phase)

        vm.onHoldEnd()
        assertEquals(VoicePhase.Processing, vm.now.phase)
        assertEquals(1, voice.stops)

        voice.emit(VoiceEvent.Final("Покажи время", VoiceEndReason.CLIENT_STOP))
        runCurrent()
        assertEquals(listOf<VoiceAssistantEffect>(VoiceAssistantEffect.Search("Покажи время")), effects)
    }

    @Test
    fun `short hold is cancelled with the hold hint`() = test {
        val (vm, effects) = viewModel()

        vm.onHoldStart()
        voice.emit(VoiceEvent.Listening)
        advanceTimeBy(200.milliseconds)
        vm.onHoldEnd()

        assertEquals(VoicePhase.Idle(IdleNotice.TOO_SHORT_HOLD), vm.now.phase)
        assertEquals(0, voice.stops)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `key released before the server listens is a short hold`() = test {
        val (vm, _) = viewModel()

        vm.onHoldStart()
        vm.onHoldEnd()

        assertEquals(VoicePhase.Idle(IdleNotice.TOO_SHORT_HOLD), vm.now.phase)
        assertEquals(1, voice.cancelled)
    }

    @Test
    fun `silent long hold is nothing heard`() = test {
        val (vm, _) = viewModel()

        vm.onHoldStart()
        voice.emit(VoiceEvent.Listening)
        advanceTimeBy(2.seconds)
        vm.onHoldEnd()

        assertEquals(VoicePhase.NothingHeard, vm.now.phase)
        assertEquals(0, voice.stops)
    }

    @Test
    fun `server ends the phrase while the key is held and the release does nothing`() = test {
        val (vm, effects) = viewModel()
        vm.onHoldStart()
        voice.emit(VoiceEvent.Listening)
        voice.emit(VoiceEvent.Final("Покажи время", VoiceEndReason.SILENCE))
        runCurrent()
        assertEquals(VoicePhase.Done("Покажи время", spoken = true), vm.now.phase)

        vm.onHoldStart()
        vm.onHoldEnd()

        assertEquals(VoicePhase.Done("Покажи время", spoken = true), vm.now.phase)
        assertEquals(1, voice.requests.size)
        assertEquals(0, voice.stops)
        assertEquals(1, effects.size)
    }

    @Test
    fun `releasing the key does not stop a phrase started by the mic button`() = test {
        val (vm, _) = viewModel()
        listening(vm)

        vm.onHoldStart()
        vm.onHoldEnd()

        assertEquals(VoicePhase.Listening(hearing = false), vm.now.phase)
        assertEquals(0, voice.stops)
    }

    @Test
    fun `hold without the permission asks for it and the release does not record`() = test {
        permissions.granted = false
        val (vm, _) = viewModel()

        vm.onHoldStart()
        vm.onHoldEnd()

        assertEquals(VoicePhase.Permission, vm.now.phase)
        assertTrue(voice.requests.isEmpty())
    }

    @Test
    fun `start cue plays before the microphone opens`() = test {
        val (vm, _) = viewModel()
        val requestsAtCue = mutableListOf<Int>()
        feedback.onPlay = { requestsAtCue += voice.requests.size }

        vm.onMicClick()

        assertEquals(listOf(VoiceFeedbackCue.RECORDING_STARTED), feedback.cues)
        assertEquals(listOf(0), requestsAtCue)
        assertEquals(1, voice.requests.size)
    }

    @Test
    fun `slow start cue holds the microphone back at most 400 ms`() = test {
        feedback.playTime = 5.seconds
        val (vm, _) = viewModel()

        vm.onMicClick()
        advanceTimeBy(399.milliseconds)
        assertTrue(voice.requests.isEmpty())
        advanceTimeBy(2.milliseconds)

        assertEquals(1, voice.requests.size)
        assertTrue(vm.now.recording)
    }

    @Test
    fun `done by the user ends the recording and the result is understood`() = test {
        val (vm, _) = viewModel()
        listening(vm)
        loudEnough()

        vm.onMicClick()
        assertEquals(listOf(VoiceFeedbackCue.RECORDING_STARTED, VoiceFeedbackCue.RECORDING_ENDED), feedback.cues)

        voice.emit(VoiceEvent.Final("Покажи время", VoiceEndReason.CLIENT_STOP))
        runCurrent()

        assertEquals(
            listOf(
                VoiceFeedbackCue.RECORDING_STARTED,
                VoiceFeedbackCue.RECORDING_ENDED,
                VoiceFeedbackCue.UNDERSTOOD,
            ),
            feedback.cues,
        )
    }

    @Test
    fun `server pause gives understood without the end cue`() = test {
        val (vm, _) = viewModel()
        listening(vm)

        voice.emit(VoiceEvent.Final("Где турботаймер", VoiceEndReason.SILENCE))
        runCurrent()

        assertEquals(listOf(VoiceFeedbackCue.RECORDING_STARTED, VoiceFeedbackCue.UNDERSTOOD), feedback.cues)
    }

    @Test
    fun `failures and the unavailable service play the error cue`() = test {
        listOf(
            VoiceFailure.NOT_RECOGNIZED,
            VoiceFailure.CONNECTION_LOST,
            VoiceFailure.OVERLOADED,
            VoiceFailure.UNAVAILABLE,
        )
            .forEach { failure ->
                voice.availability.value = Response.Success(VoiceAvailability.Available())
                feedback.played.clear()
                val (vm, _) = viewModel()
                vm.onMicClick()

                voice.fail(failure)
                runCurrent()

                assertEquals(
                    listOf(VoiceFeedbackCue.RECORDING_STARTED, VoiceFeedbackCue.ERROR),
                    feedback.cues,
                    "$failure",
                )
            }
    }

    @Test
    fun `failed stop plays only the error cue`() = test {
        val (vm, _) = viewModel()
        listening(vm)
        loudEnough()
        voice.stopResult = Response.Error(IllegalStateException("closed"))

        vm.onMicClick()

        assertEquals(listOf(VoiceFeedbackCue.RECORDING_STARTED, VoiceFeedbackCue.ERROR), feedback.cues)
    }

    @Test
    fun `cancel too short nothing heard and typed queries are silent`() = test {
        val (vm, _) = viewModel()
        listening(vm)
        vm.onCancelClick()

        listening(vm)
        advanceTimeBy(100.milliseconds)
        vm.onMicClick()
        assertEquals(VoicePhase.Idle(IdleNotice.TOO_SHORT), vm.now.phase)

        listening(vm)
        voice.emit(VoiceEvent.Final("", VoiceEndReason.NO_SPEECH))
        runCurrent()
        assertEquals(VoicePhase.NothingHeard, vm.now.phase)

        vm.onExampleClick("Покажи время")

        assertEquals(List(3) { VoiceFeedbackCue.RECORDING_STARTED }, feedback.cues)
    }

    @Test
    fun `sound and vibration switches are passed and both off play nothing`() = test {
        val (vm, _) = viewModel()
        feedbackSettings.setSound(false)
        vm.onMicClick()
        vm.onCancelClick()
        feedbackSettings.setSound(true)
        feedbackSettings.setVibration(false)
        vm.onMicClick()
        vm.onCancelClick()
        feedbackSettings.setSound(false)

        vm.onMicClick()

        assertEquals(
            listOf(
                FakeVoiceFeedback.Played(VoiceFeedbackCue.RECORDING_STARTED, sound = false, vibration = true),
                FakeVoiceFeedback.Played(VoiceFeedbackCue.RECORDING_STARTED, sound = true, vibration = false),
            ),
            feedback.played,
        )
        assertEquals(3, voice.requests.size)
    }
}
