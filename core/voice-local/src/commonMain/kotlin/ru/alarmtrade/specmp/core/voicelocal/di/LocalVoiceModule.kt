package ru.alarmtrade.specmp.core.voicelocal.di

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import org.koin.dsl.module
import org.koin.dsl.onClose
import ru.alarmtrade.specmp.core.common.di.appScopeQualifier
import ru.alarmtrade.specmp.core.lifecycle.AppForegroundProvider
import ru.alarmtrade.specmp.core.voice.SpeechRecognizer
import ru.alarmtrade.specmp.core.voice.SpeechSynthesizer
import ru.alarmtrade.specmp.core.voicelocal.LocalRecognizer
import ru.alarmtrade.specmp.core.voicelocal.LocalSynthesizer
import ru.alarmtrade.specmp.core.voicelocal.VoiceRuntime

val localVoiceModule = module {
    single {
        val runtime = VoiceRuntime(getOrNull())
        val background = get<AppForegroundProvider>().backgroundEntries
        runtime.backgroundJob = get<CoroutineScope>(appScopeQualifier).launch(start = CoroutineStart.UNDISPATCHED) {
            background.collect { runtime.unload() }
        }
        runtime
    } onClose { it?.close() }
    factory<SpeechSynthesizer> { LocalSynthesizer(get<VoiceRuntime>().synthesis) }
    factory<SpeechRecognizer> { LocalRecognizer(get<VoiceRuntime>().recognition) }
}
