package ru.alarmtrade.specmp.core.specialist

import com.russhwolf.settings.Settings
import ru.alarmtrade.common.app.interactors.appInformation.requests.SaveLanguageRequest
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.interactors.appDevice.AppDeviceInformationInteractor
import ru.alarmtrade.specmp.core.common.ConfigurationLanguage
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.SpecialistSettingsStore
import ru.alarmtrade.specmp.core.common.map
import ru.alarmtrade.specmp.core.common.safeRun
import ru.alarmtrade.specmp.core.specialist.mapper.toDomain
import ru.alarmtrade.specmp.core.specialist.mapper.toSdk
import ru.alarmtrade.specmp.core.specialist.sdk.toResponse

/**
 * Язык конфигураций хранит SDK и сам подставляет во все запросы каталога и конфигураций; режим передачи BLE SDK
 * получает при подключении, поэтому хранится у приложения ([settings]).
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

    private companion object {
        const val BLE_SAFE_TRANSFER = "safe"
    }
}
