package ru.alarmtrade.specmp.feature.device.firmware.domain.model

/** Устройства нет в базе устройств — его модули неизвестны; ошибкой чтения базы это не считается. */
class FirmwareDeviceUnknownException(cause: Throwable? = null) : Exception("Device is not in the device base", cause)
