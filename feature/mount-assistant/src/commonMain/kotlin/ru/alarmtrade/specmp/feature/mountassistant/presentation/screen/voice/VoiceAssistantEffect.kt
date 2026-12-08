package ru.alarmtrade.specmp.feature.mountassistant.presentation.screen.voice

sealed interface VoiceAssistantEffect {
    /** Запрос готов: уходит в поиск ассистента как набранный. */
    data class Search(val query: String) : VoiceAssistantEffect

    data object OpenFeed : VoiceAssistantEffect
}
