package ru.alarmtrade.specmp.core.specialist

import com.russhwolf.settings.Settings
import ru.alarmtrade.common.app.interactors.appInformation.requests.SaveLanguageRequest
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.interactors.appDevice.AppDeviceInformationInteractor
import ru.alarmtrade.specmp.core.common.ConfigurationLanguage
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.SpecialistSettingsStore
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.specialist.mapper.toDomain
import ru.alarmtrade.specmp.core.specialist.mapper.toSdk
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse

/**
 * Язык конфигураций хранит SDK и сам подставляет во все запросы каталога и конфигураций; режим передачи BLE SDK
 * получает при подключении, поэтому он и настройки кнопок команд хранятся у приложения ([settings]).
 */
internal class SdkSpecialistSettingsStore(
    private val interactor: Lazy<AppDeviceInformationInteractor>,
    private val settings: Settings,
) : SpecialistSettingsStore {

    override suspend fun configurationLanguage(): ConfigurationLanguage? =
        (interactor.value.getCarConfigurationLanguageUseCase.execute() as? SpecialistResponse.Success)
            ?.value
            ?.toDomain()

    override suspend fun saveConfigurationLanguage(language: ConfigurationLanguage): Response<Unit> =
        interactor.value.saveCarConfigurationLanguageUseCase.execute(SaveLanguageRequest(language.toSdk()))
            .toResponse()
            .map { }

    override fun bleSafeTransfer(): Boolean = settings.getBoolean(BLE_SAFE_TRANSFER, false)

    override suspend fun saveBleSafeTransfer(enabled: Boolean): Response<Unit> =
        safeRun { settings.putBoolean(BLE_SAFE_TRANSFER, enabled) }

    override fun holdDuration(): HoldDuration =
        HoldDuration.entries.find { it.name == settings.getStringOrNull(HOLD_DURATION) } ?: HoldDuration.NORMAL

    override suspend fun saveHoldDuration(duration: HoldDuration): Response<Unit> =
        safeRun { settings.putString(HOLD_DURATION, duration.name) }

    override fun commandButtons(): List<String>? = settings.getStringOrNull(COMMAND_BUTTONS)?.split(BUTTON_SEPARATOR)

    override suspend fun saveCommandButtons(buttons: List<String>?): Response<Unit> = safeRun {
        if (buttons == null) {
            settings.remove(COMMAND_BUTTONS)
        } else {
            settings.putString(COMMAND_BUTTONS, buttons.joinToString(BUTTON_SEPARATOR))
        }
    }

    private companion object {
        const val BLE_SAFE_TRANSFER = "safe"
        const val HOLD_DURATION = "hold"
        const val COMMAND_BUTTONS = "buttons"
        const val BUTTON_SEPARATOR = ","
    }
}
