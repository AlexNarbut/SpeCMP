package ru.alarmtrade.specmp.feature.device.diagnostics.domain.service.fuel

/** Сброс уровней программирования при уходе с калибровки — в фоне приложения, вызывается из `onCleared`. */
interface FuelCalibrationSessionController {
    fun finish()
}
