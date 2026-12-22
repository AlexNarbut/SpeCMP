package ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.screen.check

import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareChannel
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareModule
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareNotFoundException
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareVersion
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.InstalledVersionSource
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.canFilter
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.displayTitle
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.installedCanVersion
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.installedVersionSource
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.isUpdateFor
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.supportsCanFilter
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.toFirmwareCan
import ru.alarmtrade.specmp.feature.device.firmware.domain.repository.FirmwareRepository
import ru.alarmtrade.specmp.feature.device.firmware.domain.session.BootEntryResult
import ru.alarmtrade.specmp.feature.device.firmware.domain.session.FirmwareBootEntry
import ru.alarmtrade.specmp.feature.device.firmware.domain.session.FirmwareBootRequest
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.model.FirmwareError
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ServicePin
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.displayFirmwareVersion
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.presentation.core.programmode.disarmFrom
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel

/** Серверная версия запрашивается только после текущей: результат сравнения считается в момент ответа. */
class FirmwareCheckViewModel(
    deviceSession: DeviceSession,
    private val repository: FirmwareRepository,
    private val bootEntry: FirmwareBootEntry,
    private val dispatchers: AppDispatchers,
    private val autoBoot: FirmwareAutoBoot? = null,
) : BaseDeviceViewModel<FirmwareCheckState, Nothing>(deviceSession, FirmwareCheckState()) {

    override suspend fun IntentScope.onStart() {
        onEachDeviceReady(::onDeviceReady)
        bootEntry.pinLockFor(select { deviceId.takeIf { dialog is CheckDialog.Pin } })
            .collectIntoState { lock -> copy(dialog = dialog.withPinLock(lock)) }
    }

    private suspend fun onDeviceReady(device: AlarmDevice) = subIntent {
        val previous = currentState
        reduce {
            copy(
                deviceName = device.systemName,
                deviceId = device.systemId,
                deviceCan = device.can.toFirmwareCan(),
                factoryCan = device.can?.isFactory == true,
            )
        }
        val sameDevice = previous.deviceId == device.systemId
        if (!sameDevice || previous.content !is LCEState.Content) load(device)
    }

    private suspend fun load(device: AlarmDevice) = subIntent {
        executeWithProceedLock {
            val transport = deviceSession.transport.value ?: return@executeWithProceedLock
            reduce { copy(content = LCEState.Loading, dialog = null, bootFailed = false) }
            when (val response = withContext(dispatchers.io) { repository.modules(device.systemName, transport) }) {
                is Response.Error -> reduce { copy(content = LCEState.Error(FirmwareError.from(response.exception))) }

                is Response.Success -> {
                    val list = response.value
                    reduce {
                        copy(
                            modules = list.associateBy { module -> module.id },
                            content = LCEState.Content(list.map(::initialCard)),
                        )
                    }
                    // Через launchOnDevice: чтение модулей и запросы версий отменяются при потере связи
                    // и не пишут в карточки нового блока.
                    list.forEach { module -> launchOnDevice { resolveModule(device, module) } }
                    offerAutoBoot()
                }
            }
        }
    }

    // Экран открыт ради прошивки конкретного модуля: подтверждение входа в загрузчик — сразу, один раз.
    private suspend fun offerAutoBoot() = subIntent {
        val boot = autoBoot ?: return@subIntent
        if (currentState.autoBootOffered) return@subIntent
        reduce { copy(autoBootOffered = true) }
        onUpdateClick(boot.moduleId)
    }

    private fun initialCard(module: FirmwareModule): ModuleCardUi = ModuleCardUi(
        id = module.id,
        kind = module.kind,
        title = module.displayTitle,
        currentVersion = CurrentVersionUi.Reading,
        status = if (module.isBootSupported) CardStatusUi.Searching else CardStatusUi.NotSupported,
    )

    private suspend fun resolveModule(device: AlarmDevice, module: FirmwareModule) = subIntent {
        val current = readCurrentVersion(device, module)
        updateCard(module.id) { it.copy(currentVersion = current) }
        if (module.isBootSupported) lookup(module.id)
    }

    private suspend fun readCurrentVersion(device: AlarmDevice, module: FirmwareModule): CurrentVersionUi =
        when (module.kind.installedVersionSource) {
            InstalledVersionSource.DEVICE -> CurrentVersionUi.Known(device.displayFirmwareVersion)

            InstalledVersionSource.BLUETOOTH_MODULE -> {
                when (val response = withContext(dispatchers.io) { deviceSession.readBluetoothModule() }) {
                    is Response.Success -> CurrentVersionUi.Known(response.value.manufacturer.mainFirmwareVersion)
                    is Response.Error -> CurrentVersionUi.Absent
                }
            }

            InstalledVersionSource.CAN ->
                device.installedCanVersion?.let { CurrentVersionUi.Known(it) } ?: CurrentVersionUi.Absent

            InstalledVersionSource.NONE -> CurrentVersionUi.Absent
        }

    /** Серверная версия модуля в текущем канале; ответ прежнего канала отбрасывается. */
    private suspend fun lookup(moduleId: Long) = subIntent {
        val start = currentState
        val channel = start.channel
        if (start.factoryCan && start.modules[moduleId]?.kind?.supportsCanFilter == true) {
            updateCard(moduleId) { it.copy(status = CardStatusUi.FactoryCan) }
            return@subIntent
        }
        updateCard(moduleId) { it.copy(status = CardStatusUi.Searching) }
        val can = start.modules[moduleId]?.kind?.canFilter(start.deviceCan)
        val response = withContext(dispatchers.io) { repository.latest(moduleId, channel, can) }
        reduce {
            if (this.channel != channel) {
                this
            } else {
                withCard(moduleId) { card -> card.copy(status = statusOf(response, card.currentVersion, can?.code)) }
            }
        }
    }

    private fun statusOf(
        response: Response<FirmwareVersion>,
        current: CurrentVersionUi,
        canCode: String?,
    ): CardStatusUi = when (response) {
        is Response.Error -> if (response.exception is FirmwareNotFoundException) {
            CardStatusUi.NotFound(canCode)
        } else {
            CardStatusUi.Failed(FirmwareError.from(response.exception))
        }

        is Response.Success -> {
            val server = response.value
            val installed = (current as? CurrentVersionUi.Known)?.version
            if (installed != null && !server.isUpdateFor(installed)) {
                CardStatusUi.Actual(installed)
            } else {
                CardStatusUi.UpdateAvailable(server.version, server.description)
            }
        }
    }

    fun onRetry() {
        val device = currentDevice ?: return
        launchOnDevice { load(device) }
    }

    fun onChannelSelected(channel: FirmwareChannel) {
        intent {
            if (currentState.channel == channel) return@intent
            reduce { copy(channel = channel, bootFailed = false) }
            // Модули, у которых версия ещё читается, сами запросят сервер уже по новому каналу.
            cards().filter { it.status !is CardStatusUi.NotSupported && it.currentVersion !is CurrentVersionUi.Reading }
                .forEach { card -> launchOnDevice { lookup(card.id) } }
        }
    }

    fun onRefreshModule(moduleId: Long) {
        val card = cards().firstOrNull { it.id == moduleId } ?: return
        if (card.status is CardStatusUi.NotSupported || card.status is CardStatusUi.Searching) return
        if (card.currentVersion is CurrentVersionUi.Reading) return
        launchOnDevice { lookup(moduleId) }
    }

    fun onDescriptionClick(moduleId: Long) {
        intent {
            val status =
                cards().firstOrNull { it.id == moduleId }?.status as? CardStatusUi.UpdateAvailable ?: return@intent
            reduce { copy(dialog = CheckDialog.Description(moduleId, status.version, status.description)) }
        }
    }

    fun onUpdateClick(moduleId: Long) {
        intent {
            if (currentState.modules[moduleId]?.isBootSupported != true) return@intent
            reduce { copy(dialog = dialog.replacedBy(CheckDialog.ConfirmBoot(moduleId)), bootFailed = false) }
        }
    }

    fun onDialogDismiss() {
        intent {
            reduce { if (dialog.isSending()) this else copy(dialog = null) }
        }
    }

    /** Без PIN — SDK сам пробует сохранённый или заводской (`1111`, у Микробота `2222`). */
    fun onConfirmBoot() {
        val dialog = currentState.dialog as? CheckDialog.ConfirmBoot ?: return
        startBoot(dialog.moduleId, pin = null)
    }

    /** PIN живёт только в вызове — в state и логи не попадает. */
    fun onPinSubmit(pin: String) {
        val dialog = currentState.dialog as? CheckDialog.Pin ?: return
        val servicePin = ServicePin.parseOrNull(pin) ?: return
        startBoot(dialog.moduleId, servicePin)
    }

    /** Снято с охраны — вход в загрузчик повторяется сам: остались другие причины — диалог вернётся с ними. */
    fun onBlockDisarm() {
        launchOnDevice {
            val dialog = currentState.dialog as? CheckDialog.Blocked ?: return@launchOnDevice
            val disarmed = disarmFrom(dialog.block, dispatchers, bootEntry::disarm) { next ->
                reduce { copy(dialog = next?.let { dialog.copy(block = it) }) }
            }
            if (disarmed) startBoot(dialog.moduleId, pin = null)
        }
    }

    private fun startBoot(moduleId: Long, pin: ServicePin?) {
        intent { executeWithProceedLock { enterBootMode(moduleId, pin) } }
    }

    private suspend fun enterBootMode(moduleId: Long, pin: ServicePin?) = subIntent {
        val target = currentState.modules[moduleId]?.bootTarget ?: return@subIntent
        val systemId = currentState.deviceId ?: return@subIntent
        // Пока блок не принимает ввод, ничего не шлём: иначе он продлит блокировку.
        if (bootEntry.isPinLocked(systemId)) {
            showPin(moduleId)
            return@subIntent
        }
        reduce { copy(dialog = dialog.replacedBy(dialog.sending(moduleId, pin != null)), bootFailed = false) }
        val preselect = autoBoot?.takeIf { it.moduleId == moduleId }?.preselect
        val request = FirmwareBootRequest(moduleId, currentState.channel, preselect)
        when (val result = bootEntry.enter(request, target, systemId, pin)) {
            BootEntryResult.Entered -> reduce { copy(dialog = null) }
            BootEntryResult.Failed -> reduce { copy(dialog = null, bootFailed = true) }
            BootEntryResult.PinLocked -> showPin(moduleId)
            BootEntryResult.WrongPin -> showPin(moduleId, wrongPin = pin != null)
            is BootEntryResult.Blocked -> reduce { copy(dialog = blockedDialog(moduleId, result.blockers)) }
        }
    }

    private suspend fun showPin(moduleId: Long, wrongPin: Boolean = false) = subIntent {
        reduce { copy(dialog = dialog.replacedBy(dialog.nextPin(moduleId, wrongPin))) }
    }

    private fun cards(): List<ModuleCardUi> = currentState.content.content.orEmpty()

    private suspend fun updateCard(moduleId: Long, transform: (ModuleCardUi) -> ModuleCardUi) = subIntent {
        reduce { withCard(moduleId, transform) }
    }

    private fun FirmwareCheckState.withCard(
        moduleId: Long,
        transform: (ModuleCardUi) -> ModuleCardUi,
    ): FirmwareCheckState {
        val ready = content as? LCEState.Content ?: return this
        return copy(content = ready.copy(content = ready.content.map { if (it.id == moduleId) transform(it) else it }))
    }
}
