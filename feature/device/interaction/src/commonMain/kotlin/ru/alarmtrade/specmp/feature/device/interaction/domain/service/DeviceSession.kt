package ru.alarmtrade.specmp.feature.device.interaction.domain.service

import kotlinx.coroutines.flow.StateFlow
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BluetoothModule
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BootModeResult
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BootModeTarget
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceReboot
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceSessionState
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ServicePin

/**
 * Ожидаемая перезагрузка ([expectReboot]) — отдельное состояние [reboot]: по нему экраны отличают намеренный обрыв
 * от потери связи. COM-порт перезагрузка не рвёт — после прошивки режим перечитывают явно ([refreshMode]).
 */
interface DeviceSession {
    /** Горячий, пока есть подписчики; после ухода всех подписчиков значение сбрасывается. */
    // Состояние сессии в памяти: ошибка связи уже свёрнута в Disconnected, ошибкой поток не бывает.
    @Suppress("konsist.service-contract")
    val state: StateFlow<DeviceSessionState>

    /** Перезагрузка блока, которую приложение вызвало и ждёт; `null` — не ждём. Обновляется после [start]. */
    // Снимок того, чего ждёт приложение, — не результат операции.
    @Suppress("konsist.service-contract")
    val reboot: StateFlow<DeviceReboot?>

    // Снимок транспорта текущей сессии — не результат операции.
    @Suppress("konsist.service-contract")
    val transport: StateFlow<ConnectionTransport?>

    /**
     * Подключено BLE-устройство, которое поиск опознал как не сигнализацию (метка, реле, датчик, неизвестный тип):
     * рабочего режима для приложения у него нет. USB, COM и сигнализация — `false`. Выставляет [attach], сбрасывает
     * закрытие.
     */
    // Снимок признака, с которым открыта сессия, — не результат операции.
    @Suppress("konsist.service-contract")
    val peripheral: StateFlow<Boolean>

    /**
     * Идёт прошивка — между [beginFirmwareTransfer] и [endFirmwareTransfer]. COM: сессия не опрашивает блок, хост не
     * показывает потерю связи (обрыв во время прошивки экран прошивки показывает сам).
     */
    // Снимок флага, который выставляет экран прошивки, — не результат операции.
    @Suppress("konsist.service-contract")
    val firmwareTransfer: StateFlow<Boolean>

    /** Запуск фоновой части сессии (публикация [reboot]) — один раз из стартера приложения; повтор ничего не делает. */
    fun start()

    fun attach(transport: ConnectionTransport, peripheral: Boolean = false)

    /**
     * Не ждёт: транспорт снимается сразу, закрытие идёт в скоупе сессии. Новую сессию открывают после [closeAndAwait],
     * иначе отложенное закрытие оборвёт её.
     */
    fun close()

    /** То же, что [close], и дождаться конца закрытия (в том числе уже идущего). */
    suspend fun closeAndAwait(): Response<Unit>

    /**
     * Тихо перечитать блок из устройства (не из кэша SDK) — после прошивки: блок мог остаться в загрузчике с новой
     * версией, а COM-порт перезагрузку не замечает. Только на готовой связи (иначе режим перечитает переподключение).
     * Блок не ответил: BLE/USB — прежнее состояние, COM — `Disconnected` до ответа.
     */
    fun refreshMode()

    suspend fun readImei(): Response<String>

    /** Одна попытка, сериализованная с циклом переподключения BLE и закрытием; `null` — тайм-аут или сессия закрыта. */
    suspend fun reconnectNow(): Response<Unit>?

    suspend fun readBluetoothModule(): Response<BluetoothModule>

    /**
     * Без повтора; вызывающий ставит [expectReboot] ([DeviceReboot.ToMain]) до команды — блок может перезагрузиться
     * раньше ответа.
     */
    suspend fun exitBootMode(target: BootModeTarget): Response<Unit>

    /**
     * Выход из загрузчика устройства, которое в рабочем режиме сессии не ответит ([peripheral]): транспорт снимается
     * сразу, команда и закрытие идут в скоупе сессии. После принятой команды закрытие ждёт, пока устройство само
     * оборвёт связь перезагрузкой (недолго): разрыв сразу за командой отменил бы её до выхода в эфир. Возврата
     * устройства не ждут. Как и после [close], новую сессию открывают после [closeAndAwait].
     */
    fun exitBootModeAndClose(target: BootModeTarget)

    /**
     * Та же команда без закрытия сессии и без ожидания вызывающим: уходит в скоупе сессии, а [close] / [closeAndAwait]
     * дождутся её отправки и разрыва связи устройством.
     */
    fun exitBootModeUnawaited(target: BootModeTarget)

    suspend fun setServicePin(pin: ServicePin): Response<Unit>

    /**
     * Если блок принял команду, через паузу уходит повтор: при потерянном обрыве связи он форсирует переподключение.
     * Неверный PIN и ошибки не повторяем — лишняя попытка с неверным PIN продлевает блокировку ввода.
     */
    suspend fun setBootMode(target: BootModeTarget): Response<BootModeResult>

    /**
     * [DeviceReboot.ToBoot] и [DeviceReboot.Restart] снимаются по достижении режима, тайм-ауту, [cancelReboot],
     * [attach], [close]; [DeviceReboot.ToMain] — только когда блок в рабочем режиме и пользователь подтвердил
     * ([acknowledgeReboot]).
     */
    fun expectReboot(kind: DeviceReboot)

    /**
     * До [endFirmwareTransfer] на переподключениях BLE режим блока не перечитывается: SDK продолжает передачу сам;
     * COM — на всё обновление (с ожиданием загрузчика), см. [firmwareTransfer].
     */
    fun beginFirmwareTransfer()

    fun endFirmwareTransfer()

    fun cancelReboot()

    fun acknowledgeReboot()
}
