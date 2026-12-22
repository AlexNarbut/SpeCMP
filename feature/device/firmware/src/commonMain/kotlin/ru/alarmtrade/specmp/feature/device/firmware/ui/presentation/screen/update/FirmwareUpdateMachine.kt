package ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.screen.update

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareCan
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareChannel
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareFailure
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareFileHeader
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareModule
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareModuleKind
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareVersion
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.VersionRelation
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.WriteFailureReason
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.displayTitle
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.relationTo
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.supportsCanFilter
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.toFirmwareCan
import ru.alarmtrade.specmp.feature.device.firmware.domain.session.FirmwareBootRequest
import ru.alarmtrade.specmp.feature.device.firmware.domain.session.FirmwarePreselect
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.model.FirmwareError
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.BootModeTarget
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceReboot
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceSessionState
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.displayFirmwareVersion
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.isBoot
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.isLinkDown
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.title

// Без VM и корутин: VM меняет [UpdateCore], поля экрана пересчитываются в том же `reduce` ([toState]).

@Immutable
data class BootBlock(
    val kind: UpdateProfile,
    val target: BootModeTarget,
    val deviceName: String,
    val deviceTitle: String,
    val currentVersion: String,
    val modules: List<FirmwareModule>,
    val canExit: Boolean,
    /** Связь по BLE: передача прошивки переживает обрыв (SDK переподключается и продолжает). */
    val overBle: Boolean,
    val can: FirmwareCan? = null,
    val factoryCan: Boolean = false,
    /** Модулей устройства в базе нет: прошить можно только из файла. */
    val fileOnly: Boolean = false,
)

@Immutable
data class UpdateCore(
    val stage: UpdatePhase = UpdatePhase.Loading,
    val profile: BootBlock? = null,
    val selectedModuleId: Long? = null,
    val channel: FirmwareChannel = FirmwareChannel.RELEASE,
    val candidate: FirmwareVersion? = null,
    val localFile: LocalFirmwareFile? = null,
    val fileError: FileError? = null,
    val sourceError: FirmwareError? = null,
    val sourceNotFound: SourceNotFoundUi? = null,
    val exitDialog: Boolean = false,
    val exitError: Boolean = false,
    val acknowledged: Boolean = false,
    val linkDropped: Boolean = false,
    val running: Boolean = false,
    val session: DeviceSessionState = DeviceSessionState.Disconnected,
    val reboot: DeviceReboot? = null,
    val preselect: FirmwarePreselect? = null,
    /** Подключена не сигнализация: в рабочий режим для приложения не вернётся — после прошивки сценарий окончен. */
    val peripheral: Boolean = false,
) {
    val selectedCanFiltered: Boolean
        get() = profile?.modules?.firstOrNull { it.id == selectedModuleId }?.kind?.supportsCanFilter == true

    /** Заводской CAN: прошивку определяет автомобиль, последнюю версию без него не скачиваем. */
    val vehicleRequired: Boolean
        get() = profile?.factoryCan == true && selectedCanFiltered

    /** Передача по BLE, которую SDK продолжит после переподключения; на 0% продолжать нечего. */
    val resumable: Boolean
        get() = running && stage is UpdatePhase.Transfer && (stage.percent ?: 0) > 0 && profile?.overBle == true

    /** Ждём возврата блока в рабочий режим после выхода из загрузчика или успешной прошивки. */
    val finishing: Boolean
        get() = reboot == DeviceReboot.ToMain && acknowledged
}

/** Файл с телефона, заголовок которого разобрал SDK. */
@Immutable
data class LocalFirmwareFile(val name: String, val path: String, val header: FirmwareFileHeader)

/** Процесс запущен, но в блок ещё ничего не записано. */
internal fun UpdatePhase.notStarted(): Boolean =
    this == UpdatePhase.Prepare || (this is UpdatePhase.Transfer && (percent ?: 0) == 0)

internal sealed interface UpdateSource {
    data class Server(val version: FirmwareVersion) : UpdateSource

    data class File(val path: String) : UpdateSource
}

internal data class BootSource(
    val kind: UpdateProfile,
    val target: BootModeTarget,
    val deviceName: String,
    val title: String,
    val current: String,
    val can: FirmwareCan? = null,
    val factoryCan: Boolean = false,
)

internal fun DeviceSessionState.bootSource(): BootSource? = when (this) {
    is DeviceSessionState.FirmwareBoot -> BootSource(
        UpdateProfile.Main,
        BootModeTarget.MainProgram,
        device.systemName,
        device.title,
        device.displayFirmwareVersion,
        // CAN — как блок сообщает его в загрузчике; не сообщил — ищем по всем версиям.
        can = device.can.toFirmwareCan(),
        factoryCan = device.can?.isFactory == true,
    )

    is DeviceSessionState.BluetoothBoot -> BootSource(
        UpdateProfile.Bluetooth,
        BootModeTarget.BluetoothModule,
        manufacturer.firmwareName,
        manufacturer.deviceName,
        manufacturer.mainFirmwareVersion,
    )

    else -> null
}

/**
 * Выбор модуля сохраняется, если он среди подсистем. [modules] `null` — базу прочитать не удалось. Загрузчик
 * Bluetooth без модулей в базе (устройства в ней нет или нет прошиваемого по BLE модуля) — только файл.
 */
internal fun UpdateCore.withBlock(
    source: BootSource,
    modules: List<FirmwareModule>?,
    transport: ConnectionTransport,
): UpdateCore {
    val known = modules.orEmpty()
    val fileOnly = modules != null && known.isEmpty() && source.kind == UpdateProfile.Bluetooth
    return copy(
        profile = BootBlock(
            source.kind,
            source.target,
            source.deviceName,
            source.title,
            source.current,
            known,
            canExit = transport == ConnectionTransport.BLE || source.isMicrobotOverUsb(known, transport),
            overBle = transport == ConnectionTransport.BLE,
            can = source.can,
            factoryCan = source.factoryCan,
            fileOnly = fileOnly,
        ),
        selectedModuleId = selectedModuleId?.takeIf { id -> known.any { it.id == id } } ?: known.firstOrNull()?.id,
        stage = if (stage == UpdatePhase.Loading) {
            if (known.isEmpty() && !fileOnly) UpdatePhase.DataError else UpdatePhase.Source
        } else {
            stage
        },
    )
}

/** Блок перечитан (после прошивки): версия и CAN — из нового ответа, модули и выбор остаются. */
internal fun UpdateCore.withBlockInfo(source: BootSource): UpdateCore {
    val block = profile ?: return this
    if (block.kind != source.kind || block.target != source.target) return this
    return copy(profile = block.copy(currentVersion = source.current, can = source.can, factoryCan = source.factoryCan))
}

// Микробот выходит из загрузчика командой и по USB; остальные блоки на USB перезагружают по питанию.
private fun BootSource.isMicrobotOverUsb(modules: List<FirmwareModule>, transport: ConnectionTransport): Boolean =
    transport == ConnectionTransport.USB &&
        target == BootModeTarget.MainProgram &&
        modules.any { it.kind == FirmwareModuleKind.Microbot }

internal fun FirmwareBootRequest?.initialUpdateState(
    session: DeviceSessionState,
    reboot: DeviceReboot?,
    peripheral: Boolean = false,
): FirmwareUpdateState = UpdateCore(
    selectedModuleId = this?.moduleId,
    channel = this?.channel ?: FirmwareChannel.RELEASE,
    session = session,
    reboot = reboot,
    preselect = this?.preselect,
    peripheral = peripheral,
).toState()

internal fun UpdateCore.toState(): FirmwareUpdateState {
    val core = this
    val profile = core.profile
    val modules = profile?.modules.orEmpty()
    val selected = modules.indexOfFirst { it.id == core.selectedModuleId }.coerceAtLeast(0)
    val current = profile?.currentVersion
    val title = when (profile?.kind) {
        UpdateProfile.Bluetooth -> modules.getOrNull(selected)?.displayTitle
            ?: profile.deviceTitle

        UpdateProfile.Main, null -> profile?.deviceTitle.orEmpty()
    }
    return FirmwareUpdateState(
        phase = phaseOf(core),
        profile = profile?.kind ?: UpdateProfile.Main,
        deviceTitle = title,
        moduleTitles = modules.map { it.displayTitle },
        selectedModule = selected,
        currentVersion = current,
        channel = core.channel,
        confirm = confirmOf(core, current),
        sourceError = core.sourceError,
        sourceNotFound = core.sourceNotFound,
        exitDialog = core.exitDialog,
        inBoot = core.session.isBoot,
        canExitBoot = profile?.canExit == true,
        exitError = core.exitError,
        fileError = core.fileError,
        fileOnly = profile?.fileOnly == true,
        blockCan = blockCanOf(profile),
        sourceCan = blockCanOf(profile).takeIf { core.selectedCanFiltered },
        core = core,
    )
}

private fun blockCanOf(profile: BootBlock?): BlockCanUi? {
    if (profile?.kind != UpdateProfile.Main) return null
    val can = profile.can
    return when {
        can != null -> BlockCanUi(can.code, can.profileName)
        profile.factoryCan -> BlockCanUi(code = null, profile = null)
        else -> null
    }
}

private fun confirmOf(core: UpdateCore, current: String?): ConfirmUi? {
    val blockCan = blockCanOf(core.profile)
    core.localFile?.let { file -> return localConfirmOf(file, current, core.profile?.deviceName) }
    return core.candidate?.let { version ->
        ConfirmUi(
            currentVersion = current,
            newVersion = version.version,
            description = version.description,
            older = version.version.isOlderThan(current),
            can = version.canCode?.takeIf { blockCan != null }?.let { code ->
                ConfirmCanUi(blockCode = blockCan?.code, newCode = code, newProfile = version.canVersion)
            },
        )
    }
}

// Имя прошивки сверяется с именем блока, как его знает загрузчик: основной программы — имя системы, Bluetooth-модуля —
// имя прошивки модуля.
private fun localConfirmOf(file: LocalFirmwareFile, current: String?, deviceName: String?): ConfirmUi {
    val version = file.header.version
    return ConfirmUi(
        currentVersion = current,
        newVersion = version ?: file.name,
        description = "",
        older = version?.isOlderThan(current) == true,
        localFile = true,
        fileName = file.name.takeIf { version != null },
        nameMismatch = deviceName?.takeUnless { file.header.isFor(it) }?.let { device ->
            SystemNameMismatch(file.header.firmwareName.orEmpty(), device.trim())
        },
    )
}

private fun String.isOlderThan(current: String?): Boolean =
    current != null && relationTo(current) == VersionRelation.Older

internal fun phaseOf(core: UpdateCore): UpdatePhase {
    val session = core.session
    val reboot = core.reboot
    val inBoot = session.isBoot
    val linkDown = session.isLinkDown
    return when {
        // Итог не зависит от связи: устройство перезагружается, сессию закроет кнопка.
        core.stage == UpdatePhase.Done -> UpdatePhase.Done

        reboot == DeviceReboot.ToBoot && !inBoot -> UpdatePhase.Entering

        core.finishing -> UpdatePhase.Finishing

        // Блок перезагрузился после применения и вернулся в рабочий режим, а результата SDK не было — успех.
        core.stage == UpdatePhase.Apply && session is DeviceSessionState.Ready -> UpdatePhase.Success

        // Применение бывает дольше ожидания перезагрузки: обрыв, пока SDK ждёт итог, — всё ещё применение.
        linkDown && core.stage == UpdatePhase.Apply && core.running -> UpdatePhase.Apply

        linkDown && reboot == null -> linkDownPhase(core)

        else -> core.stage
    }
}

// Передачу Bluetooth-модуля SDK продолжит после переподключения — это не потеря связи.
private fun linkDownPhase(core: UpdateCore): UpdatePhase {
    val stage = core.stage
    return if (core.resumable && stage is UpdatePhase.Transfer) {
        stage.copy(reconnecting = true)
    } else {
        UpdatePhase.Lost(updating = stage.isUpdating())
    }
}

internal fun UpdatePhase.isUpdating(): Boolean = this == UpdatePhase.Prepare ||
    this is UpdatePhase.Transfer ||
    this == UpdatePhase.Verify ||
    this == UpdatePhase.Apply

internal fun FirmwareFailure.toKind(): FailureKind = when (this) {
    is FirmwareFailure.Write -> when (reason) {
        WriteFailureReason.Crc -> FailureKind.Crc
        WriteFailureReason.Timeout -> FailureKind.Timeout
        WriteFailureReason.LostPacket -> FailureKind.LostPacket
        WriteFailureReason.WrongPacketLength -> FailureKind.WrongPacketLength
        WriteFailureReason.DeviceNotReady -> FailureKind.DeviceNotReady
        WriteFailureReason.ApplyingError -> FailureKind.ApplyingError
        WriteFailureReason.Unknown -> FailureKind.Unknown
    }

    FirmwareFailure.Preparation -> FailureKind.Preparation

    FirmwareFailure.Unknown -> FailureKind.Unknown
}
