package ru.alarmtrade.specmp.feature.advancedmount.presentation.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import ru.alarmtrade.specmp.core.ui.navigation.cmpBackTransition
import ru.alarmtrade.specmp.core.ui.navigation.cmpForwardTransition
import ru.alarmtrade.specmp.core.ui.navigation.cmpPredictiveBackTransition
import ru.alarmtrade.specmp.core.ui.navigation.navigateSafe
import ru.alarmtrade.specmp.core.ui.navigation.popSafe
import ru.alarmtrade.specmp.core.ui.navigation.replaceCurrent
import ru.alarmtrade.specmp.feature.advancedmount.presentation.model.MountExtra
import ru.alarmtrade.specmp.feature.advancedmount.presentation.model.MountSection
import ru.alarmtrade.specmp.feature.advancedmount.presentation.screen.root.AdvancedMountRootScreen
import ru.alarmtrade.specmp.feature.advancedmount.presentation.screen.section.ExtraStubScreen
import ru.alarmtrade.specmp.feature.advancedmount.presentation.screen.section.SectionStubScreen

@Serializable
@SerialName("advanced-mount.AdvancedMountRoute")
data object AdvancedMountRoute : NavKey

@Serializable
@SerialName("advanced-mount.AdvancedMountRootRoute")
internal data object AdvancedMountRootRoute : NavKey

@Serializable
@SerialName("advanced-mount.AdvancedMountSectionRoute")
internal data class AdvancedMountSectionRoute(
    val section: MountSection,
    val deviceTitle: String,
    val fromBypass: Boolean = false,
    val focusSettingId: Int? = null,
    val openLoad: Boolean = false,
    val checkStateDiagnostics: Boolean = false,
) : NavKey

@Serializable
@SerialName("advanced-mount.AdvancedMountExtraRoute")
internal data class AdvancedMountExtraRoute(val extra: MountExtra, val deviceTitle: String) : NavKey

private val navConfig = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(AdvancedMountRootRoute::class, AdvancedMountRootRoute.serializer())
            subclass(AdvancedMountSectionRoute::class, AdvancedMountSectionRoute.serializer())
            subclass(AdvancedMountExtraRoute::class, AdvancedMountExtraRoute.serializer())
        }
    }
}

/**
 * При потере связи граф остаётся в композиции под экраном дисконнекта: после переподключения — тот же экран.
 * Загрузчик убирает граф из композиции: [resumeAssistantTitle] (заголовок блока) — стек начнётся с ассистента.
 */
// Сложность — плоская таблица `when` раздел → слот экрана; дробление её только запутает.
@Suppress("CyclomaticComplexMethod")
@Composable
fun AdvancedMountNavGraph(
    onExit: () -> Unit,
    onOpenSupportChat: () -> Unit,
    onOpenProductInfo: (systemId: Long) -> Unit,
    onOpenMountPassport: (systemId: Long) -> Unit,
    firmwareCheck: @Composable (onBack: () -> Unit) -> Unit,
    settingsEditor: @Composable (
        onBack: () -> Unit,
        onOpenFirmwareUpdate: () -> Unit,
        focusSettingId: Int?,
        openLoad: Boolean,
    ) -> Unit,
    configurator: @Composable (onBack: () -> Unit, onOpenFirmwareUpdate: () -> Unit) -> Unit,
    bypassLearning: @Composable (onBack: () -> Unit, onOpenClone: () -> Unit) -> Unit,
    clone: @Composable (fromBypass: Boolean, onBack: () -> Unit) -> Unit,
    checkState: @Composable (onBack: () -> Unit, diagnostics: Boolean, onOpenFirmwareUpdate: () -> Unit) -> Unit,
    eventHistory: @Composable (onBack: () -> Unit) -> Unit,
    signalLog: @Composable (onBack: () -> Unit) -> Unit,
    climate: @Composable (onBack: () -> Unit, onOpenFirmwareUpdate: () -> Unit) -> Unit,
    canDiagnostics: @Composable (onBack: () -> Unit, onOpenFirmwareUpdate: () -> Unit) -> Unit,
    outputsDiagnostics: @Composable (onBack: () -> Unit, onOpenFirmwareUpdate: () -> Unit) -> Unit,
    heater: @Composable (onBack: () -> Unit) -> Unit,
    fuelCalibration: @Composable (onBack: () -> Unit) -> Unit,
    systemDevices: @Composable (onBack: () -> Unit, onOpenPairing: () -> Unit) -> Unit,
    dynamicDevices: @Composable (onBack: () -> Unit, onOpenSystemDevices: () -> Unit) -> Unit,
    vehicles: @Composable (onBack: () -> Unit) -> Unit,
    techRequests: @Composable (onBack: () -> Unit) -> Unit,
    communityMaps: @Composable (onBack: () -> Unit) -> Unit,
    assistant: @Composable (
        onBack: () -> Unit,
        onOpenSection: (MountSection) -> Unit,
        onOpenSettings: (focusSettingId: Int?, openLoad: Boolean) -> Unit,
    ) -> Unit,
    resumeAssistantTitle: String? = null,
) {
    val backStack = rememberAdvancedMountBackStack(resumeAssistantTitle)

    NavDisplay(
        transitionSpec = cmpForwardTransition(),
        popTransitionSpec = cmpBackTransition(),
        predictivePopTransitionSpec = cmpPredictiveBackTransition(),
        backStack = backStack,
        modifier = Modifier.fillMaxSize(),
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        onBack = {
            if (!backStack.popSafe()) onExit()
        },
        entryProvider = entryProvider<NavKey> {
            entry<AdvancedMountRootRoute> { _ ->
                AdvancedMountRootScreen(
                    onSectionClick = { section, title, diagnostics ->
                        backStack.navigateSafe(
                            AdvancedMountSectionRoute(section, title, checkStateDiagnostics = diagnostics),
                        )
                    },
                    onExtraClick = { extra, title -> backStack.navigateSafe(AdvancedMountExtraRoute(extra, title)) },
                    onOpenSupportChat = onOpenSupportChat,
                    onOpenProductInfo = onOpenProductInfo,
                    onOpenMountPassport = onOpenMountPassport,
                    onBack = onExit,
                )
            }
            entry<AdvancedMountSectionRoute> { key ->
                when (key.section) {
                    MountSection.FIRMWARE_UPDATE -> firmwareCheck { backStack.popSafe() }

                    MountSection.SETTINGS -> settingsEditor(
                        { backStack.popSafe() },
                        {
                            backStack.replaceCurrent(
                                AdvancedMountSectionRoute(MountSection.FIRMWARE_UPDATE, key.deviceTitle),
                            )
                        },
                        key.focusSettingId,
                        key.openLoad,
                    )

                    MountSection.ASSISTANT -> assistant(
                        { backStack.popSafe() },
                        { section ->
                            if (section == MountSection.SUPPORT_CHAT) {
                                onOpenSupportChat()
                            } else {
                                backStack.navigateSafe(AdvancedMountSectionRoute(section, key.deviceTitle))
                            }
                        },
                        { focusSettingId, openLoad ->
                            backStack.navigateSafe(
                                AdvancedMountSectionRoute(
                                    MountSection.SETTINGS,
                                    key.deviceTitle,
                                    focusSettingId = focusSettingId,
                                    openLoad = openLoad,
                                ),
                            )
                        },
                    )

                    MountSection.CONFIGURATOR -> configurator({ backStack.popSafe() }) {
                        backStack.replaceCurrent(
                            AdvancedMountSectionRoute(MountSection.FIRMWARE_UPDATE, key.deviceTitle),
                        )
                    }

                    MountSection.BYPASS_LEARNING -> bypassLearning({ backStack.popSafe() }) {
                        backStack.navigateSafe(
                            AdvancedMountSectionRoute(MountSection.CLONE, key.deviceTitle, fromBypass = true),
                        )
                    }

                    MountSection.CLONE -> clone(key.fromBypass) { backStack.popSafe() }

                    MountSection.CHECK_STATE -> checkState({ backStack.popSafe() }, key.checkStateDiagnostics) {
                        backStack.openFirmwareUpdate(key)
                    }

                    MountSection.EVENT_HISTORY -> eventHistory { backStack.popSafe() }

                    MountSection.SIGNAL_LOG -> signalLog { backStack.popSafe() }

                    MountSection.CLIMATE -> climate({ backStack.popSafe() }) { backStack.openFirmwareUpdate(key) }

                    MountSection.CAN_DIAGNOSTICS -> canDiagnostics({ backStack.popSafe() }) {
                        backStack.openFirmwareUpdate(key)
                    }

                    MountSection.OUTPUTS_DIAGNOSTICS -> outputsDiagnostics({ backStack.popSafe() }) {
                        backStack.openFirmwareUpdate(key)
                    }

                    MountSection.HEATER -> heater { backStack.popSafe() }

                    MountSection.FUEL_CALIBRATION -> fuelCalibration { backStack.popSafe() }

                    MountSection.SYSTEM_DEVICES, MountSection.DYNAMIC_DEVICES ->
                        PeripheralsSection(key, backStack, systemDevices, dynamicDevices)

                    MountSection.VEHICLES -> vehicles { backStack.popSafe() }

                    MountSection.TECH_REQUESTS -> techRequests { backStack.popSafe() }

                    MountSection.COMMUNITY_MAPS -> communityMaps { backStack.popSafe() }

                    else -> SectionStubScreen(section = key.section, deviceTitle = key.deviceTitle, onBack = {
                        backStack.popSafe()
                    })
                }
            }
            entry<AdvancedMountExtraRoute> { key ->
                ExtraStubScreen(extra = key.extra, deviceTitle = key.deviceTitle, onBack = { backStack.popSafe() })
            }
        },
    )
}

/** Из раздела диагностики «Проверить прошивку» — поверх раздела: «Назад» возвращает к диагностике. */
private fun NavBackStack<NavKey>.openFirmwareUpdate(from: AdvancedMountSectionRoute) {
    navigateSafe(AdvancedMountSectionRoute(MountSection.FIRMWARE_UPDATE, from.deviceTitle))
}

/** «Устройства системы» и «Приживление»: переходы между ними заменяют экран — стек не растёт от переключений. */
@Composable
private fun PeripheralsSection(
    key: AdvancedMountSectionRoute,
    backStack: NavBackStack<NavKey>,
    systemDevices: @Composable (onBack: () -> Unit, onOpenPairing: () -> Unit) -> Unit,
    dynamicDevices: @Composable (onBack: () -> Unit, onOpenSystemDevices: () -> Unit) -> Unit,
) {
    val onBack: () -> Unit = { backStack.popSafe() }
    if (key.section == MountSection.SYSTEM_DEVICES) {
        systemDevices(onBack) {
            backStack.replaceCurrent(AdvancedMountSectionRoute(MountSection.DYNAMIC_DEVICES, key.deviceTitle))
        }
    } else {
        dynamicDevices(onBack) {
            backStack.replaceCurrent(AdvancedMountSectionRoute(MountSection.SYSTEM_DEVICES, key.deviceTitle))
        }
    }
}

@Composable
private fun rememberAdvancedMountBackStack(resumeAssistantTitle: String?): NavBackStack<NavKey> =
    if (resumeAssistantTitle == null) {
        rememberNavBackStack(navConfig, AdvancedMountRootRoute)
    } else {
        rememberNavBackStack(
            navConfig,
            AdvancedMountRootRoute,
            AdvancedMountSectionRoute(MountSection.ASSISTANT, resumeAssistantTitle),
        )
    }
