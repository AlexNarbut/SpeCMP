package ru.alarmtrade.specmp.di

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.io.File
import org.koin.core.module.Module
import org.koin.dsl.module
import ru.alarmtrade.specmp.appupdate.DesktopAppUpdateInstaller
import ru.alarmtrade.specmp.assistant.devvoice.DevVoiceAccess
import ru.alarmtrade.specmp.assistant.devvoice.jvmDevVoiceAccess
import ru.alarmtrade.specmp.assistant.devvoice.jvmDevVoiceEnabled
import ru.alarmtrade.specmp.core.ai.AiTransport
import ru.alarmtrade.specmp.core.ai.desktopAiTransport
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.coroutines.serviceScope
import ru.alarmtrade.specmp.core.network.monitor.JvmNetworkMonitor
import ru.alarmtrade.specmp.core.network.monitor.NetworkMonitor
import ru.alarmtrade.specmp.core.voicelocal.DesktopVoicePlatform
import ru.alarmtrade.specmp.core.voicelocal.EdgeFiles
import ru.alarmtrade.specmp.core.voicelocal.LocalVoicePlatform
import ru.alarmtrade.specmp.feature.appupdate.domain.service.AppUpdateInstaller
import ru.alarmtrade.specmp.voicelab.DesktopLabDiagnostics
import ru.alarmtrade.specmp.voicelab.VoiceLabServices

// Перезапуск JVM-приложения изнутри не делаем — пользователь перезапускает сам.
@Composable
actual fun rememberPlatformKoinModules(): List<Module> = remember {
    listOf(
        module {
            single<NetworkMonitor> {
                JvmNetworkMonitor(serviceScope(get<AppDispatchers>().io, logTag = "JvmNetworkMonitor"))
            }
            single<AppUpdateInstaller> { DesktopAppUpdateInstaller(get<AppDispatchers>().io) }
            if (jvmDevVoiceEnabled()) {
                single { jvmDevVoiceAccess(get<AppDispatchers>().io) }
                single {
                    val mic = get<DevVoiceAccess>().microphone
                    DesktopVoicePlatform(get<AppDispatchers>().io, EdgeFiles.locate(), mic::frames)
                }
                single<LocalVoicePlatform> { get<DesktopVoicePlatform>() }
                single<AiTransport> { desktopAiTransport(get<AppDispatchers>().io) }
                factory {
                    val diagnostics = DesktopLabDiagnostics(get<AppDispatchers>().io, get())
                    VoiceLabServices(get(), get(), get(), diagnostics)
                }
            } else {
                single<LocalVoicePlatform> {
                    val resources = File(checkNotNull(System.getProperty("compose.application.resources.dir")))
                    DesktopVoicePlatform(get<AppDispatchers>().io, EdgeFiles(resources, packaged = true))
                }
            }
        },
    )
}
