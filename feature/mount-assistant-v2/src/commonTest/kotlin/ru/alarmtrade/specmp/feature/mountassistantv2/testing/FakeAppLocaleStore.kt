package ru.alarmtrade.specmp.feature.mountassistantv2.testing

import ru.alarmtrade.specmp.core.localization.AppLocale
import ru.alarmtrade.specmp.core.localization.AppLocaleStore

internal class FakeAppLocaleStore(private val locale: AppLocale = AppLocale.Russian) : AppLocaleStore {
    override fun current(): AppLocale = locale

    override fun save(locale: AppLocale) = error("not used")
}
