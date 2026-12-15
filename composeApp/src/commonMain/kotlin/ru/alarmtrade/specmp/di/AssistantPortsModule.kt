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
import ru.alarmtrade.specmp.assistant.devvoice.AppVoiceServerRepository
import ru.alarmtrade.specmp.assistant.devvoice.DevVoiceAccess
import ru.alarmtrade.specmp.assistant.devvoice.DevVoiceHttp
import ru.alarmtrade.specmp.assistant.devvoice.DevVoicePhrase
import ru.alarmtrade.specmp.assistant.devvoice.DevVoiceServerStore
import ru.alarmtrade.specmp.assistant.devvoice.KtorDevVoiceSocketFactory
import ru.alarmtrade.specmp.assistant.devvoice.SwitchableAssistantVoiceRepository
import ru.alarmtrade.specmp.assistant.devvoice.TestBackendAssistantVoiceRepository
import ru.alarmtrade.specmp.assistant.devvoice.devVoiceHttpClient
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.settings.AppSettingsFactory
import ru.alarmtrade.specmp.feature.appsettings.domain.repository.VoiceServerRepository
import ru.alarmtrade.specmp.feature.mountassistant.domain.repository.AssistantAutostartRepository
import ru.alarmtrade.specmp.feature.mountassistant.domain.repository.AssistantFirmwareRepository
import ru.alarmtrade.specmp.feature.mountassistant.domain.repository.AssistantPassportRepository
import ru.alarmtrade.specmp.feature.mountassistant.domain.repository.AssistantProductRepository
import ru.alarmtrade.specmp.feature.mountassistant.domain.repository.AssistantStateRepository
import ru.alarmtrade.specmp.feature.mountassistant.domain.v2.repository.AssistantVoiceRepository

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
    single { AppAssistantVoiceRepository(get()) }
    single { DevVoiceServerStore(get<AppSettingsFactory>().create(DEV_VOICE_SETTINGS)) }
    single<VoiceServerRepository> {
        AppVoiceServerRepository(get(), available = getOrNull<DevVoiceAccess>() != null)
    }
    single<AssistantVoiceRepository> {
        val sdk = get<AppAssistantVoiceRepository>()
        val access = getOrNull<DevVoiceAccess>() ?: return@single sdk
        val servers = get<DevVoiceServerStore>()
        val client = devVoiceHttpClient(access.engine)
        SwitchableAssistantVoiceRepository(
            sdk = sdk,
            testBackend = TestBackendAssistantVoiceRepository(
                http = DevVoiceHttp(client),
                phrase = DevVoicePhrase(KtorDevVoiceSocketFactory(client), access.microphone),
                baseUrl = { servers.current.value.baseUrl },
            ),
            choice = servers.current,
        )
    }
}

private const val DEV_VOICE_SETTINGS = "devvoice"

/**
 * Единственное место выбора сервера распознавания SDK. Сейчас `Fake`: сервера ещё нет, фразу по контракту отдаёт
 * сценарий SDK, микрофон при этом настоящий. Боевой сервер — `VoiceBackend.Real`. Отладочная сборка Android и desktop
 * ([DevVoiceAccess] есть) может вместо SDK ходить напрямую в локальный тестовый бэкенд — выбор в «Настройках».
 */
private fun assistantVoiceBackend(): VoiceBackend = VoiceBackend.Fake()
