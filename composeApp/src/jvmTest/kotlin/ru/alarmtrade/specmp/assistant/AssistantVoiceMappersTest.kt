package ru.alarmtrade.specmp.assistant

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds
import ru.alarmtrade.specialist.voice.VoiceAvailability as SdkVoiceAvailability
import ru.alarmtrade.specialist.voice.VoiceEndReason as SdkVoiceEndReason
import ru.alarmtrade.specialist.voice.VoiceError as SdkVoiceError
import ru.alarmtrade.specialist.voice.VoiceEvent as SdkVoiceEvent
import ru.alarmtrade.specialist.voice.VoiceLimits as SdkVoiceLimits
import ru.alarmtrade.specialist.voice.VoiceStatus
import ru.alarmtrade.specialist.voice.VoiceTimeoutStage
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.AssistantVoiceException
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEndReason
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceEvent
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceFailure
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceLimits
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason

private const val LEVEL_TOLERANCE = 0.005f

class AssistantVoiceMappersTest {

    @Test
    fun unknownAvailabilityIsNotReported() {
        assertEquals(null, SdkVoiceAvailability().toAssistantAvailability())
    }

    @Test
    fun okAndDegradedAreAvailableWithServerLimits() {
        val limits = SdkVoiceLimits(maxUtteranceMs = 30_000, silenceEndMs = 3_000, noSpeechMs = 4_000)
        val expected = VoiceAvailability.Available(VoiceLimits(30.seconds, 3.seconds, 4.seconds))

        assertEquals(expected, SdkVoiceAvailability(VoiceStatus.Ok, limits = limits).toAssistantAvailability())
        assertEquals(expected, SdkVoiceAvailability(VoiceStatus.Degraded, limits = limits).toAssistantAvailability())
        assertEquals(VoiceAvailability.Available(), SdkVoiceAvailability(VoiceStatus.Ok).toAssistantAvailability())
    }

    @Test
    fun unavailableKeepsReasonAndServerPause() {
        assertEquals(
            VoiceAvailability.Unavailable(VoiceUnavailableReason.NO_NETWORK),
            SdkVoiceAvailability(VoiceStatus.Unavailable, error = SdkVoiceError.NoNetwork).toAssistantAvailability(),
        )
        assertEquals(
            VoiceAvailability.Unavailable(VoiceUnavailableReason.SERVICE_DOWN, 20.seconds),
            SdkVoiceAvailability(VoiceStatus.Unavailable, error = SdkVoiceError.Unavailable(20_000))
                .toAssistantAvailability(),
        )
        assertEquals(
            VoiceAvailability.Unavailable(VoiceUnavailableReason.SERVICE_DOWN),
            SdkVoiceAvailability(VoiceStatus.Unavailable).toAssistantAvailability(),
        )
    }

    @Test
    fun eventsKeepTextLevelAndEndReason() {
        assertEquals(
            Response.Success(VoiceEvent.Partial("покажи время", 6)),
            SdkVoiceEvent.Partial(revision = 2, text = "покажи время", stableChars = 6).toAssistantResponse(),
        )
        assertEquals(Response.Success(VoiceEvent.Level(1f)), SdkVoiceEvent.InputLevel(0.5f).toAssistantResponse())
        assertEquals(
            Response.Success(VoiceEvent.Final("Покажи время.", VoiceEndReason.MAX_DURATION)),
            SdkVoiceEvent.Final("Покажи время.", SdkVoiceEndReason.MaxDuration).toAssistantResponse(),
        )
    }

    @Test
    fun levelIsDecibelScaleBetweenRoomNoiseAndLoudSpeech() {
        assertEquals(0f, normalizedVoiceLevel(0f))
        assertEquals(0f, normalizedVoiceLevel(-1f))
        assertEquals(0f, normalizedVoiceLevel(0.001f))
        assertEquals(0f, normalizedVoiceLevel(0.00316f), LEVEL_TOLERANCE)
        assertEquals(0.333f, normalizedVoiceLevel(0.01f), LEVEL_TOLERANCE)
        assertEquals(0.534f, normalizedVoiceLevel(0.02f), LEVEL_TOLERANCE)
        assertEquals(1f, normalizedVoiceLevel(0.1f), LEVEL_TOLERANCE)
        assertEquals(1f, normalizedVoiceLevel(1f))
    }

    @Test
    fun levelGrowsWithLoudness() {
        val levels = listOf(0.004f, 0.008f, 0.02f, 0.05f, 0.09f).map(::normalizedVoiceLevel)

        assertEquals(levels.sorted(), levels)
        assertEquals(levels.size, levels.toSet().size)
    }

    @Test
    fun errorEventBecomesVoiceException() {
        val response = SdkVoiceEvent.Error(SdkVoiceError.Overloaded(retryAfterMs = 7_000)).toAssistantResponse()

        val exception = assertIs<AssistantVoiceException>(assertIs<Response.Error>(response).exception)
        assertEquals(VoiceFailure.OVERLOADED, exception.failure)
        assertEquals(7.seconds, exception.retryAfter)
    }

    @Test
    fun everyEndReasonIsMapped() {
        val expected = mapOf(
            SdkVoiceEndReason.ClientStop to VoiceEndReason.CLIENT_STOP,
            SdkVoiceEndReason.Silence to VoiceEndReason.SILENCE,
            SdkVoiceEndReason.NoSpeech to VoiceEndReason.NO_SPEECH,
            SdkVoiceEndReason.MaxDuration to VoiceEndReason.MAX_DURATION,
            SdkVoiceEndReason.ServerShutdown to VoiceEndReason.SERVER_SHUTDOWN,
            SdkVoiceEndReason.Semantic to VoiceEndReason.SILENCE,
            SdkVoiceEndReason.Unknown to VoiceEndReason.SILENCE,
        )

        assertEquals(expected, SdkVoiceEndReason.entries.associateWith { it.toAssistantEndReason() })
    }

    @Test
    fun errorsWithAScreenOfTheirOwn() {
        val unavailable = SdkVoiceError.Unavailable(retryAfterMs = 15_000).toAssistantException()
        assertEquals(VoiceFailure.UNAVAILABLE, unavailable.failure)
        assertEquals(15.seconds, unavailable.retryAfter)
        assertEquals(null, SdkVoiceError.Unavailable().toAssistantException().retryAfter)
        assertEquals(3.seconds, SdkVoiceError.Overloaded().toAssistantException().retryAfter)

        assertEquals(VoiceFailure.CONNECTION_LOST, SdkVoiceError.NoNetwork.toAssistantException().failure)
        VoiceTimeoutStage.entries.forEach { stage ->
            assertEquals(VoiceFailure.TIMEOUT, SdkVoiceError.Timeout(stage).toAssistantException().failure)
        }
        assertEquals(VoiceFailure.NOT_RECOGNIZED, SdkVoiceError.AsrFailed().toAssistantException().failure)
        assertEquals(VoiceFailure.MICROPHONE_BUSY, SdkVoiceError.MicBusy.toAssistantException().failure)
    }

    @Test
    fun errorsWithoutASceneAreOther() {
        val errors = listOf(
            SdkVoiceError.Unauthorized(),
            SdkVoiceError.BadRequest(),
            SdkVoiceError.TooLarge(),
            SdkVoiceError.Busy(),
            SdkVoiceError.Internal(),
            SdkVoiceError.NoPermission,
        )

        errors.forEach { assertEquals(VoiceFailure.OTHER, it.toAssistantException().failure, it.toString()) }
    }
}
