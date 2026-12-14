package ru.alarmtrade.specmp.feature.device.presentation.core.model

/** Подключённый блок для работы с его настройками: [busy] — в загрузчике или идёт прошивка. */
data class ConnectedUnit(val deviceName: String, val busy: Boolean) {
    fun isModel(model: String): Boolean = deviceName.equals(model, ignoreCase = true)
}
