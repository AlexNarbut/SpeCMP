package ru.alarmtrade.specmp.feature.device.peripherals.domain.model

enum class PeripheralFailure {
    /** Сохранённый сервисный PIN не подошёл. */
    WRONG_PIN,

    /** Блок не подтвердил вход в режим программирования (состояние блока мешает — `ProgramModeBlockedException`). */
    PROGRAM_MODE_REFUSED,

    /** Блок не поддерживает команду. */
    UNSUPPORTED,

    /** Блок не подтвердил команду. */
    NOT_CONFIRMED,

    /** Блок не ответил на запрос информации по адресу. */
    INFO_NO_ANSWER,

    /** Блок не знает устройство с этим адресом. */
    INFO_NOT_FOUND,
    UNKNOWN,
}

class PeripheralException(val failure: PeripheralFailure, cause: Throwable? = null) : Exception(failure.name, cause)

fun Throwable.toPeripheralFailure(): PeripheralFailure =
    (this as? PeripheralException)?.failure ?: PeripheralFailure.UNKNOWN
