package ru.alarmtrade.specmp.core.testing

import ru.alarmtrade.specmp.core.common.ConfigurationLanguage
import ru.alarmtrade.specmp.core.common.HoldDuration
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.SpecialistSettingsStore

class FakeSpecialistSettingsStore(
    var configurationLanguage: ConfigurationLanguage? = ConfigurationLanguage.RU,
    var bleSafeTransfer: Boolean = false,
    var holdDuration: HoldDuration = HoldDuration.NORMAL,
    var commandButtons: List<String>? = null,
) : SpecialistSettingsStore {
    var configurationLanguageSaveResponse: Response<Unit> = Response.Success(Unit)
    var bleSafeTransferSaveResponse: Response<Unit> = Response.Success(Unit)
    var holdDurationSaveResponse: Response<Unit> = Response.Success(Unit)
    var commandButtonsSaveResponse: Response<Unit> = Response.Success(Unit)

    override suspend fun configurationLanguage(): ConfigurationLanguage? = configurationLanguage

    override suspend fun saveConfigurationLanguage(language: ConfigurationLanguage): Response<Unit> {
        if (configurationLanguageSaveResponse is Response.Success) configurationLanguage = language
        return configurationLanguageSaveResponse
    }

    override fun bleSafeTransfer(): Boolean = bleSafeTransfer

    override suspend fun saveBleSafeTransfer(enabled: Boolean): Response<Unit> {
        if (bleSafeTransferSaveResponse is Response.Success) bleSafeTransfer = enabled
        return bleSafeTransferSaveResponse
    }

    override fun holdDuration(): HoldDuration = holdDuration

    override suspend fun saveHoldDuration(duration: HoldDuration): Response<Unit> {
        if (holdDurationSaveResponse is Response.Success) holdDuration = duration
        return holdDurationSaveResponse
    }

    override fun commandButtons(): List<String>? = commandButtons

    override suspend fun saveCommandButtons(buttons: List<String>?): Response<Unit> {
        if (commandButtonsSaveResponse is Response.Success) commandButtons = buttons
        return commandButtonsSaveResponse
    }
}
