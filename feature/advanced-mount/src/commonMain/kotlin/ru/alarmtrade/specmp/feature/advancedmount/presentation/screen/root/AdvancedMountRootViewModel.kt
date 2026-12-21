package ru.alarmtrade.specmp.feature.advancedmount.presentation.screen.root

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import ru.alarmtrade.specmp.core.common.AppDispatchers
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.getValueIfSuccess
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.feature.advancedmount.domain.repository.AdvancedMountRepository
import ru.alarmtrade.specmp.feature.advancedmount.presentation.model.MountError
import ru.alarmtrade.specmp.feature.advancedmount.presentation.model.MountSection
import ru.alarmtrade.specmp.feature.advancedmount.presentation.model.hasCheckStateDiagnostics
import ru.alarmtrade.specmp.feature.advancedmount.presentation.model.toSections
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.AlarmDevice
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.service.DeviceSession
import ru.alarmtrade.specmp.feature.device.presentation.core.viewmodel.BaseDeviceViewModel

/** После переподключения того же блока разделы не перезагружаются: пользователь возвращается туда, где был. */
class AdvancedMountRootViewModel(
    deviceSession: DeviceSession,
    private val repository: AdvancedMountRepository,
    private val dispatchers: AppDispatchers,
) : BaseDeviceViewModel<AdvancedMountRootState, AdvancedMountRootEffect>(deviceSession, AdvancedMountRootState()) {

    override suspend fun IntentScope.onStart() {
        // Поллинг непрочитанных живёт в репозитории; привязка к подписке останавливает его, пока корень
        // перекрыт дочерним экраном. Ошибка опроса не сбрасывает последнее известное значение.
        repository.observeUnreadChatCount()
            .flowOn(dispatchers.io)
            .mapNotNull { it.getValueIfSuccess() }
            .onStart { emit(0) }
            .collectIntoState { unread -> copy(unreadCount = unread) }
        // Транспорт последнего подключения: на время переподключения (null) показываем прежний.
        deviceSession.transport.collectIntoState { transport -> copy(transport = transport ?: this.transport) }
        // Удалённый монтаж приходит по каналу чата (сессия): подписываемся один раз после первой успешной проверки
        // блока на сервере и держим подписку всю жизнь VM.
        intent {
            select { verified }.first { it }
            repository.remoteMountAvailable()
                .flowOn(dispatchers.io)
                .collect { available -> reduce { copy(remoteAvailable = available.getValueIfSuccess() ?: false) } }
        }
        intent {
            val enabled = withContext(dispatchers.io) { repository.isProductInfoEnabled() }
            reduce { copy(productInfo = (enabled as? Response.Success)?.value ?: false) }
        }
        onEachDeviceReady(::onDeviceReady)
    }

    private suspend fun onDeviceReady(device: AlarmDevice) = subIntent {
        val previous = currentState
        val sameDevice = previous.device?.systemId == device.systemId
        reduce {
            if (sameDevice) {
                copy(device = device)
            } else {
                copy(device = device, content = LCEState.Content(ready(device)), verified = false, dialog = null)
            }
        }
        if (!sameDevice || previous.content.verifyError != null) load(device)

        val imei = (withContext(dispatchers.io) { deviceSession.readImei() } as? Response.Success)?.value
            ?.takeIf { it.isNotBlank() }
        reduce { copy(imei = imei ?: this.imei) }
    }

    private fun load(device: AlarmDevice) {
        launchReplacing(VERIFY_KEY) { verify(device) }
    }

    /** Сетка разделов строится из возможностей блока сразу; сервер только закрывает её отказом в доступе. */
    private suspend fun verify(device: AlarmDevice) = subIntent {
        reduce { withAccess(content.content, isUpdating = true) }
        val response = withContext(dispatchers.io) {
            repository.verify(device.systemId, device.systemName, device.firmwareVersion)
        }
        reduce {
            when (response) {
                is Response.Error -> withAccess(content.content, error = MountError.from(response.exception))

                is Response.Success -> if (response.value.hasAccess) {
                    withAccess(ready(device)).copy(verified = true)
                } else {
                    withAccess(MountAccess.Denied(response.value.message))
                }
            }
        }
    }

    private fun ready(device: AlarmDevice) = MountAccess.Ready(
        sections = device.features.toSections(
            bluetooth = deviceSession.transport.value == ConnectionTransport.BLE,
            microbot = device.isMicrobot,
        ),
        unsupported = device.features == null,
        modelNotInDatabase = device.features == null && !device.modelInDatabase,
    )

    private fun AdvancedMountRootState.withAccess(
        access: MountAccess?,
        isUpdating: Boolean = false,
        error: MountError? = null,
    ): AdvancedMountRootState =
        if (access == null) this else copy(content = LCEState.Content(access, isUpdating, error))

    fun onRetry() {
        currentState.device?.let(::load)
    }

    fun onSectionClick(section: MountSection) {
        intent {
            when {
                currentState.canLocked && section.needsCan -> reduce { copy(dialog = MountDialog.CAN_UPDATE) }

                section == MountSection.SUPPORT_CHAT -> postSideEffect(AdvancedMountRootEffect.OpenSupportChat)

                section == MountSection.MOUNT_PASSPORT -> currentState.device?.let {
                    postSideEffect(AdvancedMountRootEffect.OpenMountPassport(it.systemId))
                }

                section == MountSection.CHECK_STATE -> {
                    val sections = (currentState.content.content as? MountAccess.Ready)?.sections.orEmpty()
                    val diagnostics = sections.hasCheckStateDiagnostics(currentState.canLocked)
                    postSideEffect(AdvancedMountRootEffect.OpenSection(section, checkStateDiagnostics = diagnostics))
                }

                else -> postSideEffect(AdvancedMountRootEffect.OpenSection(section))
            }
        }
    }

    fun onCanHintClick() {
        intent { reduce { copy(dialog = MountDialog.CAN_HINT) } }
    }

    fun onDialogDismiss() {
        intent { reduce { copy(dialog = null) } }
    }

    fun onCanUpdateConfirm() {
        intent {
            reduce { copy(dialog = null) }
            postSideEffect(AdvancedMountRootEffect.OpenSection(MountSection.FIRMWARE_UPDATE))
        }
    }

    fun onRemoteSyncClick() {
        intent { postSideEffect(AdvancedMountRootEffect.OpenRemoteSync) }
    }

    fun onProductInfoClick() {
        intent { currentState.device?.let { postSideEffect(AdvancedMountRootEffect.OpenProductInfo(it.systemId)) } }
    }

    private companion object {
        const val VERIFY_KEY = "verify"
    }
}
