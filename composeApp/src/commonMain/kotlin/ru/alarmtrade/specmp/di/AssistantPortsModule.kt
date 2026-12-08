package ru.alarmtrade.specmp.di

import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.specialist.voice.SpecialistVoiceModule
import ru.alarmtrade.specialist.voice.VoiceBackend
import ru.alarmtrade.specialist.voice.VoiceInteractor
import ru.alarmtrade.specmp.assistant.AppAssistantAutostartRepository
import ru.alarmtrade.specmp.assistant.AppAssistantFirmwareRepository
import ru.alarmtrade.specmp.assistant.AppAssistantPassportRepository
import ru.alarmtrade.specmp.assistant.AppAssistantProductRepository
import ru.alarmtrade.specmp.assistant.AppAssistantStateRepository
import ru.alarmtrade.specmp.assistant.AppAssistantVoiceRepository
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.feature.mountassistant.domain.repository.AssistantAutostartRepository
import ru.alarmtrade.specmp.feature.mountassistant.domain.repository.AssistantFirmwareRepository
import ru.alarmtrade.specmp.feature.mountassistant.domain.repository.AssistantPassportRepository
import ru.alarmtrade.specmp.feature.mountassistant.domain.repository.AssistantProductRepository
import ru.alarmtrade.specmp.feature.mountassistant.domain.repository.AssistantStateRepository
import ru.alarmtrade.specmp.feature.mountassistant.domain.repository.AssistantVoiceRepository

/** Ассистент не зависит от обособленных фич прошивки, автозапуска, состояния и товара: их связывает корень. */
val assistantPortsModule = module {
    singleOf(::AppAssistantFirmwareRepository) bind AssistantFirmwareRepository::class
    singleOf(::AppAssistantAutostartRepository) bind AssistantAutostartRepository::class
    singleOf(::AppAssistantStateRepository) bind AssistantStateRepository::class
    singleOf(::AppAssistantProductRepository) bind AssistantProductRepository::class
    singleOf(::AppAssistantPassportRepository) bind AssistantPassportRepository::class
    single<VoiceInteractor> {
        SpecialistVoiceModule(assistantVoiceBackend(), get<AppDispatchers>().default).voiceInteractor
    }
    singleOf(::AppAssistantVoiceRepository) bind AssistantVoiceRepository::class
}

/**
 * Единственное место выбора сервера распознавания. Сейчас `Fake`: сервера ещё нет, фразу по контракту отдаёт сценарий
 * SDK, микрофон при этом настоящий. Боевой сервер — `VoiceBackend.Real`.
 */
private fun assistantVoiceBackend(): VoiceBackend = VoiceBackend.Fake()
