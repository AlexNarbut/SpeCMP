package ru.alarmtrade.specmp.feature.appsettings.domain.model

/** Сервер распознавания речи ассистента — отладочный выбор: подменный сервер SDK или локальный тестовый бэкенд. */
enum class VoiceServerKind { SDK_STUB, TEST_BACKEND }

/** [baseUrl] — адрес тестового бэкенда; используется, только когда выбран [VoiceServerKind.TEST_BACKEND]. */
data class VoiceServerChoice(val kind: VoiceServerKind, val baseUrl: String)
