package ru.alarmtrade.specmp.feature.device.interaction.domain.session

import kotlin.time.Duration
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.device.ProgramModeBlocker
import ru.alarmtrade.specmp.core.common.device.programModeBlockers
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ProgramModeResult
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ServicePin
import ru.alarmtrade.specmp.feature.device.interaction.domain.repository.ProgramModeRepository
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession

sealed interface ProgramModeEntryResult {
    data object Entered : ProgramModeEntryResult

    /** Блок ещё не принимает PIN (блокировка после неверного) — команда не отправлялась. */
    data object PinLocked : ProgramModeEntryResult

    data object WrongPin : ProgramModeEntryResult

    /** Мешает состояние блока (BLE): команда входа и PIN не отправлялись, блокировка PIN не запускается. */
    data class Blocked(val blockers: Set<ProgramModeBlocker>) : ProgramModeEntryResult

    data object Failed : ProgramModeEntryResult
}

/** Пока блок не принимает ввод ([ServicePinCooldown]), в него ничего не шлём — иначе он продлит блокировку. */
class ProgramModeEntry(
    private val deviceSession: DeviceSession,
    private val programMode: ProgramModeRepository,
    private val pinCooldown: ServicePinCooldown,
) {
    /** PIN программирования нужен только на BLE: на USB SDK пропускает режим программирования. */
    fun isPinLocked(systemId: Long): Boolean = deviceSession.transport.value == ConnectionTransport.BLE &&
        pinCooldown.remainingNow(systemId) > Duration.ZERO

    /** Сохранить введённый PIN ([pin]) и войти в режим. Вызывать на IO. */
    suspend fun enter(systemId: Long, pin: ServicePin?): ProgramModeEntryResult {
        if (isPinLocked(systemId)) return ProgramModeEntryResult.PinLocked
        val saved = if (pin != null) deviceSession.setServicePin(pin) else null
        if (saved is Response.Error) return ProgramModeEntryResult.Failed
        return when (val result = programMode.enter()) {
            is Response.Error ->
                result.exception.programModeBlockers?.let(ProgramModeEntryResult::Blocked)
                    ?: ProgramModeEntryResult.Failed

            is Response.Success -> when (result.value) {
                ProgramModeResult.ENTERED -> ProgramModeEntryResult.Entered

                ProgramModeResult.WRONG_PIN -> {
                    pinCooldown.start(systemId)
                    ProgramModeEntryResult.WrongPin
                }
            }
        }
    }
}
