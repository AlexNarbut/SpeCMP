package ru.alarmtrade.specmp.feature.mountassistantv2.di

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import ru.alarmtrade.specmp.feature.mountassistantv2.presentation.screen.voice.VoiceAssistantViewModel

val mountAssistantV2Module = module {
    viewModelOf(::VoiceAssistantViewModel)
}
