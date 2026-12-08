package ru.alarmtrade.specmp.core.speech

import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Короткие сигналы голосового ввода: тон и вибрация. Что и когда звучит — решает VM экрана. */
interface VoiceFeedback {
    /** Устройство умеет вибрировать (на desktop — нет). */
    val canVibrate: Boolean

    /**
     * Тон ([sound]) и вибрация ([vibration]); возвращается, когда тон доиграл. Беззвучный режим устройства тон
     * глушит, вибрацию — нет. Ошибки вывода не выбрасываются.
     */
    suspend fun play(cue: VoiceFeedbackCue, sound: Boolean, vibration: Boolean)
}

enum class VoiceFeedbackCue { RECORDING_STARTED, RECORDING_ENDED, UNDERSTOOD, ERROR }

/** Звук и вибрация голосового ввода выключаются отдельно; по умолчанию включены, не привязаны к аккаунту. */
interface VoiceFeedbackSettings {
    val sound: StateFlow<Boolean>

    val vibration: StateFlow<Boolean>

    fun setSound(enabled: Boolean)

    fun setVibration(enabled: Boolean)
}

internal class PersistentVoiceFeedbackSettings(private val settings: Settings) : VoiceFeedbackSettings {

    private val soundState = MutableStateFlow(settings.getBoolean(SOUND_KEY, true))
    override val sound: StateFlow<Boolean> = soundState.asStateFlow()

    private val vibrationState = MutableStateFlow(settings.getBoolean(VIBRATION_KEY, true))
    override val vibration: StateFlow<Boolean> = vibrationState.asStateFlow()

    override fun setSound(enabled: Boolean) {
        settings.putBoolean(SOUND_KEY, enabled)
        soundState.update { enabled }
    }

    override fun setVibration(enabled: Boolean) {
        settings.putBoolean(VIBRATION_KEY, enabled)
        vibrationState.update { enabled }
    }

    private companion object {
        const val SOUND_KEY = "sound"
        const val VIBRATION_KEY = "vibration"
    }
}
