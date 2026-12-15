package ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceAvailability
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceLimits
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model.VoiceUnavailableReason

/**
 * [availability] `null` — сервер ещё не ответил; [sessionDown] — сервер отказал фразе как недоступный, до следующей
 * перепроверки; [starting] — запись запрошена, но «Подключаюсь» ещё не показано: экран остаётся прежним.
 */
@Immutable
data class VoiceAssistantState(
    val availability: VoiceAvailability? = null,
    val sessionDown: Boolean = false,
    val recheckStep: Int = 0,
    val nextCheckSeconds: Int? = null,
    val phase: VoicePhase = VoicePhase.Idle(),
    val starting: Boolean = false,
    val transcript: VoiceTranscript = VoiceTranscript(),
    val draft: String = "",
    val level: Float = 0f,
    val elapsedSeconds: Int = 0,
    val guard: VoicePressGuard = VoicePressGuard(),
) {
    val limits: VoiceLimits
        get() = (availability as? VoiceAvailability.Available)?.limits ?: VoiceLimits()

    val unavailable: VoiceUnavailableReason?
        get() = (availability as? VoiceAvailability.Unavailable)?.reason
            ?: VoiceUnavailableReason.SERVICE_DOWN.takeIf { sessionDown }

    val serviceDown: Boolean get() = unavailable == VoiceUnavailableReason.SERVICE_DOWN

    val recording: Boolean
        get() = starting || phase is VoicePhase.Connecting || phase is VoicePhase.Listening ||
            phase == VoicePhase.Processing

    val micBlocked: Boolean
        get() = ((phase as? VoicePhase.Failed)?.error as? VoiceError.Overloaded)?.let { it.secondsLeft > 0 } == true
}

/**
 * Служебное, на экране не видно: [keyHeld] — клавиша «говорю» нажата, [heldPhrase] — фраза начата удержанием;
 * признаки идущей фразы для защиты от случайного нажатия — [longEnough] (слушаем дольше минимума), [peakLevel]
 * (пик уровня 0..1), [speech] (сервер сообщил о речи).
 */
@Immutable
data class VoicePressGuard(
    val keyHeld: Boolean = false,
    val heldPhrase: Boolean = false,
    val longEnough: Boolean = false,
    val peakLevel: Float = 0f,
    val speech: Boolean = false,
)

/** [prefix] — набранное или распознанное раньше начало фразы; [stable] уже не изменится, [tail] сервер ещё правит. */
@Immutable
data class VoiceTranscript(val prefix: String = "", val stable: String = "", val tail: String = "") {
    val spoken: String get() = stable + tail

    val stableText: String get() = joinWords(prefix, stable)

    val full: String get() = joinWords(prefix, spoken)
}

@Immutable
sealed interface VoicePhase {
    data class Idle(val notice: IdleNotice? = null) : VoicePhase

    data object Permission : VoicePhase

    data object PermissionDenied : VoicePhase

    /** [held] — минимальное время показа ещё не вышло; [ready] — сервер уже слушает, ждём конца показа. */
    data class Connecting(val held: Boolean = true, val ready: Boolean = false) : VoicePhase

    data class Listening(val hearing: Boolean = false) : VoicePhase

    data object Processing : VoicePhase

    /** [spoken] — запрос сказан голосом, а не набран; [verbatim] — дословно сказанное, если очистка его изменила. */
    data class Done(val text: String, val spoken: Boolean, val verbatim: String? = null) : VoicePhase

    data object NothingHeard : VoicePhase

    data object LimitReached : VoicePhase

    data class Failed(val error: VoiceError) : VoicePhase

    /** [verbatim] — дословно сказанное при исправлении распознанного (из «Готово»). */
    data class TextEntry(val origin: TextOrigin, val verbatim: String? = null) : VoicePhase
}

/** `TOO_SHORT_HOLD` — слишком короткое удержание клавиши, `TOO_SHORT` — то же кнопкой микрофона. */
enum class IdleNotice { CANCELLED, MINIMIZED, TOO_SHORT, TOO_SHORT_HOLD }

enum class TextOrigin { MANUAL, RECORDING, EDIT }

@Immutable
sealed interface VoiceError {
    data class Overloaded(val secondsLeft: Int) : VoiceError

    data object ConnectionLost : VoiceError

    data object Timeout : VoiceError

    data object NotRecognized : VoiceError

    data object MicrophoneBusy : VoiceError

    data object Other : VoiceError
}

internal fun joinWords(first: String, second: String): String =
    listOf(first.trim(), second.trim()).filter(String::isNotEmpty).joinToString(" ")
