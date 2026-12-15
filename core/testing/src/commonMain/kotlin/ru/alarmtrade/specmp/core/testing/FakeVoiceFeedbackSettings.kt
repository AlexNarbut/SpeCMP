package ru.alarmtrade.specmp.core.testing

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import ru.alarmtrade.specmp.core.speech.VoiceFeedbackSettings

class FakeVoiceFeedbackSettings(sound: Boolean = true, vibration: Boolean = true) : VoiceFeedbackSettings {
    override val sound = MutableStateFlow(sound)
    override val vibration = MutableStateFlow(vibration)

    override fun setSound(enabled: Boolean) {
        sound.update { enabled }
    }

    override fun setVibration(enabled: Boolean) {
        vibration.update { enabled }
    }
}
