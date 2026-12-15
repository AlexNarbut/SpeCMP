package ru.alarmtrade.specmp.di

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.koin.core.module.Module
import org.koin.dsl.module
import ru.alarmtrade.specmp.appupdate.StoreAppUpdateInstaller
import ru.alarmtrade.specmp.core.ai.AiTransport
import ru.alarmtrade.specmp.core.ai.IosAiRequest
import ru.alarmtrade.specmp.core.ai.IosAiTransport
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.lifecycle.AppForegroundProvider
import ru.alarmtrade.specmp.core.network.monitor.IosNetworkMonitor
import ru.alarmtrade.specmp.core.network.monitor.NetworkMonitor
import ru.alarmtrade.specmp.core.permissions.PermissionResult
import ru.alarmtrade.specmp.core.permissions.PermissionsProvider
import ru.alarmtrade.specmp.core.voicelocal.IosTtsBridge
import ru.alarmtrade.specmp.core.voicelocal.IosVoicePlatform
import ru.alarmtrade.specmp.core.voicelocal.LocalVoicePlatform
import ru.alarmtrade.specmp.feature.appupdate.domain.model.AppUpdatePlatform
import ru.alarmtrade.specmp.feature.appupdate.domain.service.AppUpdateInstaller
import ru.alarmtrade.specmp.voicelab.AppleLabDiagnostics
import ru.alarmtrade.specmp.voicelab.IosVoiceEngine
import ru.alarmtrade.specmp.voicelab.VoiceLabFactory
import ru.alarmtrade.specmp.voicelab.VoiceLabServices

// Apple ID приложения в App Store (bundle ru.alarmtrade.specialist).
private const val APP_STORE_ID = "1563735964"

@Composable
actual fun rememberPlatformKoinModules(): List<Module> = remember {
    listOf(
        module {
            single<NetworkMonitor> { IosNetworkMonitor() }
            single<AppUpdateInstaller> {
                StoreAppUpdateInstaller(
                    platform = AppUpdatePlatform.IOS,
                    storeUrls = listOf(
                        "itms-apps://apps.apple.com/app/id$APP_STORE_ID",
                        "https://apps.apple.com/app/id$APP_STORE_ID",
                    ),
                )
            }
        },
    )
}

internal fun iosVoiceModules(create: (() -> IosVoiceEngine)?, tts: (() -> IosTtsBridge)?): List<Module> {
    if (create == null) {
        if (tts == null) return emptyList()
        return listOf(
            module {
                single<LocalVoicePlatform> {
                    val dispatchers = get<AppDispatchers>()
                    IosVoicePlatform(tts(), dispatchers.io, dispatchers.main)
                }
            },
        )
    }
    return listOf(
        module {
            single { create() }
            single<LocalVoicePlatform> {
                val dispatchers = get<AppDispatchers>()
                val access = get<PermissionsProvider>()
                IosVoicePlatform(get<IosVoiceEngine>(), dispatchers.io, dispatchers.main) {
                    access.isMicrophonePermissionGranted() ||
                        access.requestMicrophonePermission() == PermissionResult.Granted
                }
            }
            factory {
                val diagnostics = AppleLabDiagnostics(get<AppDispatchers>().io, get())
                val services = VoiceLabServices(get(), get(), get(), diagnostics)
                VoiceLabFactory(services, get<AppForegroundProvider>().backgroundEntries)
            }
        },
    )
}

internal fun iosAiModules(create: (() -> IosAiRequest)?): List<Module> = if (create == null) {
    emptyList()
} else {
    listOf(module { single<AiTransport> { IosAiTransport(get<AppDispatchers>().io, create) } })
}
