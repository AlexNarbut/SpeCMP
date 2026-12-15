package ru.alarmtrade.specmp.feature.device.presentation.core.programmode

import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.device.interaction.domain.repository.DisarmRepository

/**
 * «Снять с охраны» из диалога [block]: [show] получает новое состояние диалога (`null` — закрыт).
 *
 * @return `true` — блок снят с охраны, диалог закрыт: вызывающий повторяет исходное действие (SDK проверит состояние
 * заново, остались другие причины — придёт новая блокировка). `false` — снимать нечего, снятие уже идёт или не удалось.
 */
suspend fun DisarmRepository.disarmFrom(
    block: ProgramModeBlockState?,
    dispatchers: AppDispatchers,
    show: (ProgramModeBlockState?) -> Unit,
): Boolean = disarmFrom(block, dispatchers, ::disarm, show)

/** То же для экрана, у которого снятие с охраны — метод собственного порта ([disarm]). */
suspend fun disarmFrom(
    block: ProgramModeBlockState?,
    dispatchers: AppDispatchers,
    disarm: suspend () -> Response<Unit>,
    show: (ProgramModeBlockState?) -> Unit,
): Boolean {
    if (block == null || !block.canDisarm || block.disarming) return false
    show(block.disarmStarted())
    var next: ProgramModeBlockState? = block
    try {
        val disarmed = withContext(dispatchers.io) { disarm() } is Response.Success
        next = if (disarmed) null else block.disarmFailed()
        return disarmed
    } finally {
        // Обрыв связи отменяет работу — диалог не остаётся в «идёт снятие».
        show(next)
    }
}
