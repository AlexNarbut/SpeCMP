package ru.alarmtrade.specmp.core.specialist.di

import org.koin.dsl.bind
import org.koin.dsl.module
import ru.alarmtrade.common.core.configuration.CommonConfigurator
import ru.alarmtrade.common.core.configuration.NetworkMonitor as SdkNetworkMonitor
import ru.alarmtrade.common.core.configuration.ProvideCommon
import ru.alarmtrade.common.core.configuration.ProvideGeo
import ru.alarmtrade.specialist.SpecialistApp
import ru.alarmtrade.specialist.SpecialistConfig
import ru.alarmtrade.specialist.interactors.appDevice.AppDeviceInformationInteractor
import ru.alarmtrade.specialist.network.NetworkLogLevel
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.AppStartup
import ru.alarmtrade.specmp.core.common.AppStore
import ru.alarmtrade.specmp.core.common.AppVersionProvider
import ru.alarmtrade.specmp.core.common.ServerBaseUrl
import ru.alarmtrade.specmp.core.common.SpecialistSettingsStore
import ru.alarmtrade.specmp.core.common.di.appScopeQualifier
import ru.alarmtrade.specmp.core.common.settings.AppSettingsFactory
import ru.alarmtrade.specmp.core.network.monitor.NetworkMonitor
import ru.alarmtrade.specmp.core.specialist.SdkSpecialistSettingsStore
import ru.alarmtrade.specmp.core.specialist.SilentLocationProvider
import ru.alarmtrade.specmp.core.specialist.SpecialistDeviceInformationProvider
import ru.alarmtrade.specmp.core.specialist.SpecialistInitializer
import ru.alarmtrade.specmp.core.specialist.createSpecialistDeviceInformation
import ru.alarmtrade.specmp.core.specialist.forStore
import ru.alarmtrade.specmp.core.specialist.withAppVersion

// HTTP/WebSocket-логи SDK выключены во всех сборках: тела ответов (переписка) и query (email) не маскируются.
private val specialistNetworkConfig = SpecialistConfig.Network(
    logLevel = NetworkLogLevel.NONE,
    logWebSocketFrames = false,
)

/** [AppVersionProvider] добавляет [specialistModules]: версию знает только платформа. */
private const val BLE_TRANSFER_SETTINGS = "bletransfer"

val specialistModule = module {
    single { ServerBaseUrl(specialistNetworkConfig.apiBaseUrl) }
    single {
        val dispatchers: AppDispatchers = get()
        val appVersionProvider: AppVersionProvider = get()

        CommonConfigurator.commonProvider = object : ProvideCommon {
            override fun buildVersion(): Int = appVersionProvider.current().code
        }
        // Монитор сети — до создания SDK: по нему SDK ждёт сеть вместо попыток переподключения
        // (в т. ч. блокировку сети в фоне на Android 15). Нет монитора в Koin — дефолт SDK.
        getOrNull<NetworkMonitor>()?.let { monitor ->
            CommonConfigurator.networkMonitor = object : SdkNetworkMonitor {
                override val isAvailable = monitor.isAvailable
            }
        }

        // Координаты для отчёта быстрого монтажа — молча, без запроса разрешения; нет провайдера — `0,0` от SDK.
        getOrNull<SilentLocationProvider>()?.let { location ->
            CommonConfigurator.provideGeo = object : ProvideGeo {
                override suspend fun getCurrentLocation(): Pair<Float, Float>? = location.lastKnown()
            }
        }

        SpecialistApp(
            config = SpecialistConfig(
                appName = "SpeCMP",
                networkConfig = specialistNetworkConfig,
                mainDispatcher = dispatchers.main,
                backgroundDispatcher = dispatchers.default,
            ),
        )
    }
    single { get<SpecialistApp>().authInteractor }
    single { get<SpecialistApp>().appDeviceInformationInteractor }
    single { get<SpecialistApp>().appUpdatesInteractor }
    single { get<SpecialistApp>().userInteractor }
    single { get<SpecialistApp>().chatInteractor }
    single { get<SpecialistApp>().techSupportInteractor }
    single { get<SpecialistApp>().filesInteractor }
    single { get<SpecialistApp>().bluetoothConnectorInteractor }
    single { get<SpecialistApp>().usbConnectorInteractor }
    // На iOS в SDK — TODO(): резолвить лениво.
    single { get<SpecialistApp>().serialConnectorInteractor }
    single { get<SpecialistApp>().bluetoothAlarmDeviceInteractor }
    single { get<SpecialistApp>().alarmDeviceServiceLogInteractor }
    single { get<SpecialistApp>().verificationInteractor }
    single { get<SpecialistApp>().deviceInformationInteractor }
    single { get<SpecialistApp>().firmwareFilesInteractor }
    single { get<SpecialistApp>().alarmDeviceSettingsInteractor }
    single { get<SpecialistApp>().carsInteractor }
    single { get<SpecialistApp>().configurationInteractor }
    single { get<SpecialistApp>().localConfigurationInteractor }
    single { get<SpecialistApp>().fastMountInteractor }
    single { get<SpecialistApp>().mountPassportInteractor }
    single { get<SpecialistApp>().userManualInteractor }
    single { get<SpecialistApp>().feedbackInteractor }
    single { SpecialistInitializer(get(), get(), get(appScopeQualifier)) } bind AppStartup::class
    single<SpecialistSettingsStore> {
        SdkSpecialistSettingsStore(
            lazy {
                get<AppDeviceInformationInteractor>()
            },
            get<AppSettingsFactory>().create(BLE_TRANSFER_SETTINGS),
        )
    }
    single<SpecialistDeviceInformationProvider> {
        val store = getOrNull<AppStore>()
        val version = get<AppVersionProvider>().current()
        SpecialistDeviceInformationProvider {
            createSpecialistDeviceInformation().withAppVersion(version).forStore(store)
        }
    }
}
