package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason

enum class VoiceTone { IDLE, CONNECT, LISTEN, THINK, DONE, WARNING, OFF, ERROR }

enum class VoiceTag {
    READY,
    UNAVAILABLE,
    MIC_ACCESS,
    MIC_BLOCKED,
    CONNECTING,
    LISTENING,
    HEARING,
    DICTATING,
    PROCESSING,
    DONE,
    NO_SPEECH,
    LENGTH_LIMIT,
    ERROR,
    TEXT,
    RECORDING_STOPPED,
    EDITING,
}

enum class VoiceCoreSize { BIG, SMALL, MINI }

enum class VoiceCoreMode { IDLE, ACTIVE, BUSY, CONNECT, DEAD }

enum class VoiceTitle { ASK, WAIT, SPEAK }

enum class VoiceMicKind { IDLE, LISTEN, BUSY, CONNECT, OFF }

enum class VoiceDockSide { TEXT, CANCEL }

enum class VoiceHint {
    TAP_AND_SPEAK,
    TAP_FOR_REASON,
    DONE_OR_CANCEL,
    PROCESSING,
    TYPED_KEPT,
    BACK_TO_VOICE,
    MOVED,
    FIX,
}

/** [mic] `null` — вместо дока поле текста с клавиатурой. */
@Immutable
data class VoiceScene(
    val tone: VoiceTone,
    val tag: VoiceTag,
    val core: VoiceCoreSize,
    val coreMode: VoiceCoreMode,
    val title: VoiceTitle? = null,
    val wave: Boolean = false,
    val mic: VoiceMicKind? = VoiceMicKind.IDLE,
    val left: VoiceDockSide? = VoiceDockSide.TEXT,
    val right: VoiceDockSide? = null,
    val hint: VoiceHint? = null,
)

internal fun VoiceAssistantState.scene(): VoiceScene {
    val scene = when (val current = phase) {
        is VoicePhase.Idle -> idleScene(current.notice)

        VoicePhase.Permission ->
            VoiceScene(VoiceTone.IDLE, VoiceTag.MIC_ACCESS, VoiceCoreSize.SMALL, VoiceCoreMode.IDLE)

        VoicePhase.PermissionDenied -> VoiceScene(
            tone = VoiceTone.ERROR,
            tag = VoiceTag.MIC_BLOCKED,
            core = VoiceCoreSize.SMALL,
            coreMode = VoiceCoreMode.DEAD,
            mic = VoiceMicKind.OFF,
        )

        is VoicePhase.Connecting -> VoiceScene(
            tone = VoiceTone.CONNECT,
            tag = VoiceTag.CONNECTING,
            core = VoiceCoreSize.BIG,
            coreMode = VoiceCoreMode.CONNECT,
            title = VoiceTitle.WAIT,
            mic = VoiceMicKind.CONNECT,
            left = VoiceDockSide.CANCEL,
        )

        is VoicePhase.Listening -> listeningScene(current)

        VoicePhase.Processing -> VoiceScene(
            tone = VoiceTone.THINK,
            tag = VoiceTag.PROCESSING,
            core = VoiceCoreSize.BIG,
            coreMode = VoiceCoreMode.BUSY,
            mic = VoiceMicKind.BUSY,
            left = VoiceDockSide.CANCEL,
            hint = VoiceHint.PROCESSING,
        )

        is VoicePhase.Done -> resting(VoiceTone.DONE, VoiceTag.DONE)

        VoicePhase.NothingHeard -> resting(VoiceTone.OFF, VoiceTag.NO_SPEECH)

        VoicePhase.LimitReached -> resting(VoiceTone.WARNING, VoiceTag.LENGTH_LIMIT)

        is VoicePhase.Failed -> resting(current.error.tone(), VoiceTag.ERROR)

        is VoicePhase.TextEntry -> textScene(current.origin)
    }
    return scene.withUnavailable(unavailable)
}

private fun VoiceAssistantState.idleScene(notice: IdleNotice?): VoiceScene = when {
    unavailable != null -> VoiceScene(
        tone = VoiceTone.OFF,
        tag = if (unavailable == VoiceUnavailableReason.NO_NETWORK) VoiceTag.UNAVAILABLE else VoiceTag.ERROR,
        core = VoiceCoreSize.SMALL,
        coreMode = VoiceCoreMode.DEAD,
        mic = VoiceMicKind.OFF,
        hint = VoiceHint.TAP_FOR_REASON.takeIf { unavailable == VoiceUnavailableReason.NO_NETWORK },
    )

    notice == IdleNotice.MINIMIZED -> resting(VoiceTone.IDLE, VoiceTag.READY)

    else -> VoiceScene(
        tone = VoiceTone.IDLE,
        tag = VoiceTag.READY,
        core = VoiceCoreSize.BIG,
        coreMode = VoiceCoreMode.IDLE,
        title = VoiceTitle.ASK,
        hint = VoiceHint.TAP_AND_SPEAK,
    )
}

private fun VoiceAssistantState.listeningScene(phase: VoicePhase.Listening): VoiceScene {
    val dictating = transcript.prefix.isNotBlank()
    val live = dictating || phase.hearing
    return VoiceScene(
        tone = VoiceTone.LISTEN,
        tag = when {
            dictating -> VoiceTag.DICTATING
            phase.hearing -> VoiceTag.HEARING
            else -> VoiceTag.LISTENING
        },
        core = VoiceCoreSize.BIG,
        coreMode = VoiceCoreMode.ACTIVE,
        title = VoiceTitle.SPEAK.takeUnless { live },
        wave = live,
        mic = VoiceMicKind.LISTEN,
        left = VoiceDockSide.CANCEL,
        right = VoiceDockSide.TEXT,
        hint = if (dictating) VoiceHint.TYPED_KEPT else VoiceHint.DONE_OR_CANCEL,
    )
}

private fun resting(tone: VoiceTone, tag: VoiceTag): VoiceScene = VoiceScene(
    tone = tone,
    tag = tag,
    core = VoiceCoreSize.SMALL,
    coreMode = VoiceCoreMode.IDLE,
    hint = VoiceHint.TAP_AND_SPEAK,
)

private fun VoiceAssistantState.textScene(origin: TextOrigin): VoiceScene = VoiceScene(
    tone = if (origin == TextOrigin.EDIT) VoiceTone.DONE else VoiceTone.IDLE,
    tag = when (origin) {
        TextOrigin.MANUAL -> VoiceTag.TEXT
        TextOrigin.RECORDING -> VoiceTag.RECORDING_STOPPED
        TextOrigin.EDIT -> VoiceTag.EDITING
    },
    core = VoiceCoreSize.MINI,
    coreMode = VoiceCoreMode.IDLE,
    mic = null,
    left = null,
    hint = when (origin) {
        TextOrigin.MANUAL -> VoiceHint.BACK_TO_VOICE.takeIf { draft.isEmpty() }
        TextOrigin.RECORDING -> VoiceHint.MOVED
        TextOrigin.EDIT -> VoiceHint.FIX
    },
)

private fun VoiceError.tone(): VoiceTone = when (this) {
    is VoiceError.Overloaded, VoiceError.NotRecognized, VoiceError.MicrophoneBusy -> VoiceTone.WARNING
    VoiceError.ConnectionLost, VoiceError.Timeout, VoiceError.Other -> VoiceTone.ERROR
}

/** Голос недоступен: в покое микрофон выключен и по нажатию объясняет причину; запись и текстовый режим не трогает. */
private fun VoiceScene.withUnavailable(reason: VoiceUnavailableReason?): VoiceScene =
    if (reason != null && mic == VoiceMicKind.IDLE) {
        copy(mic = VoiceMicKind.OFF, hint = VoiceHint.TAP_FOR_REASON)
    } else {
        this
    }
