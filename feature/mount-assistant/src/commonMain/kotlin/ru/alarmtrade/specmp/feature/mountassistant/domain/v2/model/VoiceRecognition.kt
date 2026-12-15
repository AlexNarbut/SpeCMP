package ru.alarmtrade.specmp.feature.mountassistant.domain.v2.model

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Пределы фразы, которые сообщает сервер распознавания. */
data class VoiceLimits(
    val maxUtterance: Duration = 60.seconds,
    val silenceEnd: Duration = 5.seconds,
    val noSpeech: Duration = 5.seconds,
)

sealed interface VoiceAvailability {
    data class Available(val limits: VoiceLimits = VoiceLimits()) : VoiceAvailability

    /** [retryAfter] — срок, названный сервером; `null` — перепроверять с растущей паузой. */
    data class Unavailable(val reason: VoiceUnavailableReason, val retryAfter: Duration? = null) : VoiceAvailability
}

enum class VoiceUnavailableReason { NO_NETWORK, SERVICE_DOWN }

/** [language] — язык приложения, `ru` или `en`; [conversationId] — один на открытый экран ассистента. */
data class VoiceRequest(val language: String, val conversationId: String? = null)

sealed interface VoiceEvent {
    /** Сервер принял фразу: можно говорить. */
    data object Listening : VoiceEvent

    data class Speech(val active: Boolean) : VoiceEvent

    /** Текст на текущий момент целиком; первые [stableChars] символов уже не изменятся. */
    data class Partial(val text: String, val stableChars: Int) : VoiceEvent

    /** Уровень звука с микрофона, 0..1: 0 — шум комнаты, 1 — громкая речь (нормирует адаптер). */
    data class Level(val value: Float) : VoiceEvent

    /** Запись закончилась (кнопкой или паузой на сервере), текст ещё дорабатывается; дальше придёт [Final]. */
    data object Processing : VoiceEvent

    /** [text] — распознано дословно, [cleaned] — очищенный текст для поиска (без очистки — тот же [text]). */
    data class Final(val text: String, val endReason: VoiceEndReason, val cleaned: String = text) : VoiceEvent
}

enum class VoiceEndReason { CLIENT_STOP, SILENCE, NO_SPEECH, MAX_DURATION, SERVER_SHUTDOWN }

enum class VoiceFailure { OVERLOADED, UNAVAILABLE, CONNECTION_LOST, TIMEOUT, NOT_RECOGNIZED, MICROPHONE_BUSY, OTHER }

/** [retryAfter] — пауза до повтора, если сервер её назвал: для `OVERLOADED` и `UNAVAILABLE`. */
class AssistantVoiceException(val failure: VoiceFailure, val retryAfter: Duration? = null, cause: Throwable? = null) :
    Exception("Voice recognition failed: $failure", cause)
