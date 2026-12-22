package ru.alarmtrade.specmp.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.koin.compose.koinInject
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.files.rememberImagePicker
import ru.alarmtrade.specmp.core.files.rememberTextFilePicker
import ru.alarmtrade.specmp.core.files.rememberTextFileSaver
import ru.alarmtrade.specmp.core.specialist.DeviceConnectionType
import ru.alarmtrade.specmp.core.specialist.supportedConnectionTypes
import ru.alarmtrade.specmp.core.ui.navigation.cmpBackTransition
import ru.alarmtrade.specmp.core.ui.navigation.cmpForwardTransition
import ru.alarmtrade.specmp.core.ui.navigation.cmpPredictiveBackTransition
import ru.alarmtrade.specmp.core.ui.navigation.currentRoute
import ru.alarmtrade.specmp.core.ui.navigation.navigateSafe
import ru.alarmtrade.specmp.core.ui.navigation.popSafe
import ru.alarmtrade.specmp.core.ui.navigation.replaceCurrent
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.feature.account.ui.presentation.avatar.AvatarChangeHost
import ru.alarmtrade.specmp.feature.account.ui.presentation.navigation.AccountNavGraph
import ru.alarmtrade.specmp.feature.account.ui.presentation.navigation.AccountRoute
import ru.alarmtrade.specmp.feature.advancedmount.presentation.navigation.AdvancedMountNavGraph
import ru.alarmtrade.specmp.feature.advancedmount.presentation.navigation.AdvancedMountRoute
import ru.alarmtrade.specmp.feature.advancedmount.presentation.screen.root.CanUpdateDialog
import ru.alarmtrade.specmp.feature.appearance.presentation.navigation.AppearanceEntry
import ru.alarmtrade.specmp.feature.appearance.presentation.navigation.AppearanceRoute
import ru.alarmtrade.specmp.feature.appsettings.presentation.navigation.AppSettingsEntry
import ru.alarmtrade.specmp.feature.appsettings.presentation.navigation.AppSettingsRoute
import ru.alarmtrade.specmp.feature.appupdate.presentation.navigation.AppUpdateEntry
import ru.alarmtrade.specmp.feature.appupdate.presentation.navigation.AppUpdateEntryPoint
import ru.alarmtrade.specmp.feature.appupdate.presentation.navigation.AppUpdateRoute
import ru.alarmtrade.specmp.feature.authstate.presentation.navigation.AuthStateNavGraph
import ru.alarmtrade.specmp.feature.authstate.presentation.screen.SessionCheckErrorScreen
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.CarCommunityMapsEntry
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.CarCommunityMapsRoute
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.CommunityMapEntry
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.CommunityMapRoute
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.CommunityMapsRoute
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.CommunityMapsTab
import ru.alarmtrade.specmp.feature.communitymaps.presentation.navigation.MapRequestRoute
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.navigation.ConfigurationEditor
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.navigation.ConfigurationPickerEntry
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.navigation.ConfiguratorEntry
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.navigation.ConfiguratorRoute
import ru.alarmtrade.specmp.feature.device.autostart.ui.presentation.screen.bypass.BypassLearningEntry
import ru.alarmtrade.specmp.feature.device.autostart.ui.presentation.screen.clone.CloneEntry
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanEntry
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.can.CanPanel
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.ClimateEntry
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.climate.ClimatePanel
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.fuel.FuelEntry
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.heater.HeaterEntry
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputsEntry
import ru.alarmtrade.specmp.feature.device.diagnostics.ui.presentation.screen.outputs.OutputsPanel
import ru.alarmtrade.specmp.feature.device.eventhistory.ui.presentation.screen.EventHistoryEntry
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareChannel
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.navigation.FirmwareBootGraph
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.screen.archive.FirmwareArchiveEntry
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.screen.archive.FirmwareArchiveRequest
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.screen.archive.FirmwareArchiveRoute
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.screen.update.UpdateProfile
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.displayFirmwareVersion
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.title
import ru.alarmtrade.specmp.feature.device.interaction.ui.presentation.host.DeviceExitTarget
import ru.alarmtrade.specmp.feature.device.interaction.ui.presentation.host.DeviceInteractionHost
import ru.alarmtrade.specmp.feature.device.interaction.ui.presentation.host.KeepContentOnLinkLoss
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.pairing.PairingEntry
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system.SystemDevicesEntry
import ru.alarmtrade.specmp.feature.device.presentation.core.platform.SettingsFileSaver
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.navigation.DeviceSelectionNavGraph
import ru.alarmtrade.specmp.feature.device.selection.ui.presentation.navigation.DeviceSelectionRoute
import ru.alarmtrade.specmp.feature.device.settings.domain.model.SettingsSource
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.navigation.ConfigurationEditorEntry
import ru.alarmtrade.specmp.feature.device.settings.ui.presentation.navigation.DeviceSettingsEntry
import ru.alarmtrade.specmp.feature.device.signallog.ui.presentation.screen.SignalLogEntry
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.model.CheckStateDiagnostics
import ru.alarmtrade.specmp.feature.device.state.ui.presentation.screen.CheckStateEntry
import ru.alarmtrade.specmp.feature.fastmount.ui.presentation.navigation.FastMountRoute
import ru.alarmtrade.specmp.feature.fastmount.ui.presentation.navigation.FastMountSelectionRoute
import ru.alarmtrade.specmp.feature.feedback.presentation.navigation.FeedbackEntry
import ru.alarmtrade.specmp.feature.feedback.presentation.navigation.FeedbackRoute
import ru.alarmtrade.specmp.feature.login.presentation.navigation.LoginNavGraph
import ru.alarmtrade.specmp.feature.main.presentation.model.MainNavigationTarget
import ru.alarmtrade.specmp.feature.main.presentation.navigation.MainNavGraph
import ru.alarmtrade.specmp.feature.main.presentation.navigation.MainRoute
import ru.alarmtrade.specmp.feature.main.presentation.screen.main.MainAvatarControl
import ru.alarmtrade.specmp.feature.mountpassport.presentation.navigation.MountPassportArchiveRoute
import ru.alarmtrade.specmp.feature.mountpassport.presentation.navigation.MountPassportEditorRoute
import ru.alarmtrade.specmp.feature.mountpassport.presentation.navigation.MountPassportReadRoute
import ru.alarmtrade.specmp.feature.mountpassport.presentation.navigation.MountPassportReadRouteSource
import ru.alarmtrade.specmp.feature.mountpassport.presentation.navigation.MountPassportUnitRoute
import ru.alarmtrade.specmp.feature.productinfo.presentation.navigation.ProductInfoEntry
import ru.alarmtrade.specmp.feature.productinfo.presentation.navigation.ProductInfoRoute
import ru.alarmtrade.specmp.feature.push.ui.presentation.navigation.PushRulesEntry
import ru.alarmtrade.specmp.feature.push.ui.presentation.navigation.PushRulesRoute
import ru.alarmtrade.specmp.feature.supportchat.presentation.navigation.SupportChatEntry
import ru.alarmtrade.specmp.feature.supportchat.presentation.navigation.SupportChatRoute
import ru.alarmtrade.specmp.feature.techrequests.presentation.navigation.TechRequestPrefill
import ru.alarmtrade.specmp.feature.techrequests.presentation.navigation.TechRequestsEntry
import ru.alarmtrade.specmp.feature.techrequests.presentation.navigation.TechRequestsRoute
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary
import ru.alarmtrade.specmp.feature.vehicle.domain.model.VehicleCatalog
import ru.alarmtrade.specmp.feature.vehicle.domain.model.VehicleDeviceFilter
import ru.alarmtrade.specmp.feature.vehicle.domain.model.VehicleDeviceType
import ru.alarmtrade.specmp.feature.vehicle.domain.model.fullName
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.navigation.VehicleSelectEntry
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.navigation.VehicleSelectMode
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.navigation.VehicleSelectRequest
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.navigation.VehicleSelectRoute
import ru.alarmtrade.specmp.filepicker.rememberAppFirmwareFilePicker
import ru.alarmtrade.specmp.filepicker.rememberSettingsFilePicker
import ru.alarmtrade.specmp.filepicker.rememberSettingsFileSaver
import ru.alarmtrade.specmp.filepicker.rememberSupportChatAttachmentFiles
import ru.alarmtrade.specmp.filepicker.rememberSupportChatFileOpener
import ru.alarmtrade.specmp.filepicker.rememberSupportChatFilePicker
import ru.alarmtrade.specmp.filepicker.rememberSupportChatFileSaver

private val navConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(MainRoute::class, MainRoute.serializer())
            subclass(SupportChatRoute::class, SupportChatRoute.serializer())
            subclass(TechRequestsRoute::class, TechRequestsRoute.serializer())
            subclass(FeedbackRoute::class, FeedbackRoute.serializer())
            subclass(AccountRoute::class, AccountRoute.serializer())
            subclass(ProductInfoRoute::class, ProductInfoRoute.serializer())
            subclass(AppUpdateRoute::class, AppUpdateRoute.serializer())
            subclass(DeviceSelectionRoute::class, DeviceSelectionRoute.serializer())
            subclass(AdvancedMountRoute::class, AdvancedMountRoute.serializer())
            subclass(SerialFirmwareRoute::class, SerialFirmwareRoute.serializer())
            subclass(FastMountSelectionRoute::class, FastMountSelectionRoute.serializer())
            subclass(FastMountRoute::class, FastMountRoute.serializer())
            subclass(VehicleSelectRoute::class, VehicleSelectRoute.serializer())
            subclass(CarCommunityMapsRoute::class, CarCommunityMapsRoute.serializer())
            subclass(CommunityMapRoute::class, CommunityMapRoute.serializer())
            subclass(CommunityMapsRoute::class, CommunityMapsRoute.serializer())
            subclass(MapRequestRoute::class, MapRequestRoute.serializer())
            subclass(ConfiguratorRoute::class, ConfiguratorRoute.serializer())
            subclass(AppSettingsRoute::class, AppSettingsRoute.serializer())
            subclass(AppearanceRoute::class, AppearanceRoute.serializer())
            subclass(PushRulesRoute::class, PushRulesRoute.serializer())
            subclass(FirmwareArchiveRoute::class, FirmwareArchiveRoute.serializer())
            subclass(MountPassportArchiveRoute::class, MountPassportArchiveRoute.serializer())
            subclass(MountPassportUnitRoute::class, MountPassportUnitRoute.serializer())
            subclass(MountPassportEditorRoute::class, MountPassportEditorRoute.serializer())
            subclass(MountPassportReadRoute::class, MountPassportReadRoute.serializer())
        }
    }
}

@Composable
fun AppNavigation(assistantTools: @Composable () -> Unit = {}) {
    AuthStateNavGraph(
        waitingState = { AppStartLoading() },
        noAuthState = {
            LoginNavGraph()
        },
        authedState = { AuthedNavGraph(assistantTools) },
        errorState = { onRetry ->
            SessionCheckErrorScreen(onRetry = onRetry)
        },
    )
}

@Composable
private fun AuthedNavGraph(assistantTools: @Composable () -> Unit) {
    val backStack = rememberNavBackStack(navConfig, MainRoute)
    PushOpenEffect(backStack)
    val isChatOnTop by remember(backStack) { derivedStateOf { backStack.lastOrNull() == SupportChatRoute } }
    ChatNotificationsEffect(isChatOnTop)

    NavDisplay(
        transitionSpec = cmpForwardTransition(),
        popTransitionSpec = cmpBackTransition(),
        predictivePopTransitionSpec = cmpPredictiveBackTransition(),
        backStack = backStack,
        onBack = { backStack.popSafe() },
        entryDecorators = listOf(
            // Дефолтный декоратор NavDisplay: без него не работает SavedStateHandle.
            rememberSaveableStateHolderNavEntryDecorator(),
            // Per-entry ViewModelStoreOwner: VM живёт ровно столько, сколько запись
            // бэкстека, и очищается при pop (см. docs/navigation.md).
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider<NavKey> {
            entry<MainRoute> { _ ->
                MainEntry(onNavigateToFeature = { target -> navigateFromMain(target, backStack) })
            }
            entry<SupportChatRoute> { _ ->
                SupportChatEntry(
                    onBack = { backStack.popSafe() },
                    onOpenTechRequest = { backStack.replaceCurrent(TechRequestsRoute(openForm = true)) },
                    filePicker = rememberSupportChatFilePicker(),
                    fileSaver = rememberSupportChatFileSaver(),
                    attachmentFiles = rememberSupportChatAttachmentFiles(),
                    fileOpener = rememberSupportChatFileOpener(),
                )
            }
            entry<TechRequestsRoute> { key ->
                TechRequestsEntry(
                    onBack = { backStack.popSafe() },
                    onConnectDevice = { backStack.navigateSafe(DeviceSelectionRoute) },
                    onOpenChat = { backStack.navigateSafe(SupportChatRoute) },
                    prefill = key.prefill,
                    openForm = key.openForm,
                )
            }
            entry<AccountRoute> { _ ->
                AccountNavGraph(onBack = { backStack.popSafe() }, imagePicker = rememberImagePicker(koinInject()))
            }
            entry<FeedbackRoute> { _ ->
                FeedbackEntry(onBack = { backStack.popSafe() })
            }
            entry<ProductInfoRoute> { key ->
                ProductInfoEntry(onBack = { backStack.popSafe() }, query = key.query, connectedId = key.connectedId)
            }
            entry<AppUpdateRoute> { key ->
                AppUpdateEntry(onBack = { backStack.popSafe() }, from = key.from, install = key.install)
            }
            entry<DeviceSelectionRoute> { _ ->
                DeviceSelectionNavGraph(
                    // Сессия создана — поиск заменяется flow работы с устройством:
                    // «Назад» из монтажа не возвращает в поиск.
                    onSessionCreate = { transport ->
                        backStack.replaceCurrent(
                            if (transport == ConnectionTransport.SERIAL) SerialFirmwareRoute else AdvancedMountRoute,
                        )
                    },
                    onClose = { backStack.popSafe() },
                    serialEnabled = true,
                )
            }
            entry<FastMountSelectionRoute> { _ ->
                DeviceSelectionNavGraph(
                    // Как в расширенном монтаже: «Назад» из мастера не возвращает в поиск.
                    onSessionCreate = { _ -> backStack.replaceCurrent(FastMountRoute) },
                    onClose = { backStack.popSafe() },
                    alarmsOnly = true,
                )
            }
            entry<FastMountRoute> { _ -> FastMountGraph(backStack) }
            entry<ConfiguratorRoute> { _ ->
                // С главной сессии блока нет — без «Записать в блок» (он — в разделе «Конфигуратор» монтажа).
                AppConfigurator(onExit = { backStack.popSafe() })
            }
            entry<AppSettingsRoute> { _ ->
                AppSettingsEntry(
                    onBack = { backStack.popSafe() },
                    onPushRules = { backStack.navigateSafe(PushRulesRoute) },
                    bleTransferAvailable = DeviceConnectionType.BLUETOOTH in supportedConnectionTypes(),
                    assistantTools = assistantTools,
                )
            }
            entry<AppearanceRoute> { _ -> AppearanceHome(onBack = { backStack.popSafe() }) }
            entry<PushRulesRoute> { _ -> PushRulesEntry(onBack = { backStack.popSafe() }) }
            entry<FirmwareArchiveRoute> { _ -> FirmwareArchiveHome(onBack = { backStack.popSafe() }) }
            entry<MountPassportArchiveRoute> { _ -> MountPassportArchiveHome(backStack) }
            entry<MountPassportUnitRoute> { key ->
                MountPassportUnitHome(systemId = key.systemId, backStack = backStack)
            }
            entry<MountPassportEditorRoute> { key ->
                MountPassportEditorHome(passportId = key.passportId, backStack = backStack)
            }
            entry<MountPassportReadRoute> { key -> MountPassportReadHome(route = key, backStack = backStack) }
            entry<VehicleSelectRoute> { key ->
                val view = key.request.mode == VehicleSelectMode.VIEW
                VehicleSelectEntry(
                    request = key.request,
                    // Только свой маршрут: повторное «Выбрать» не закроет экран под ним.
                    onPick = { if (backStack.currentRoute == key) backStack.popSafe() },
                    onBack = { backStack.popSafe() },
                    onOpenUserManual = backStack.communityMapOpener().takeIf { view },
                    onOpenAllUserManuals = backStack.carCommunityMapsOpener().takeIf { view },
                    onProposeUserManual = backStack.communityMapProposer().takeIf { view },
                )
            }
            entry<CarCommunityMapsRoute> { key ->
                CarCommunityMapsEntry(
                    route = key,
                    onBack = { backStack.popSafe() },
                    onOpenMap = backStack.communityMapOpener(),
                )
            }
            entry<CommunityMapRoute> { key -> CommunityMapEntry(route = key, onBack = { backStack.popSafe() }) }
            entry<CommunityMapsRoute> { key -> CommunityMapsHome(key, backStack) { backStack.popSafe() } }
            entry<MapRequestRoute> { key -> MapRequestHome(key) { backStack.popSafe() } }
            entry<AdvancedMountRoute> { _ -> AdvancedMountFlow(backStack) }
            entry<SerialFirmwareRoute> { _ -> SerialFirmwareHome(onExit = { backStack.popSafe() }) }
        },
    )
}

// Плоская таблица слотов графа монтажа; дробление её только запутает.
@Suppress("LongMethod")
@Composable
private fun AdvancedMountFlow(backStack: NavBackStack<NavKey>) {
    DeviceInteractionHost(
        onExit = { target ->
            when (target) {
                DeviceExitTarget.Back -> backStack.popSafe()
                DeviceExitTarget.DeviceSearch -> backStack.replaceCurrent(DeviceSelectionRoute)
            }
        },
        bootContent = { onExit ->
            FirmwareBootGraph(
                onExit = { onExit(DeviceExitTarget.Back) },
                archivePicker = koinInject(),
                filePicker = rememberAppFirmwareFilePicker(),
                vehiclePicker = { deviceName, onPick, onPickerBack ->
                    ArchiveVehiclePicker(deviceName, onPick, onPickerBack)
                },
                onExitToSearch = { onExit(DeviceExitTarget.DeviceSearch) },
            )
        },
    ) { device, onExit ->
        val firmwareBoot = remember { PendingFirmwareBoot() }
        AdvancedMountNavGraph(
            onExit = { onExit(DeviceExitTarget.Back) },
            onOpenSupportChat = { backStack.navigateSafe(SupportChatRoute) },
            onOpenProductInfo = { systemId ->
                backStack.navigateSafe(ProductInfoRoute(query = systemId.toString(), connectedId = systemId))
            },
            // Паспорта — в корневой навигации: обёртка блока не в композиции и не перекрывает считывание потерей
            // связи; считывание показывает обрыв само (остановка «Связь потеряна»).
            onOpenMountPassport = { systemId -> backStack.navigateSafe(MountPassportUnitRoute(systemId)) },
            firmwareCheck = { onBack -> AssistantFirmwareCheck(firmwareBoot, onBack) },
            settingsEditor = { onBack, onOpenFirmwareUpdate, focusSettingId, openLoad ->
                DeviceSettingsEditor(
                    onExit = onBack,
                    onOpenFirmwareUpdate = onOpenFirmwareUpdate,
                    focusSettingId = focusSettingId,
                    openLoadMenu = openLoad,
                )
            },
            configurator = { onBack, onOpenFirmwareUpdate ->
                AppConfigurator(
                    onExit = onBack,
                    deviceEditor = { load, onEditorBack ->
                        DeviceSettingsEditor(
                            onExit = onEditorBack,
                            onOpenFirmwareUpdate = onOpenFirmwareUpdate,
                            loadOnOpen = load,
                        )
                    },
                    deviceWriteLock = if (device.can?.isFactory == true) {
                        { onDismiss -> CanUpdateDialog(onUpdate = onOpenFirmwareUpdate, onDismiss = onDismiss) }
                    } else {
                        null
                    },
                )
            },
            bypassLearning = { onBack, onOpenClone ->
                BypassLearningEntry(
                    onBack = onBack,
                    onOpenClone = onOpenClone,
                    onOpenTechRequest = backStack.techRequestOpener(),
                )
            },
            clone = { fromBypass, onBack ->
                CloneEntry(
                    fromBypass = fromBypass,
                    onBack = onBack,
                    onOpenTechRequest = backStack.techRequestOpener(),
                )
            },
            checkState = { onBack, diagnostics, onOpenFirmwareUpdate ->
                val panels = remember(diagnostics, onOpenFirmwareUpdate) {
                    if (diagnostics) checkStateDiagnostics(onOpenFirmwareUpdate) else null
                }
                CheckStateEntry(onBack = onBack, diagnostics = panels)
            },
            signalLog = { onBack -> SignalLogHome(onBack) },
            eventHistory = { onBack -> EventHistoryHome(onBack) },
            climate = { onBack, onOpenFirmwareUpdate ->
                ClimateEntry(onBack = onBack, onOpenFirmwareUpdate = onOpenFirmwareUpdate)
            },
            canDiagnostics = { onBack, onOpenFirmwareUpdate ->
                CanEntry(onBack = onBack, onOpenFirmwareUpdate = onOpenFirmwareUpdate)
            },
            outputsDiagnostics = { onBack, onOpenFirmwareUpdate ->
                OutputsEntry(onBack = onBack, onOpenFirmwareUpdate = onOpenFirmwareUpdate)
            },
            heater = { onBack -> HeaterEntry(onBack = onBack) },
            fuelCalibration = { onBack -> FuelEntry(onBack = onBack) },
            systemDevices = { onBack, onOpenPairing ->
                SystemDevicesEntry(
                    onBack = onBack,
                    onOpenPairing = onOpenPairing,
                    onOpenDeviceSearch = { onExit(DeviceExitTarget.DeviceSearch) },
                    keepContentOnLinkLoss = { KeepContentOnLinkLoss() },
                )
            },
            dynamicDevices = { onBack, onOpenSystemDevices ->
                PairingEntry(onBack = onBack, onOpenSystemDevices = onOpenSystemDevices)
            },
            vehicles = { onBack ->
                DeviceVehicles(
                    device = device,
                    onBack = onBack,
                    onOpenUserManual = backStack.communityMapOpener(),
                    onOpenAllUserManuals = backStack.carCommunityMapsOpener(),
                    onProposeUserManual = backStack.communityMapProposer(),
                )
            },
            // Блок здесь подключён — кнопка «Подключить блок» не показывается.
            techRequests = { onBack ->
                TechRequestsEntry(
                    onBack = onBack,
                    onConnectDevice = {},
                    onOpenChat = { backStack.navigateSafe(SupportChatRoute) },
                )
            },
            communityMaps = { onBack ->
                CommunityMapsHome(CommunityMapsRoute(CommunityMapsTab.REQUESTS), backStack, onBack)
            },
            assistant = { onBack, onOpenSection, onOpenSettings ->
                AdvancedMountAssistant(
                    device = device,
                    firmwareBoot = firmwareBoot,
                    onBack = onBack,
                    onOpenSection = onOpenSection,
                    onOpenSettings = onOpenSettings,
                    onOpenProductInfo = { target ->
                        backStack.navigateSafe(ProductInfoRoute(target.query, target.connectedId))
                    },
                    onOpenMountPassport = { passportId ->
                        backStack.navigateSafe(
                            if (passportId == null) {
                                MountPassportReadRoute(MountPassportReadRouteSource.AdvancedMount)
                            } else {
                                MountPassportEditorRoute(passportId)
                            },
                        )
                    },
                ) {
                    backStack.navigateSafe(TechRequestsRoute(TechRequestPrefill(origin = null, text = "")))
                }
            },
            resumeAssistantTitle = rememberAssistantResume(device),
        )
    }
}

@Composable
private fun DeviceVehicles(
    device: AlarmDevice,
    onBack: () -> Unit,
    onOpenUserManual: (Int) -> Unit,
    onOpenAllUserManuals: (CarSummary) -> Unit,
    onProposeUserManual: (CarSummary) -> Unit,
) {
    var archiveCanCode by rememberSaveable { mutableStateOf<String?>(null) }
    val canCode = archiveCanCode
    if (canCode == null) {
        VehicleSelectEntry(
            request = VehicleSelectRequest(
                mode = VehicleSelectMode.VIEW,
                catalog = VehicleCatalog.ALL,
                device = VehicleDeviceFilter.Device(device.systemName),
                firmwareCanCode = device.can?.code,
            ),
            onPick = {},
            onBack = onBack,
            onOpenFirmwareArchive = { archiveCanCode = it },
            onOpenUserManual = onOpenUserManual,
            onOpenAllUserManuals = onOpenAllUserManuals,
            onProposeUserManual = onProposeUserManual,
        )
    } else {
        // Архив поверх справочника: «назад» возвращает к карточке автомобиля, а не закрывает раздел.
        NavigationBackHandler(
            state = rememberNavigationEventState(NavigationEventInfo.None),
            onBackCompleted = { archiveCanCode = null },
        )
        FirmwareArchiveEntry(
            request = FirmwareArchiveRequest(
                moduleId = null,
                channel = FirmwareChannel.RELEASE,
                installedVersion = device.displayFirmwareVersion,
                deviceTitle = device.title,
                profile = UpdateProfile.Main,
                deviceName = device.systemName,
                canCode = canCode,
                viewOnly = true,
                deviceCanCode = device.can?.takeUnless { it.isFactory }?.code?.takeIf { it.isNotBlank() },
                deviceCanVersion = device.can?.takeUnless { it.isFactory }?.version,
                deviceCanProfile = device.can?.takeUnless { it.isFactory }?.firmwareVersion,
            ),
            onPick = {},
            onBack = { archiveCanCode = null },
            vehiclePicker = { deviceName, onPick, onPickerBack ->
                ArchiveVehiclePicker(deviceName, onPick, onPickerBack)
            },
        )
    }
}

@Composable
private fun AppConfigurator(
    onExit: () -> Unit,
    deviceEditor: (@Composable (load: SettingsSource, onBack: () -> Unit) -> Unit)? = null,
    deviceWriteLock: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    ConfiguratorEntry(
        onExit = onExit,
        vehiclePicker = { catalog, deviceName, canCode, onPick, onPickerBack ->
            ConfiguratorVehicles(catalog, deviceName, onPick, onPickerBack, canCode)
        },
        editor = configuratorEditor,
        filePicker = rememberSettingsFilePicker(),
        fileSaver = rememberSettingsFileSaver(),
        deviceEditor = deviceEditor,
        deviceWriteLock = deviceWriteLock,
    )
}

internal val configuratorEditor: ConfigurationEditor =
    { source, fileSaver, onOpenConfiguration, onSwitch, onWriteToDevice, onExit, savedNotice ->
        ConfiguratorEditor(source, fileSaver, onOpenConfiguration, onSwitch, onWriteToDevice, onExit, savedNotice)
    }

@Composable
private fun ConfiguratorEditor(
    source: SettingsSource,
    fileSaver: SettingsFileSaver,
    onOpenConfiguration: (SettingsSource.LocalConfiguration) -> Unit,
    onSwitchToConfiguration: (SettingsSource.LocalConfiguration) -> Unit,
    onWriteToDevice: ((SettingsSource) -> Unit)?,
    onExit: () -> Unit,
    savedNotice: Boolean,
) {
    ConfigurationEditorEntry(
        source = source,
        onExit = onExit,
        vehiclePicker = { deviceName, onPick, onPickerBack ->
            ConfiguratorVehicles(VehicleCatalog.ALL, deviceName, onPick, onPickerBack)
        },
        fileSaver = fileSaver,
        onOpenConfiguration = onOpenConfiguration,
        onWriteToDevice = onWriteToDevice,
        onSwitchToConfiguration = onSwitchToConfiguration,
        savedNotice = savedNotice,
    )
}

@Composable
private fun DeviceSettingsEditor(
    onExit: () -> Unit,
    onOpenFirmwareUpdate: () -> Unit,
    loadOnOpen: SettingsSource? = null,
    focusSettingId: Int? = null,
    openLoadMenu: Boolean = false,
) {
    DeviceSettingsEntry(
        onExit = onExit,
        onOpenFirmwareUpdate = onOpenFirmwareUpdate,
        vehiclePicker = { deviceName, onPick, onPickerBack ->
            ConfiguratorVehicles(VehicleCatalog.ALL, deviceName, onPick, onPickerBack)
        },
        configurationPicker = { request, onPick, onOpenFirmware, onPickerBack ->
            ConfigurationPickerEntry(
                request = request,
                onPick = onPick,
                onOpenFirmwareUpdate = onOpenFirmware,
                onBack = onPickerBack,
                vehiclePicker = { catalog, deviceName, canCode, onCarPick, onCarBack ->
                    ConfiguratorVehicles(catalog, deviceName, onCarPick, onCarBack, canCode)
                },
                editor = configuratorEditor,
                fileSaver = rememberSettingsFileSaver(),
            )
        },
        filePicker = rememberSettingsFilePicker(),
        fileSaver = rememberSettingsFileSaver(),
        loadOnOpen = loadOnOpen,
        focusSettingId = focusSettingId,
        openLoadMenu = openLoadMenu,
    )
}

@Composable
internal fun ConfiguratorVehicles(
    catalog: VehicleCatalog,
    deviceName: String?,
    onPick: (CarSummary) -> Unit,
    onBack: () -> Unit,
    firmwareCanCode: String? = null,
) {
    VehicleSelectEntry(
        request = VehicleSelectRequest(
            mode = VehicleSelectMode.PICK,
            catalog = catalog,
            device = deviceName?.let { VehicleDeviceFilter.Device(it) }
                ?: VehicleDeviceFilter.Type(VehicleDeviceType.ALARM).takeIf {
                    catalog == VehicleCatalog.WITH_CONFIGURATIONS
                },
            firmwareCanCode = firmwareCanCode,
        ),
        onPick = onPick,
        onBack = onBack,
    )
}

@Composable
internal fun ArchiveVehiclePicker(
    deviceName: String?,
    onPick: (canCode: String, carTitle: String, carImageUrl: String?) -> Unit,
    onBack: () -> Unit,
) {
    VehicleSelectEntry(
        request = VehicleSelectRequest(
            mode = VehicleSelectMode.PICK,
            catalog = VehicleCatalog.ALL,
            device = deviceName?.let { VehicleDeviceFilter.Device(it) },
        ),
        onPick = { car ->
            onPick(car.canCode, car.fullName(), car.imageUrl)
        },
        onBack = onBack,
    )
}

private fun navigateFromMain(target: MainNavigationTarget, backStack: NavBackStack<NavKey>) {
    when (target) {
        MainNavigationTarget.QuickMount -> backStack.navigateSafe(FastMountSelectionRoute)

        MainNavigationTarget.AdvancedMount -> backStack.navigateSafe(DeviceSelectionRoute)

        MainNavigationTarget.Configurator -> backStack.navigateSafe(ConfiguratorRoute)

        MainNavigationTarget.FirmwareArchive -> backStack.navigateSafe(FirmwareArchiveRoute)

        MainNavigationTarget.Cars -> backStack.navigateSafe(
            VehicleSelectRoute(VehicleSelectRequest(VehicleSelectMode.VIEW, VehicleCatalog.ALL, device = null)),
        )

        MainNavigationTarget.TechRequests -> backStack.navigateSafe(TechRequestsRoute(openForm = true))

        else -> mainToolRoute(target)?.let { backStack.navigateSafe(it) }
    }
}

private fun mainToolRoute(target: MainNavigationTarget): NavKey? = when (target) {
    MainNavigationTarget.CommunityMaps -> CommunityMapsRoute(CommunityMapsTab.REQUESTS)

    MainNavigationTarget.ProductInfo -> ProductInfoRoute()

    MainNavigationTarget.MountPassports -> MountPassportArchiveRoute

    MainNavigationTarget.Settings -> AppSettingsRoute

    MainNavigationTarget.Appearance -> AppearanceRoute

    MainNavigationTarget.Feedback -> FeedbackRoute

    MainNavigationTarget.Account -> AccountRoute

    MainNavigationTarget.AppUpdate,
    MainNavigationTarget.AppUpdatePrompt,
    MainNavigationTarget.AppUpdateInstall,
    -> appUpdateRoute(target)

    else -> null
}

private fun appUpdateRoute(target: MainNavigationTarget): AppUpdateRoute = when (target) {
    MainNavigationTarget.AppUpdatePrompt -> AppUpdateRoute(AppUpdateEntryPoint.PROMPT)
    MainNavigationTarget.AppUpdateInstall -> AppUpdateRoute(AppUpdateEntryPoint.PROMPT, install = true)
    else -> AppUpdateRoute(AppUpdateEntryPoint.MENU)
}

@Composable
private fun AppearanceHome(onBack: () -> Unit) {
    val dispatchers = koinInject<AppDispatchers>()
    AppearanceEntry(
        onBack = onBack,
        filePicker = rememberTextFilePicker(dispatchers),
        fileSaver = rememberTextFileSaver(dispatchers),
    )
}

/** Лог остаётся рабочим без связи (видны сохранённые строки, отправка и файл) — оверлей потери связи не нужен. */
@Composable
private fun SignalLogHome(onBack: () -> Unit) {
    KeepContentOnLinkLoss()
    val dispatchers = koinInject<AppDispatchers>()
    SignalLogEntry(onBack = onBack, fileSaver = rememberTextFileSaver(dispatchers))
}

/** Без связи список остаётся на экране с плашкой и перечитывается после возврата связи — оверлей не нужен. */
@Composable
private fun EventHistoryHome(onBack: () -> Unit) {
    KeepContentOnLinkLoss()
    EventHistoryEntry(onBack = onBack)
}

@Composable
private fun AppStartLoading() {
    CmpBox(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        CmpCircularProgressIndicator()
    }
}

/** «Заявка на техпомощь» из сценария (обход, Clone): экран заявок поверх, сессия с блоком остаётся открытой. */
internal fun NavBackStack<NavKey>.techRequestOpener(): (origin: String, text: String) -> Unit = { origin, text ->
    navigateSafe(TechRequestsRoute(TechRequestPrefill(origin, text)))
}

/** Народная карта поверх текущего экрана (карточка авто в справочнике и в расширенном монтаже). */
internal fun NavBackStack<NavKey>.communityMapOpener(): (Int) -> Unit = { id -> navigateSafe(CommunityMapRoute(id)) }

private fun NavBackStack<NavKey>.carCommunityMapsOpener(): (CarSummary) -> Unit =
    { car -> navigateSafe(CarCommunityMapsRoute.of(car)) }

/** Главный экран: смена аватара в шторке — хост из `feature/account-ui` через слот `MainNavGraph`. */
@Composable
private fun MainEntry(onNavigateToFeature: (MainNavigationTarget) -> Unit) {
    val imagePicker = rememberImagePicker(koinInject())
    MainNavGraph(
        onNavigateToFeature = onNavigateToFeature,
        avatarSlot = { content ->
            AvatarChangeHost(imagePicker = imagePicker) { photo ->
                content(MainAvatarControl(photo.onClick, photo.isUploading, photo.error, photo.onErrorDismiss))
            }
        },
    )
}

private fun checkStateDiagnostics(onOpenFirmwareUpdate: () -> Unit) = CheckStateDiagnostics(
    climate = { modifier, _ -> ClimatePanel(onOpenFirmwareUpdate = onOpenFirmwareUpdate, modifier = modifier) },
    can = { modifier, compactHeader ->
        CanPanel(onOpenFirmwareUpdate = onOpenFirmwareUpdate, modifier = modifier, compactHeader = compactHeader)
    },
    outputs = { modifier, compactHeader ->
        OutputsPanel(onOpenFirmwareUpdate = onOpenFirmwareUpdate, modifier = modifier, compactHeader = compactHeader)
    },
)
