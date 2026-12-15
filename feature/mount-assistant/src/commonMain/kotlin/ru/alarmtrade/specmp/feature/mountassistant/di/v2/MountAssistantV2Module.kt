package ru.alarmtrade.specmp.feature.mountassistant.di.v2

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import ru.alarmtrade.specmp.feature.mountassistant.presentation.v2.screen.voice.VoiceAssistantViewModel

val mountAssistantV2Module = module {
    viewModelOf(::VoiceAssistantViewModel)
}
