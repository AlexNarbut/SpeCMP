package ru.alarmtrade.specmp.core.common

/** Язык готовых конфигураций автомобилей: сервер отдаёт каталог и конфигурации только на этом языке. */
enum class ConfigurationLanguage { EN, RU }

/** Настройки приложения для SDK спеца; реализацию даёт `core/specialist`. */
interface SpecialistSettingsStore {
    /** Сохранённый в SDK язык конфигураций (применяется сразу, без перезапуска); `null` — не прочитался. */
    suspend fun configurationLanguage(): ConfigurationLanguage?

    suspend fun saveConfigurationLanguage(language: ConfigurationLanguage): Response<Unit>

    /** «Безопасная передача по Bluetooth»: читается при каждом новом BLE-подключении, по умолчанию выключена. */
    fun bleSafeTransfer(): Boolean

    suspend fun saveBleSafeTransfer(enabled: Boolean): Response<Unit>
}
