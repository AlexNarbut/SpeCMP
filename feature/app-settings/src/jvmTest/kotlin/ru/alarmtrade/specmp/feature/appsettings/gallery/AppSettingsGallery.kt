package ru.alarmtrade.specmp.feature.appsettings.gallery

import java.io.File
import kotlin.test.Test
import ru.alarmtrade.specmp.core.common.ConfigurationLanguage
import ru.alarmtrade.specmp.core.localization.AppLocale
import ru.alarmtrade.specmp.feature.appsettings.presentation.screen.settings.AppSettingsActions
import ru.alarmtrade.specmp.feature.appsettings.presentation.screen.settings.AppSettingsDialog
import ru.alarmtrade.specmp.feature.appsettings.presentation.screen.settings.AppSettingsScreen
import ru.alarmtrade.specmp.feature.appsettings.presentation.screen.settings.AppSettingsState

/** Состояния экрана «Настройки» по макету `.ai-design/settings-sections/`; PNG — в `build/state-gallery/appsettings`. */
class AppSettingsGallery {

    private val outDir = File("build/state-gallery/appsettings")
    private val actions = AppSettingsActions({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
    private val initial = AppSettingsState(
        current = AppLocale.Russian,
        configurationLanguage = ConfigurationLanguage.RU,
        bleTransferAvailable = true,
    )

    private fun render(name: String, state: AppSettingsState) = StateGallery.render(outDir, name) {
        AppSettingsScreen(state = state, actions = actions)
    }

    @Test
    fun safeTransferOff() = render("01-safe-transfer-off", initial)

    @Test
    fun safeTransferOn() = render("02-safe-transfer-on", initial.copy(bleSafeTransfer = true))

    @Test
    fun safeTransferConfirm() = render(
        "03-safe-transfer-confirm",
        initial.copy(dialog = AppSettingsDialog.BLE_SAFE_TRANSFER_CONFIRM),
    )

    @Test
    fun withoutBluetooth() = render("04-without-bluetooth", initial.copy(bleTransferAvailable = false))
}
