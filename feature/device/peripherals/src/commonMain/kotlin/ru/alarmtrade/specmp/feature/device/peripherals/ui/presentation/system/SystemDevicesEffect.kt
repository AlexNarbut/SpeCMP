package ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system

import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralType

sealed interface SystemDevicesEffect {
    data class Blinking(val type: PeripheralType, val number: Int) : SystemDevicesEffect

    data object BlinkFailed : SystemDevicesEffect

    /** Блок не ответил на запрос по адресу ([notFound] — не знает устройство); «Повторить» — снова [device]. */
    data class InfoFailed(val device: DeviceKey, val type: PeripheralType, val number: Int, val notFound: Boolean) :
        SystemDevicesEffect

    /** Устройство в режиме прошивки: закрыть сессию и открыть поиск устройств. */
    data object OpenDeviceSearch : SystemDevicesEffect
}
