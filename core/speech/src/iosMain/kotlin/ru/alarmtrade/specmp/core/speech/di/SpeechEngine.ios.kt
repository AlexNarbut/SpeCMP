package ru.alarmtrade.specmp.core.speech.di

import org.koin.core.scope.Scope
import ru.alarmtrade.specmp.core.speech.IosSpeechEngine
import ru.alarmtrade.specmp.core.speech.SpeechEngine
import ru.alarmtrade.specmp.core.speech.VoiceFeedback
import ru.alarmtrade.specmp.core.speech.feedback.IosVoiceFeedback

internal actual fun Scope.platformSpeechEngine(languageTag: String): SpeechEngine = IosSpeechEngine(languageTag)

internal actual fun Scope.platformVoiceFeedback(): VoiceFeedback = IosVoiceFeedback()
