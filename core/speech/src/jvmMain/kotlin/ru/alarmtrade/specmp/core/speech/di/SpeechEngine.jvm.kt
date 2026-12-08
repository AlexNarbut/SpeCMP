package ru.alarmtrade.specmp.core.speech.di

import java.io.File
import org.koin.core.scope.Scope
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.coroutines.serviceScope
import ru.alarmtrade.specmp.core.speech.DesktopOs
import ru.alarmtrade.specmp.core.speech.DesktopSpeechEngine
import ru.alarmtrade.specmp.core.speech.SpeechEngine
import ru.alarmtrade.specmp.core.speech.VoiceFeedback
import ru.alarmtrade.specmp.core.speech.feedback.DesktopVoiceFeedback
import ru.alarmtrade.specmp.core.speech.piper.PiperResources
import ru.alarmtrade.specmp.core.speech.piper.SherpaPiperModel
import ru.alarmtrade.specmp.core.speech.piper.SourceDataLinePcmPlayer

internal actual fun Scope.platformSpeechEngine(languageTag: String): SpeechEngine {
    val io = get<AppDispatchers>().io
    val os = DesktopOs.of(System.getProperty("os.name").orEmpty())
    val system = DesktopSpeechEngine(
        os = os,
        languageTag = languageTag,
        io = io,
        scope = serviceScope(io, logTag = "SpeechEngine"),
    )
    if (os == DesktopOs.OTHER) return system
    return withNeuralVoice(
        languageTag = languageTag,
        system = system,
        player = { SourceDataLinePcmPlayer(io) },
        loader = { PiperResources.loadAssets(piperCacheDir(), SherpaPiperModel::create) },
    )
}

private fun piperCacheDir(): File = File(System.getProperty("java.io.tmpdir"), "specmp-piper")

internal actual fun Scope.platformVoiceFeedback(): VoiceFeedback = DesktopVoiceFeedback(get<AppDispatchers>().io)
