package ru.alarmtrade.specmp.assistant

import kotlin.math.log10
import kotlin.time.Duration.Companion.milliseconds
import ru.alarmtrade.specialist.voice.VoiceAvailability as SdkVoiceAvailability
import ru.alarmtrade.specialist.voice.VoiceEndReason as SdkVoiceEndReason
import ru.alarmtrade.specialist.voice.VoiceError as SdkVoiceError
import ru.alarmtrade.specialist.voice.VoiceEvent as SdkVoiceEvent
import ru.alarmtrade.specialist.voice.VoiceLimits as SdkVoiceLimits
import ru.alarmtrade.specialist.voice.VoiceStatus
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.AssistantVoiceException
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEndReason
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceLimits
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason

/** `null` — сервер ещё не опрошен: экран остаётся при своём начальном состоянии. */
internal fun SdkVoiceAvailability.toAssistantAvailability(): VoiceAvailability? = when (status) {
    VoiceStatus.Unknown -> null

    VoiceStatus.Ok, VoiceStatus.Degraded -> VoiceAvailability.Available(limits?.toAssistantLimits() ?: VoiceLimits())

    VoiceStatus.Unavailable -> VoiceAvailability.Unavailable(
        reason = when (error) {
            SdkVoiceError.NoNetwork -> VoiceUnavailableReason.NO_NETWORK
            else -> VoiceUnavailableReason.SERVICE_DOWN
        },
        retryAfter = (error as? SdkVoiceError.Unavailable)?.retryAfterMs?.milliseconds,
    )
}

private fun SdkVoiceLimits.toAssistantLimits(): VoiceLimits = VoiceLimits(
    maxUtterance = maxUtteranceMs.milliseconds,
    silenceEnd = silenceEndMs.milliseconds,
    noSpeech = noSpeechMs.milliseconds,
)

private const val LEVEL_FLOOR_DB = -50f
private const val LEVEL_CEILING_DB = -20f
private const val DB_PER_DECADE = 20f

/**
 * SDK отдаёт сырой RMS (речь ≈ 0,02–0,1). В порт идёт шкала 0..1 по децибелам: `LEVEL_FLOOR_DB` (шум комнаты) и
 * тише — 0, `LEVEL_CEILING_DB` (громкая речь) и громче — 1.
 */
internal fun normalizedVoiceLevel(rms: Float): Float {
    if (rms <= 0f) return 0f
    val db = DB_PER_DECADE * log10(rms)
    return ((db - LEVEL_FLOOR_DB) / (LEVEL_CEILING_DB - LEVEL_FLOOR_DB)).coerceIn(0f, 1f)
}

internal fun SdkVoiceEvent.toAssistantResponse(): Response<VoiceEvent> = when (this) {
    is SdkVoiceEvent.Partial -> Response.Success(VoiceEvent.Partial(text, stableChars))
    is SdkVoiceEvent.InputLevel -> Response.Success(VoiceEvent.Level(normalizedVoiceLevel(level)))
    is SdkVoiceEvent.Final -> Response.Success(VoiceEvent.Final(text, endReason.toAssistantEndReason()))
    is SdkVoiceEvent.Error -> Response.Error(error.toAssistantException())
}

/** `Semantic` и `Unknown` для экрана — обычный конец фразы: текст уходит в поиск. */
internal fun SdkVoiceEndReason.toAssistantEndReason(): VoiceEndReason = when (this) {
    SdkVoiceEndReason.ClientStop -> VoiceEndReason.CLIENT_STOP
    SdkVoiceEndReason.Silence, SdkVoiceEndReason.Semantic, SdkVoiceEndReason.Unknown -> VoiceEndReason.SILENCE
    SdkVoiceEndReason.NoSpeech -> VoiceEndReason.NO_SPEECH
    SdkVoiceEndReason.MaxDuration -> VoiceEndReason.MAX_DURATION
    SdkVoiceEndReason.ServerShutdown -> VoiceEndReason.SERVER_SHUTDOWN
}

internal fun SdkVoiceError.toAssistantException(): AssistantVoiceException = when (this) {
    is SdkVoiceError.Overloaded -> AssistantVoiceException(VoiceFailure.OVERLOADED, retryAfterMs.milliseconds)

    is SdkVoiceError.Unavailable -> AssistantVoiceException(VoiceFailure.UNAVAILABLE, retryAfterMs?.milliseconds)

    SdkVoiceError.NoNetwork -> AssistantVoiceException(VoiceFailure.CONNECTION_LOST)

    is SdkVoiceError.Timeout -> AssistantVoiceException(VoiceFailure.TIMEOUT)

    is SdkVoiceError.AsrFailed -> AssistantVoiceException(VoiceFailure.NOT_RECOGNIZED)

    SdkVoiceError.MicBusy -> AssistantVoiceException(VoiceFailure.MICROPHONE_BUSY)

    is SdkVoiceError.Unauthorized,
    is SdkVoiceError.BadRequest,
    is SdkVoiceError.TooLarge,
    is SdkVoiceError.Busy,
    is SdkVoiceError.Internal,
    SdkVoiceError.NoPermission,
    -> AssistantVoiceException(VoiceFailure.OTHER)
}
