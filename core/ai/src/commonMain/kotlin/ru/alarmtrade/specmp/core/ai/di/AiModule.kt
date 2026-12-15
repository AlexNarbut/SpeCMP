package ru.alarmtrade.specmp.core.ai.di

import org.koin.dsl.module
import ru.alarmtrade.specmp.core.ai.AiClient
import ru.alarmtrade.specmp.core.ai.ChatCompletionsClient

val aiModule = module {
    single<AiClient> { ChatCompletionsClient(getOrNull()) }
}
