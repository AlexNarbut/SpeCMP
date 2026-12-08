package ru.alarmtrade.specmp.assistant.devvoice

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerChoice
import ru.alarmtrade.specmp.feature.appsettings.domain.model.VoiceServerKind

internal const val DEV_VOICE_DEFAULT_URL = "http://localhost:8085"

/** Отладочный выбор сервера голоса на устройстве: по умолчанию SDK и `localhost:8085`. */
internal class DevVoiceServerStore(private val settings: Settings) {

    private val state = MutableStateFlow(
        VoiceServerChoice(
            kind = settings.getStringOrNull(KIND_KEY)
                ?.let { stored -> VoiceServerKind.entries.firstOrNull { it.name == stored } }
                ?: VoiceServerKind.SDK_STUB,
            baseUrl = settings.getString(URL_KEY, DEV_VOICE_DEFAULT_URL),
        ),
    )

    val current: StateFlow<VoiceServerChoice> = state.asStateFlow()

    fun selectKind(kind: VoiceServerKind) {
        settings.putString(KIND_KEY, kind.name)
        state.update { it.copy(kind = kind) }
    }

    fun saveBaseUrl(url: String) {
        settings.putString(URL_KEY, url)
        state.update { it.copy(baseUrl = url) }
    }

    private companion object {
        const val KIND_KEY = "kind"
        const val URL_KEY = "url"
    }
}
