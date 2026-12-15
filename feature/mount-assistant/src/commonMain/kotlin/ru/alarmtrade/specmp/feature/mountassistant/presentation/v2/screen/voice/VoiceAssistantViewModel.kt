package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.onError
import ru.alarmtrade.specmp.core.lifecycle.AppForegroundProvider
import ru.alarmtrade.specmp.core.localization.AppLocaleStore
import ru.alarmtrade.specmp.core.permissions.PermissionResult
import ru.alarmtrade.specmp.core.permissions.PermissionsProvider
import ru.alarmtrade.specmp.core.speech.VoiceFeedback
import ru.alarmtrade.specmp.core.speech.VoiceFeedbackCue
import ru.alarmtrade.specmp.core.speech.VoiceFeedbackSettings
import ru.alarmtrade.specmp.core.ui.viewmodel.BaseViewModel
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.AssistantVoiceException
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEndReason
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceRequest
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.repository.AssistantVoiceRepository

/** Голосовой ввод ассистента: готовый текст уходит в поиск ассистента эффектом, сама VM поиска не знает. */
class VoiceAssistantViewModel(
    private val voice: AssistantVoiceRepository,
    private val permissions: PermissionsProvider,
    private val foreground: AppForegroundProvider,
    private val localeStore: AppLocaleStore,
    private val feedback: VoiceFeedback,
    private val feedbackSettings: VoiceFeedbackSettings,
) : BaseViewModel<VoiceAssistantState, VoiceAssistantEffect>(VoiceAssistantState()) {

    @OptIn(ExperimentalUuidApi::class)
    private val conversationId = Uuid.random().toString()

    override suspend fun IntentScope.onStart() {
        voice.availability().collectIntoState(
            onError = { copy(availability = VoiceAvailability.Unavailable(VoiceUnavailableReason.SERVICE_DOWN)) },
        ) { availability -> copy(availability = availability) }
        intent { foreground.backgroundEntries.collect { onBackground() } }
        intent { foreground.foregroundReturns.collect { onForeground() } }
        intent { recheckWhileDown() }
        refreshAvailability()
    }

    fun onMicClick() {
        intent { micPressed(held = false) }
    }

    /** Клавиша «говорю» нажата: автоповтор нажатия, пока её держат, не считается. */
    fun onHoldStart() {
        intent {
            if (currentState.guard.keyHeld) return@intent
            reduce { copy(guard = guard.copy(keyHeld = true)) }
            micPressed(held = true)
        }
    }

    /** Клавишу отпустили: «Готово» — только для фразы, начатой удержанием и ещё не законченной. */
    fun onHoldEnd() {
        intent {
            reduce { copy(guard = guard.copy(keyHeld = false)) }
            val state = currentState
            if (state.guard.heldPhrase && state.recording && state.phase != VoicePhase.Processing) finishSpeaking()
        }
    }

    private suspend fun micPressed(held: Boolean) = subIntent {
        val state = currentState
        when {
            state.starting || state.micBlocked -> Unit

            state.unavailable != null -> reduce { if (recording) this else copy(phase = VoicePhase.Idle()) }

            state.phase is VoicePhase.Listening -> if (!held) finishSpeaking()

            state.phase is VoicePhase.TextEntry -> start(state.draft.trim(), held)

            state.phase is VoicePhase.Connecting || state.phase == VoicePhase.Processing ||
                state.phase == VoicePhase.Permission || state.phase == VoicePhase.PermissionDenied -> Unit

            else -> start(prefix = "", held = held)
        }
    }

    fun onRetryClick() {
        intent {
            val state = currentState
            if (state.recording || state.micBlocked || state.unavailable != null) return@intent
            start(state.transcript.prefix)
        }
    }

    fun onAddMoreClick() {
        intent {
            val state = currentState
            if (state.phase != VoicePhase.LimitReached || state.unavailable != null) return@intent
            start(state.transcript.full)
        }
    }

    fun onCancelClick() {
        intent {
            if (!currentState.recording) return@intent
            cancelSession()
            reduce { rested(IdleNotice.CANCELLED) }
        }
    }

    fun onTextClick() {
        intent {
            if (currentState.recording) cancelSession()
            reduce { toText() }
        }
    }

    fun onEditClick() {
        intent {
            if (currentState.phase !is VoicePhase.Done && currentState.phase != VoicePhase.LimitReached) return@intent
            reduce { toEdit() }
        }
    }

    fun onDraftChange(text: String) {
        intent { reduce { copy(draft = text) } }
    }

    fun onSendClick() {
        intent { if (!currentState.recording) submit(currentState.draft, spoken = false) }
    }

    fun onExampleClick(text: String) {
        intent { if (!currentState.recording) submit(text, spoken = false) }
    }

    fun onSendRecognizedClick() {
        intent { if (!currentState.recording) submit(currentState.transcript.full, spoken = true) }
    }

    fun onPermissionContinue() {
        intent {
            if (currentState.phase != VoicePhase.Permission) return@intent
            launchReplacing(SESSION) {
                when (permissions.requestMicrophonePermission()) {
                    PermissionResult.Granted -> record()
                    is PermissionResult.Denied -> reduce { copy(phase = VoicePhase.PermissionDenied) }
                }
            }
        }
    }

    fun onPermissionDismiss() {
        intent { reduce { if (phase == VoicePhase.Permission) rested(notice = null) else this } }
    }

    fun onOpenSettingsClick() {
        intent { permissions.openAppSettings() }
    }

    fun onFeedClick() {
        intent {
            if (currentState.recording) {
                cancelSession()
                reduce { rested(notice = null) }
            }
            postSideEffect(VoiceAssistantEffect.OpenFeed)
        }
    }

    private fun start(prefix: String, held: Boolean = false) {
        launchReplacing(SESSION) {
            reduce {
                copy(
                    transcript = VoiceTranscript(prefix = prefix),
                    draft = if (prefix.isEmpty()) draft else "",
                    guard = guard.copy(heldPhrase = held),
                )
            }
            when {
                !permissions.isMicrophonePermissionGranted() ->
                    reduce { copy(phase = VoicePhase.Permission, guard = guard.copy(heldPhrase = false)) }

                held && !currentState.guard.keyHeld -> reduce { rested(IdleNotice.TOO_SHORT_HOLD) }

                else -> record()
            }
        }
    }

    private suspend fun record() = subIntent {
        reduce { recordingStarted() }
        launchReplacing(CONNECT) {
            delay(CONNECT_SHOW_AFTER)
            reduce { connectingShown() }
            delay(CONNECT_MIN_SHOWN)
            reduce { connectingHoldEnded() }
        }
        launchReplacing(TICK) {
            while (currentCoroutineContext().isActive && currentState.recording) {
                delay(1.seconds)
                reduce { if (phase is VoicePhase.Listening) copy(elapsedSeconds = elapsedSeconds + 1) else this }
            }
        }
        // Тон начала доигрывает до включения микрофона: иначе его услышат сервер и проверка пика уровня.
        withTimeoutOrNull(START_CUE_LIMIT) { play(VoiceFeedbackCue.RECORDING_STARTED) }
        voice.recognize(VoiceRequest(localeStore.current().languageTag, conversationId))
            .takeWhile { currentState.recording }
            .collect { response ->
                when (response) {
                    is Response.Success -> onEvent(response.value)
                    is Response.Error -> onFailure(response.exception)
                }
            }
        if (currentState.recording) fail(VoiceError.Other)
    }

    private suspend fun onEvent(event: VoiceEvent) = subIntent {
        when (event) {
            VoiceEvent.Listening -> {
                launchReplacing(MIN_PHRASE) {
                    delay(MIN_PHRASE_TIME)
                    reduce { copy(guard = guard.copy(longEnough = true)) }
                }
                reduce { listeningReady() }
            }

            is VoiceEvent.Speech -> if (event.active) reduce { speechReported() }

            is VoiceEvent.Partial -> reduce { withPartial(event) }

            is VoiceEvent.Level -> reduce { withLevel(event.value) }

            VoiceEvent.Processing -> reduce { processingStarted() }

            is VoiceEvent.Final -> onFinal(event)
        }
    }

    private suspend fun onFinal(event: VoiceEvent.Final) = subIntent {
        stopTimers()
        val prefix = currentState.transcript.prefix
        reduce { copy(transcript = VoiceTranscript(prefix = transcript.prefix, stable = event.text.trim())) }
        when {
            event.endReason == VoiceEndReason.NO_SPEECH || event.text.isBlank() ->
                reduce { recordingEnded(VoicePhase.NothingHeard) }

            event.endReason == VoiceEndReason.MAX_DURATION -> reduce { recordingEnded(VoicePhase.LimitReached) }

            else -> {
                val query = joinWords(prefix, event.cleaned.ifBlank { event.text })
                submit(query, spoken = true, verbatim = joinWords(prefix, event.text))
                playLater(VoiceFeedbackCue.UNDERSTOOD)
            }
        }
    }

    private suspend fun onFailure(exception: Throwable) = subIntent {
        val failure = exception as? AssistantVoiceException
        when (failure?.failure) {
            VoiceFailure.OVERLOADED -> overloaded(failure.retryAfter ?: OVERLOAD_PAUSE)

            VoiceFailure.UNAVAILABLE -> {
                stopTimers()
                playLater(VoiceFeedbackCue.ERROR)
                reduce {
                    recordingEnded(VoicePhase.Idle())
                        .copy(
                            sessionDown = true,
                            draft = transcript.full.ifBlank {
                                draft
                            },
                            transcript = VoiceTranscript(),
                        )
                }
            }

            VoiceFailure.CONNECTION_LOST -> fail(VoiceError.ConnectionLost)

            VoiceFailure.TIMEOUT -> fail(VoiceError.Timeout)

            VoiceFailure.NOT_RECOGNIZED -> fail(VoiceError.NotRecognized)

            VoiceFailure.MICROPHONE_BUSY -> fail(VoiceError.MicrophoneBusy)

            VoiceFailure.OTHER, null -> fail(VoiceError.Other)
        }
    }

    private suspend fun overloaded(pause: Duration) = subIntent {
        val seconds = ((pause.inWholeMilliseconds + MILLIS_IN_SECOND - 1) / MILLIS_IN_SECOND).toInt()
        fail(VoiceError.Overloaded(seconds))
        launchReplacing(COUNTDOWN) {
            while (currentCoroutineContext().isActive && currentState.micBlocked) {
                delay(1.seconds)
                reduce { overloadTick() }
            }
        }
    }

    private suspend fun fail(error: VoiceError) = subIntent {
        stopTimers()
        playLater(VoiceFeedbackCue.ERROR)
        reduce { recordingEnded(VoicePhase.Failed(error)) }
    }

    /**
     * «Готово» от человека. Случайное нажатие отсекается на месте: слишком коротко — подсказка, дольше, но без
     * звука — «Ничего не услышал». Если сервер уже слышал речь или прислал текст, фраза не выбрасывается никогда.
     */
    private suspend fun finishSpeaking() = subIntent {
        val guard = currentState.guard
        val heard = guard.speech || currentState.transcript.spoken.isNotBlank()
        when {
            heard -> stopAndWait()

            !guard.longEnough -> {
                cancelSession()
                reduce { rested(if (guard.heldPhrase) IdleNotice.TOO_SHORT_HOLD else IdleNotice.TOO_SHORT) }
            }

            guard.peakLevel < SILENT_PEAK_LEVEL -> {
                cancelSession()
                reduce { recordingEnded(VoicePhase.NothingHeard) }
            }

            else -> stopAndWait()
        }
    }

    private suspend fun stopAndWait() = subIntent {
        reduce { processingStarted() }
        val stopped = voice.stop()
        if (stopped is Response.Error && currentState.recording) {
            cancelSession()
            fail(VoiceError.Other)
        } else if (stopped is Response.Success) {
            playLater(VoiceFeedbackCue.RECORDING_ENDED)
        }
    }

    /** Сигнал по переключателям настроек; оба выключены — платформу не трогаем. */
    private suspend fun play(cue: VoiceFeedbackCue) {
        val sound = feedbackSettings.sound.value
        val vibration = feedbackSettings.vibration.value
        if (sound || vibration) feedback.play(cue, sound, vibration)
    }

    private fun playLater(cue: VoiceFeedbackCue) {
        launchReplacing(CUE) { play(cue) }
    }

    private suspend fun submit(text: String, spoken: Boolean, verbatim: String? = null) = subIntent {
        val query = text.trim()
        if (query.isEmpty()) return@subIntent
        reduce { done(query, spoken, verbatim) }
        postSideEffect(VoiceAssistantEffect.Search(query))
    }

    private suspend fun onBackground() = subIntent {
        if (!currentState.recording) return@subIntent
        cancelSession()
        reduce { minimized() }
    }

    private suspend fun onForeground() = subIntent {
        if (currentState.phase != VoicePhase.PermissionDenied) return@subIntent
        if (permissions.isMicrophonePermissionGranted()) {
            reduce { if (phase == VoicePhase.PermissionDenied) copy(phase = VoicePhase.Idle()) else this }
        }
    }

    private suspend fun recheckWhileDown() = subIntent {
        select { serviceDown }.collectLatest { down ->
            if (!down) {
                reduce { copy(recheckStep = 0, nextCheckSeconds = null) }
                return@collectLatest
            }
            while (currentCoroutineContext().isActive) {
                val pause = currentState.recheckPause()
                reduce { copy(nextCheckSeconds = pause.inWholeSeconds.toInt()) }
                delay(pause)
                refreshAvailability()
                reduce { copy(recheckStep = recheckStep + 1, sessionDown = false) }
            }
        }
    }

    private suspend fun refreshAvailability() {
        voice.refreshAvailability().onError { logger.w(it) { "Voice availability refresh failed" } }
    }

    private fun VoiceAssistantState.recheckPause(): Duration =
        (availability as? VoiceAvailability.Unavailable)?.retryAfter
            ?: RECHECK_PAUSES[recheckStep.coerceAtMost(RECHECK_PAUSES.lastIndex)]

    private fun cancelSession() {
        cancelLaunched(SESSION)
        stopTimers()
    }

    private fun stopTimers() {
        cancelLaunched(CONNECT)
        cancelLaunched(TICK)
        cancelLaunched(MIN_PHRASE)
    }

    private companion object {
        const val SESSION = "session"
        const val CONNECT = "connect"
        const val TICK = "tick"
        const val COUNTDOWN = "countdown"
        const val MIN_PHRASE = "minPhrase"
        const val CUE = "cue"

        /** Тон начала (120 мс) с запасом на открытие вывода: дольше микрофон не ждёт. */
        val START_CUE_LIMIT = 400.milliseconds

        /** «Готово» раньше этого срока от начала слушания — случайное нажатие. */
        val MIN_PHRASE_TIME = 400.milliseconds

        /** Пик уровня (шкала 0..1 порта) за фразу ниже этого — голоса не было. */
        const val SILENT_PEAK_LEVEL = 0.3f
        const val MILLIS_IN_SECOND = 1000L
        val CONNECT_SHOW_AFTER = 300.milliseconds
        val CONNECT_MIN_SHOWN = 400.milliseconds
        val OVERLOAD_PAUSE = 3.seconds
        val RECHECK_PAUSES = listOf(5.seconds, 15.seconds, 60.seconds)
    }
}
