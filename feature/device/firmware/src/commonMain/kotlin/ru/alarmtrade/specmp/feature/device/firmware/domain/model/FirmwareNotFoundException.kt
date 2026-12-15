package ru.alarmtrade.specmp.feature.device.firmware.domain.model

/** На сервере нет прошивки модуля по этим параметрам (канал, CAN) — это ответ сервера, а не ошибка связи. */
class FirmwareNotFoundException(cause: Throwable? = null) : Exception("No firmware matches the request", cause)
