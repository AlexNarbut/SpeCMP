package ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.screen.update

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareChannel
import ru.alarmtrade.specmp.feature.device.firmware.ui.presentation.model.FirmwareError

/** Часть фаз выводится из связи, а не из действий пользователя. */
sealed interface UpdatePhase {
    data object Loading : UpdatePhase

    /** Блок перезагружается в загрузчик (связь рвётся намеренно). */
    data object Entering : UpdatePhase

    data object Source : UpdatePhase

    data object DataError : UpdatePhase

    data object Download : UpdatePhase

    data object Confirm : UpdatePhase

    data object Prepare : UpdatePhase

    /** Передача; [reconnecting] — связь прервалась, передача продолжится с того же места после переподключения. */
    data class Transfer(val percent: Int?, val reconnecting: Boolean = false) : UpdatePhase

    data object Verify : UpdatePhase

    data object Apply : UpdatePhase

    data object Success : UpdatePhase

    data object Finishing : UpdatePhase

    /** Прошита не сигнализация: возврата в рабочий режим не ждём, дальше — только поиск устройств. */
    data object Done : UpdatePhase

    data class Error(val failure: FailureKind) : UpdatePhase

    data class Lost(val updating: Boolean) : UpdatePhase
}

enum class FailureKind {
    Crc,
    Timeout,
    LostPacket,
    WrongPacketLength,
    DeviceNotReady,
    ApplyingError,
    Preparation,
    Unknown,
}

enum class UpdateProfile { Main, Bluetooth }

@Immutable
data class FirmwareUpdateState(
    val phase: UpdatePhase = UpdatePhase.Loading,
    val profile: UpdateProfile = UpdateProfile.Main,
    val deviceTitle: String = "",
    val moduleTitles: List<String> = emptyList(),
    val selectedModule: Int = 0,
    val currentVersion: String? = null,
    val channel: FirmwareChannel = FirmwareChannel.RELEASE,
    val confirm: ConfirmUi? = null,
    val sourceError: FirmwareError? = null,
    val sourceNotFound: SourceNotFoundUi? = null,
    val exitDialog: Boolean = false,
    /** Блок сейчас в загрузчике (на экране успеха это значит «после прошивки блок остался в загрузчике»). */
    val inBoot: Boolean = false,
    val canExitBoot: Boolean = false,
    val exitError: Boolean = false,
    val fileError: FileError? = null,
    /** Модулей устройства в базе нет: на выборе источника — только файл. */
    val fileOnly: Boolean = false,
    val blockCan: BlockCanUi? = null,
    /** CAN для кнопок источника: [blockCan], если прошивки выбранного модуля привязаны к CAN-коду. */
    val sourceCan: BlockCanUi? = null,
    /** Данные процесса и связи; поля экрана выше считаются из них ([toState]). */
    val core: UpdateCore = UpdateCore(),
) {
    val locked: Boolean
        get() = when (phase) {
            UpdatePhase.Entering,
            UpdatePhase.Download,
            UpdatePhase.Prepare,
            is UpdatePhase.Transfer,
            UpdatePhase.Verify,
            UpdatePhase.Apply,
            UpdatePhase.Success,
            UpdatePhase.Finishing,
            UpdatePhase.Done,
            -> true

            UpdatePhase.Loading,
            UpdatePhase.Source,
            UpdatePhase.DataError,
            UpdatePhase.Confirm,
            is UpdatePhase.Error,
            is UpdatePhase.Lost,
            -> false
        }
}

/** CAN-прошивка блока: код и профиль; `code == null` — заводские CAN-настройки. */
@Immutable
data class BlockCanUi(val code: String?, val profile: String?)

/** Другой CAN-код — информация, а не запрет. */
@Immutable
data class ConfirmCanUi(val blockCode: String?, val newCode: String, val newProfile: String?) {
    val same: Boolean get() = blockCode == newCode
}

/** [Invalid] — SDK не разобрал файл: это не прошивка или файл повреждён. */
enum class FileError { TooLarge, Failed, Invalid }

/** «Скачать»: на сервере нет прошивки в [channel]; [canCode] — искали под CAN-код блока. */
@Immutable
data class SourceNotFoundUi(val canCode: String?, val channel: FirmwareChannel)

/**
 * [newVersion] — версия из заголовка файла, а если её там нет — имя файла; [fileName] показывается под версией.
 * [localFile] — файл с телефона: описания нет, совместимость с модулем проверит только блок.
 */
@Immutable
data class ConfirmUi(
    val currentVersion: String?,
    val newVersion: String,
    val description: String,
    val older: Boolean,
    val localFile: Boolean = false,
    val can: ConfirmCanUi? = null,
    val fileName: String? = null,
    val nameMismatch: SystemNameMismatch? = null,
)

/** Имя прошивки в файле не совпало с блоком — предупреждение, не запрет. */
@Immutable
data class SystemNameMismatch(val fileSystemName: String, val deviceSystemName: String)

class FirmwareUpdateActions(
    val onBack: () -> Unit = {},
    val onModuleSelected: (Int) -> Unit = {},
    val onChannelSelected: (FirmwareChannel) -> Unit = {},
    val onDownloadClick: () -> Unit = {},
    val onArchiveClick: () -> Unit = {},
    val onFileClick: () -> Unit = {},
    val onConfirmUpdate: () -> Unit = {},
    val onCancelConfirm: () -> Unit = {},
    val onResultOk: () -> Unit = {},
    val onSearchClick: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onReconnect: () -> Unit = {},
    val onDisconnect: () -> Unit = {},
    val onExitBootClick: () -> Unit = {},
    val onExitDialogDismiss: () -> Unit = {},
    val onExitConfirm: () -> Unit = {},
)
