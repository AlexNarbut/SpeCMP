package ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralFirmwareRelease
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralInfo
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralType
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.SystemPeripheral
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.SystemPeripheralTypes
import ru.alarmtrade.specmp.feature.device.presentation.core.pin.ServicePinDialogState
import ru.alarmtrade.specmp.feature.device.presentation.core.programmode.ProgramModeBlockState

/** Устройство на экране: тип + адрес (номер внутри типа может смениться между опросами). */
@Immutable
data class DeviceKey(val type: PeripheralType, val address: String)

val SystemPeripheral.key: DeviceKey get() = DeviceKey(type, address)

@Immutable
data class DeviceGroup(val type: PeripheralType, val devices: List<SystemPeripheral>)

/**
 * @property polled сколько типов опрошено в первом проходе (прогресс «N из M»); после прохода — не меняется.
 * @property pollingType тип, который опрашивается сейчас (только в первом проходе).
 * @property highlight подсветка строки по «Показать»: [Highlight.seq] перезапускает вспышку.
 * @property info запрос «информация по адресу» по тапу и его ответ: «Подробнее» открывается только после ответа.
 * @property catalog свежие прошивки по модели — на время экрана, один запрос на модель.
 */
@Immutable
data class SystemDevicesState(
    val deviceName: String? = null,
    val systemId: Long? = null,
    val firmwareVersion: String? = null,
    val bluetoothVersion: String? = null,
    val types: List<PeripheralType> = SystemPeripheralTypes,
    val groups: List<DeviceGroup> = emptyList(),
    val devices: List<SystemPeripheral> = emptyList(),
    val summary: DevicesSummary = DevicesSummary(),
    val polled: Int = 0,
    val pollingType: PeripheralType? = null,
    val firstPassDone: Boolean = false,
    val pollFailed: Boolean = false,
    val pollGeneration: Int = 0,
    val canOpenPairing: Boolean = false,
    val selected: DeviceKey? = null,
    val detailsOpen: Boolean = false,
    val highlight: Highlight? = null,
    val blinking: DeviceKey? = null,
    val firmware: FirmwareStep? = null,
    val pin: ServicePinDialogState? = null,
    val info: DeviceInfoState? = null,
    val catalog: Map<String, CatalogCheck> = emptyMap(),
) {
    fun device(key: DeviceKey?): SystemPeripheral? = key?.let { wanted -> devices.firstOrNull { it.key == wanted } }

    fun loadingInfo(key: DeviceKey): Boolean = (info as? DeviceInfoState.Loading)?.device == key

    fun loadedInfo(key: DeviceKey?): PeripheralInfo? =
        (info as? DeviceInfoState.Loaded)?.takeIf { it.device == key }?.info

    fun firmwareStatus(info: PeripheralInfo): FirmwareStatus = firmwareStatusOf(info, info.model?.let(catalog::get))
}

@Immutable
sealed interface DeviceInfoState {
    val device: DeviceKey

    data class Loading(override val device: DeviceKey) : DeviceInfoState

    data class Loaded(override val device: DeviceKey, val info: PeripheralInfo) : DeviceInfoState
}

@Immutable
sealed interface CatalogCheck {
    data object Loading : CatalogCheck

    data class Found(val release: PeripheralFirmwareRelease) : CatalogCheck

    /** Модели нет в каталоге или у неё нет прошивок. */
    data object NotFound : CatalogCheck

    data object Failed : CatalogCheck
}

/** Строка статуса в блоке «Версия ПО». */
@Immutable
sealed interface FirmwareStatus {
    data object Offline : FirmwareStatus

    /** Модель устройство не сообщило — каталог не спрашиваем. */
    data object NoModel : FirmwareStatus

    data object Checking : FirmwareStatus

    data object Failed : FirmwareStatus

    data object NotFound : FirmwareStatus

    data object Actual : FirmwareStatus

    data class UpdateAvailable(val latest: String) : FirmwareStatus

    /** Установленная версия неизвестна, на сервере есть [latest]. */
    data class ServerOnly(val latest: String) : FirmwareStatus
}

internal fun firmwareStatusOf(info: PeripheralInfo, check: CatalogCheck?): FirmwareStatus {
    if (!info.online) return FirmwareStatus.Offline
    return when (check) {
        null -> if (info.model == null) FirmwareStatus.NoModel else FirmwareStatus.Checking

        CatalogCheck.Loading -> FirmwareStatus.Checking

        CatalogCheck.Failed -> FirmwareStatus.Failed

        CatalogCheck.NotFound -> FirmwareStatus.NotFound

        is CatalogCheck.Found -> {
            val installed = info.firmwareVersion
            val latest = check.release.version
            when {
                installed == null -> FirmwareStatus.ServerOnly(latest)
                check.release.isNewerThan(installed) -> FirmwareStatus.UpdateAvailable(latest)
                else -> FirmwareStatus.Actual
            }
        }
    }
}

/** «Обновить» акцентом — есть новее или установленная неизвестна. */
val FirmwareStatus.suggestsUpdate: Boolean
    get() = this is FirmwareStatus.UpdateAvailable || this is FirmwareStatus.ServerOnly

/** Сводка после прохода; [focus] — куда ведёт «Показать»: сначала без связи, затем остальные проблемные. */
@Immutable
data class DevicesSummary(
    val total: Int = 0,
    val online: Int = 0,
    val attention: Int = 0,
    val anyOffline: Boolean = false,
    val focus: DeviceKey? = null,
)

@Immutable
data class Highlight(val key: DeviceKey, val seq: Int)

/** «Обновить» (режим прошивки устройства): подтверждение → ожидание → закрытие сессии; или неудача. */
@Immutable
sealed interface FirmwareStep {
    val device: DeviceKey

    data class Confirm(override val device: DeviceKey) : FirmwareStep

    data class Waiting(override val device: DeviceKey) : FirmwareStep

    data class Closing(override val device: DeviceKey) : FirmwareStep

    data class Failed(override val device: DeviceKey, val reason: FirmwareFailure) : FirmwareStep

    /** Блок не готов к режиму программирования: общий диалог причин, после снятия с охраны — снова [Waiting]. */
    data class Blocked(override val device: DeviceKey, val block: ProgramModeBlockState) : FirmwareStep
}

enum class FirmwareFailure { NO_ANSWER, REFUSED }
