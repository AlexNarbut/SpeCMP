package ru.alarmtrade.specmp.core.common

/** Язык готовых конфигураций автомобилей: сервер отдаёт каталог и конфигурации только на этом языке. */
enum class ConfigurationLanguage { EN, RU }

private const val SHORT_HOLD_MILLIS = 500L
private const val NORMAL_HOLD_MILLIS = 1_000L
private const val LONG_HOLD_MILLIS = 1_500L

/** Сколько держать кнопку команды блоку, чтобы она сработала. */
enum class HoldDuration(val millis: Long) {
    SHORT(SHORT_HOLD_MILLIS),
    NORMAL(NORMAL_HOLD_MILLIS),
    LONG(LONG_HOLD_MILLIS),
}

/** Настройки приложения для работы с блоком и SDK спеца; реализацию даёт `core/specialist`. */
interface SpecialistSettingsStore {
    /** Сохранённый в SDK язык конфигураций (применяется сразу, без перезапуска); `null` — не прочитался. */
    suspend fun configurationLanguage(): ConfigurationLanguage?

    suspend fun saveConfigurationLanguage(language: ConfigurationLanguage): Response<Unit>

    /** «Безопасная передача по Bluetooth»: читается при каждом новом BLE-подключении, по умолчанию выключена. */
    fun bleSafeTransfer(): Boolean

    suspend fun saveBleSafeTransfer(enabled: Boolean): Response<Unit>

    /** Удержание кнопок команд: читается при открытии экрана, по умолчанию [HoldDuration.NORMAL]. */
    fun holdDuration(): HoldDuration

    suspend fun saveHoldDuration(duration: HoldDuration): Response<Unit>

    /** Свои кнопки пульта «Проверки состояния» по порядку; `null` — пользователь их не настраивал. */
    fun commandButtons(): List<String>?

    /** `null` — вернуть набор по умолчанию. */
    suspend fun saveCommandButtons(buttons: List<String>?): Response<Unit>
}
