package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice

import kotlin.math.abs
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent

private const val LEVEL_STEP = 0.04f

internal fun VoiceAssistantState.recordingStarted(): VoiceAssistantState = copy(
    starting = true,
    elapsedSeconds = 0,
    level = 0f,
    transcript = VoiceTranscript(prefix = transcript.prefix),
    guard = guard.copy(longEnough = false, peakLevel = 0f, speech = false),
)

internal fun VoiceAssistantState.connectingShown(): VoiceAssistantState =
    if (starting) copy(starting = false, phase = VoicePhase.Connecting()) else this

internal fun VoiceAssistantState.connectingHoldEnded(): VoiceAssistantState {
    val connecting = phase as? VoicePhase.Connecting ?: return this
    return if (connecting.ready) copy(phase = listening()) else copy(phase = connecting.copy(held = false))
}

internal fun VoiceAssistantState.listeningReady(): VoiceAssistantState {
    val connecting = phase as? VoicePhase.Connecting
    return when {
        starting -> copy(starting = false, phase = listening())
        connecting == null -> this
        connecting.held -> copy(phase = connecting.copy(ready = true))
        else -> copy(phase = listening())
    }
}

private fun VoiceAssistantState.listening(): VoicePhase.Listening =
    VoicePhase.Listening(hearing = transcript.spoken.isNotBlank())

internal fun VoiceAssistantState.speechStarted(): VoiceAssistantState =
    if (phase is VoicePhase.Listening) copy(phase = VoicePhase.Listening(hearing = true)) else this

internal fun VoiceAssistantState.speechReported(): VoiceAssistantState =
    copy(guard = guard.copy(speech = true)).speechStarted()

/** Запись закончилась, текст ещё дорабатывается: микрофон уже не слушает. */
internal fun VoiceAssistantState.processingStarted(): VoiceAssistantState =
    if (phase is VoicePhase.Listening || phase is VoicePhase.Connecting || starting) {
        copy(starting = false, phase = VoicePhase.Processing, level = 0f)
    } else {
        this
    }

internal fun VoiceAssistantState.withPartial(event: VoiceEvent.Partial): VoiceAssistantState {
    if (!recording) return this
    val stable = event.stableChars.coerceIn(0, event.text.length)
    val updated = copy(transcript = transcript.copy(stable = event.text.take(stable), tail = event.text.drop(stable)))
    return if (event.text.isNotBlank()) updated.speechStarted() else updated
}

internal fun VoiceAssistantState.withLevel(value: Float): VoiceAssistantState {
    val next = value.coerceIn(0f, 1f)
    val peaked = if (next > guard.peakLevel) copy(guard = guard.copy(peakLevel = next)) else this
    return if (abs(next - level) < LEVEL_STEP) peaked else peaked.copy(level = next)
}

internal fun VoiceAssistantState.recordingEnded(phase: VoicePhase): VoiceAssistantState =
    copy(starting = false, level = 0f, phase = phase)

/** Запись прервана без результата: набранное начало фразы возвращается в поле, иначе — покой с [notice]. */
internal fun VoiceAssistantState.rested(notice: IdleNotice?): VoiceAssistantState = if (transcript.prefix.isBlank()) {
    recordingEnded(VoicePhase.Idle(notice)).copy(transcript = VoiceTranscript())
} else {
    recordingEnded(VoicePhase.TextEntry(TextOrigin.MANUAL))
        .copy(draft = transcript.prefix, transcript = VoiceTranscript())
}

internal fun VoiceAssistantState.minimized(): VoiceAssistantState =
    recordingEnded(VoicePhase.Idle(IdleNotice.MINIMIZED))
        .copy(draft = transcript.full.ifBlank { draft }, transcript = VoiceTranscript())

internal fun VoiceAssistantState.toText(): VoiceAssistantState {
    val kept = phase is VoicePhase.Failed || phase == VoicePhase.NothingHeard || phase == VoicePhase.LimitReached
    val moved = recording && transcript.spoken.isNotBlank()
    val text = when {
        recording -> transcript.full
        kept -> draft.ifBlank { transcript.full }
        else -> draft
    }
    val origin = if (moved) TextOrigin.RECORDING else TextOrigin.MANUAL
    return recordingEnded(VoicePhase.TextEntry(origin)).copy(draft = text, transcript = VoiceTranscript())
}

internal fun VoiceAssistantState.toEdit(): VoiceAssistantState = when (val current = phase) {
    is VoicePhase.Done ->
        copy(phase = VoicePhase.TextEntry(TextOrigin.EDIT, current.verbatim), draft = current.text)

    VoicePhase.LimitReached ->
        copy(phase = VoicePhase.TextEntry(TextOrigin.EDIT), draft = transcript.full, transcript = VoiceTranscript())

    else -> this
}

internal fun VoiceAssistantState.done(text: String, spoken: Boolean, verbatim: String? = null): VoiceAssistantState =
    recordingEnded(VoicePhase.Done(text, spoken, verbatim?.takeIf { it != text }))
        .copy(draft = "", transcript = VoiceTranscript())

internal fun VoiceAssistantState.overloadTick(): VoiceAssistantState {
    val overloaded = (phase as? VoicePhase.Failed)?.error as? VoiceError.Overloaded ?: return this
    return copy(phase = VoicePhase.Failed(VoiceError.Overloaded((overloaded.secondsLeft - 1).coerceAtLeast(0))))
}
