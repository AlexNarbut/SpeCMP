package ru.alarmtrade.specmp.di

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.module.Module
import org.koin.dsl.module
import ru.alarmtrade.specmp.appupdate.StoreAppUpdateInstaller
import ru.alarmtrade.specmp.assistant.devvoice.DevVoiceAccess
import ru.alarmtrade.specmp.assistant.devvoice.androidDevVoiceAccess
import ru.alarmtrade.specmp.assistant.devvoice.androidDevVoiceEnabled
import ru.alarmtrade.specmp.core.ai.AiTransport
import ru.alarmtrade.specmp.core.ai.AndroidAiTransport
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.AppStore
import ru.alarmtrade.specmp.core.common.di.appScopeQualifier
import ru.alarmtrade.specmp.core.lifecycle.AppForegroundProvider
import ru.alarmtrade.specmp.core.network.monitor.AndroidNetworkMonitor
import ru.alarmtrade.specmp.core.network.monitor.NetworkMonitor
import ru.alarmtrade.specmp.core.permissions.PermissionResult
import ru.alarmtrade.specmp.core.permissions.PermissionsProvider
import ru.alarmtrade.specmp.core.specialist.AndroidSilentLocationProvider
import ru.alarmtrade.specmp.core.specialist.SilentLocationProvider
import ru.alarmtrade.specmp.core.voicelocal.AndroidVoicePlatform
import ru.alarmtrade.specmp.core.voicelocal.LocalVoicePlatform
import ru.alarmtrade.specmp.feature.appupdate.domain.model.AppUpdatePlatform
import ru.alarmtrade.specmp.feature.appupdate.domain.service.AppUpdateInstaller
import ru.alarmtrade.specmp.voicelab.AndroidLabDiagnostics
import ru.alarmtrade.specmp.voicelab.VoiceLabFactory
import ru.alarmtrade.specmp.voicelab.VoiceLabServices

// Карточки в Google Play и AppGallery — старого приложения «Pandora Specialist»: обновления публикуются в них.
private const val STORE_APP_ID = "ru.alarmtrade.pandoraspecialist"
private const val APP_GALLERY_ID = "C103462811"

@Composable
actual fun rememberPlatformKoinModules(): List<Module> {
    // Только applicationContext: синглтоны DI живут дольше Activity.
    val appContext = LocalContext.current.applicationContext
    return remember(appContext) {
        listOf(
            module {
                single<Context> { appContext }
                single<NetworkMonitor> { AndroidNetworkMonitor(appContext) }
                single<SilentLocationProvider> { AndroidSilentLocationProvider(appContext) }
                if (androidDevVoiceEnabled(appContext)) {
                    single { androidDevVoiceAccess(appContext, get<AppDispatchers>().io) }
                    single<AiTransport>(createdAtStart = true) {
                        val io = get<AppDispatchers>().io
                        val transport = AndroidAiTransport(appContext, io)
                        get<CoroutineScope>(appScopeQualifier).launch(io) { transport.preparePairing() }
                        transport
                    }
                    single {
                        val permissions = get<PermissionsProvider>()
                        val dispatchers = get<AppDispatchers>()
                        val mic = get<DevVoiceAccess>().microphone
                        AndroidVoicePlatform(appContext, dispatchers.io, mic::frames) {
                            permissions.isMicrophonePermissionGranted() ||
                                permissions.requestMicrophonePermission() == PermissionResult.Granted
                        }
                    }
                    single<LocalVoicePlatform> { get<AndroidVoicePlatform>() }
                    factory {
                        val diagnostics = AndroidLabDiagnostics(appContext, get<AppDispatchers>().io, get())
                        val services = VoiceLabServices(get(), get(), get(), diagnostics)
                        VoiceLabFactory(services, get<AppForegroundProvider>().backgroundEntries)
                    }
                } else {
                    single<LocalVoicePlatform> { AndroidVoicePlatform(appContext, get<AppDispatchers>().io) }
                }
                single<AppUpdateInstaller> {
                    StoreAppUpdateInstaller(
                        platform = AppUpdatePlatform.ANDROID,
                        storeUrls = storeUrls(get()),
                    )
                }
            },
        )
    }
}

private fun storeUrls(store: AppStore): List<String> = when (store) {
    AppStore.GOOGLE_PLAY -> listOf(
        "market://details?id=$STORE_APP_ID",
        "https://play.google.com/store/apps/details?id=$STORE_APP_ID",
    )

    AppStore.APP_GALLERY -> listOf(
        "appmarket://details?id=$STORE_APP_ID",
        "https://appgallery.huawei.com/app/$APP_GALLERY_ID",
    )
}
