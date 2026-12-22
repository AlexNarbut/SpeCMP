package ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.system

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.peripherals_battery_format_voltage
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_a11y_firmware_retry
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_btn_blink
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_btn_blinking
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_btn_update
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_error_firmware_server
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_format_firmware_server
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_format_firmware_update
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_format_fuel
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_hint_blink
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_hint_unavailable
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_hint_update
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_address
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_battery
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_engine_temperature
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_event
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_firmware
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_fuel
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_model
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_number
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_pir
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_serial
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_signal
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_temperature
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_triggers
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_type
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_label_voltage
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_loading_firmware_check
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_msg_live
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_msg_offline_info
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_value_firmware_actual
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_value_firmware_not_found
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_value_firmware_offline
import ru.alarmtrade.specmp.core.localization.resources.peripherals_details_value_no_data
import ru.alarmtrade.specmp.core.localization.resources.peripherals_system_btn_retry
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpBorderWidth
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpRadius
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSize
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing
import ru.alarmtrade.specmp.core.ui.view.button.CmpButton
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonSize
import ru.alarmtrade.specmp.core.ui.view.button.CmpButtonType
import ru.alarmtrade.specmp.core.ui.view.divider.CmpDivider
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcon
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.layout.CmpBox
import ru.alarmtrade.specmp.core.ui.view.layout.CmpColumn
import ru.alarmtrade.specmp.core.ui.view.layout.CmpFlowRow
import ru.alarmtrade.specmp.core.ui.view.layout.CmpRow
import ru.alarmtrade.specmp.core.ui.view.progress.CmpCircularProgressIndicator
import ru.alarmtrade.specmp.core.ui.view.text.CmpText
import ru.alarmtrade.specmp.core.ui.view.text.CmpTextStyle
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralInfo
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralLink
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.PeripheralType
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.SystemPeripheral
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.canBlink
import ru.alarmtrade.specmp.feature.device.peripherals.domain.model.canEnterFirmwareMode
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.components.BatteryIndicator
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.components.DeviceIcon
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.components.IconState
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.components.SignalBars
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.components.StatusTag
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.components.formatDecimal
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.model.batteryLow
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.model.batteryPercent
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.model.macAddressText
import ru.alarmtrade.specmp.feature.device.peripherals.ui.presentation.model.ui

internal const val SYSTEM_BLINK_TAG = "peripherals_blink"
internal const val SYSTEM_UPDATE_TAG = "peripherals_update"

private val SpinnerStroke = 2.5.dp
private val ActionMinWidth = 160.dp

/**
 * Что показывает «Подробнее»: живое устройство из опроса, ответ «информация по адресу» ([info]; у датчиков шин —
 * `null`) и статус версии на сервере.
 */
@Immutable
internal class DetailsModel(val device: SystemPeripheral, val info: PeripheralInfo?, val status: FirmwareStatus?) {
    val offline: Boolean get() = device.link == PeripheralLink.OFFLINE || info?.online == false
}

internal fun SystemDevicesState.detailsModel(device: SystemPeripheral): DetailsModel {
    val info = loadedInfo(device.key)
    return DetailsModel(device, info, info?.let(::firmwareStatus))
}

/** Панель деталей широкого окна: шапка, карточка, действия — одной колонкой. */
@Composable
internal fun DeviceDetails(model: DetailsModel, blinking: Boolean, actions: DetailsActions) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
        DeviceDetailsHeader(model)
        DeviceDetailsFields(model, actions.onCatalogRetry)
        DeviceDetailsActions(model, blinking, actions)
    }
}

@Immutable
internal class DetailsActions(val onBlink: () -> Unit, val onUpdate: () -> Unit, val onCatalogRetry: () -> Unit)

@Composable
internal fun DeviceDetailsHeader(model: DetailsModel) {
    val link = model.device.link.ui
    CmpRow(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
    ) {
        DeviceIcon(
            type = model.device.type,
            state = if (model.offline) IconState.OFF else IconState.ON,
            size = CmpSize.iconXxl,
            blinking = model.device.blinkingTag(),
        )
        CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8)) {
            CmpText(text = deviceTitle(model.device.type, model.device.number), style = CmpTextStyle.Headline1)
            StatusTag(label = link.label, tone = link.tone, plain = true)
        }
    }
}

/** Плашка «нет связи», карточка (версия ПО + сетка полей), отметка «обновляется». */
@Composable
internal fun DeviceDetailsFields(model: DetailsModel, onCatalogRetry: () -> Unit, modifier: Modifier = Modifier) {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardSmall)
    CmpColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        if (model.offline) OfflineNotice()
        CmpColumn(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.backgroundSurfaceCard, shape)
                .border(CmpBorderWidth.listItem, colors.borderHighlight, shape)
                .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space12),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
        ) {
            val info = model.info
            if (info != null && model.status != null) {
                VersionBlock(info, model.status, onCatalogRetry)
                CmpDivider(color = colors.borderHighlight)
            }
            InfoGrid(detailCells(model))
        }
        if (!model.offline) LiveMark()
    }
}

@Composable
private fun LiveMark() {
    val colors = CmpTheme.colors
    CmpRow(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        CmpBox(modifier = Modifier.size(CmpSpacing.space8).background(colors.successDefault, CircleShape))
        CmpText(
            text = stringResource(Strings.string.peripherals_details_msg_live),
            color = colors.foregroundOnDarkSecondaryDefault,
            style = CmpTextStyle.Additional0,
        )
    }
}

@Composable
private fun OfflineNotice() {
    val colors = CmpTheme.colors
    val shape = RoundedCornerShape(CmpRadius.cardSmall)
    CmpRow(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.errorHighlight, shape)
            .border(CmpBorderWidth.listItem, colors.borderHighlight, shape)
            .padding(horizontal = CmpSpacing.space16, vertical = CmpSpacing.space12),
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space12),
    ) {
        CmpIcon(icon = CmpIcons.LinkOff, contentDescription = null, tint = colors.errorDefault)
        CmpText(
            text = stringResource(Strings.string.peripherals_details_msg_offline_info),
            style = CmpTextStyle.Paragraph2,
        )
    }
}

private class StatusUi(val icon: CmpIcons?, val tint: Color, val text: String, val ink: Boolean = false)

@Composable
private fun FirmwareStatus.ui(): StatusUi? {
    val colors = CmpTheme.colors
    val secondary = colors.foregroundOnDarkSecondaryDefault
    return when (this) {
        is FirmwareStatus.UpdateAvailable -> StatusUi(
            CmpIcons.ArrowCircleUp,
            colors.infoDefault,
            stringResource(Strings.string.peripherals_details_format_firmware_update, latest),
            ink = true,
        )

        FirmwareStatus.Actual -> StatusUi(
            CmpIcons.CheckCircle,
            colors.successDefault,
            stringResource(Strings.string.peripherals_details_value_firmware_actual),
        )

        is FirmwareStatus.ServerOnly -> StatusUi(
            CmpIcons.CloudDone,
            secondary,
            stringResource(Strings.string.peripherals_details_format_firmware_server, latest),
        )

        FirmwareStatus.Checking ->
            StatusUi(null, secondary, stringResource(Strings.string.peripherals_details_loading_firmware_check))

        FirmwareStatus.Failed ->
            StatusUi(
                CmpIcons.CloudOff,
                secondary,
                stringResource(Strings.string.peripherals_details_error_firmware_server),
            )

        FirmwareStatus.NotFound -> StatusUi(
            CmpIcons.CloudOff,
            secondary,
            stringResource(Strings.string.peripherals_details_value_firmware_not_found),
        )

        FirmwareStatus.Offline -> StatusUi(
            CmpIcons.LinkOff,
            secondary,
            stringResource(Strings.string.peripherals_details_value_firmware_offline),
        )

        FirmwareStatus.NoModel -> null
    }
}

/** «Версия ПО»: значение и статус сервера в одну строку с переносом; у ошибки сервера — «Повторить». */
@Composable
private fun VersionBlock(info: PeripheralInfo, status: FirmwareStatus, onRetry: () -> Unit) {
    val colors = CmpTheme.colors
    val secondary = colors.foregroundOnDarkSecondaryDefault
    val version = info.firmwareVersion
    val failed = status == FirmwareStatus.Failed
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4)) {
        CmpText(
            text = stringResource(Strings.string.peripherals_details_label_firmware),
            color = secondary,
            style = CmpTextStyle.Paragraph3,
        )
        CmpFlowRow(
            modifier = if (failed) Modifier.heightIn(min = CmpSize.touchMin) else Modifier,
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            CmpText(
                text = version ?: stringResource(Strings.string.peripherals_details_value_no_data),
                color = if (version != null) colors.foregroundOnDarkPrimaryDefault else secondary,
                style = if (version != null) CmpTextStyle.Headline1 else CmpTextStyle.Headline2,
            )
            status.ui()?.let { ui -> StatusLine(ui, failed, onRetry) }
        }
    }
}

@Composable
private fun StatusLine(ui: StatusUi, retry: Boolean, onRetry: () -> Unit) {
    val colors = CmpTheme.colors
    val retryLabel = stringResource(Strings.string.peripherals_details_a11y_firmware_retry)
    CmpRow(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        CmpBox(modifier = Modifier.size(CmpSize.iconM), contentAlignment = Alignment.Center) {
            if (ui.icon != null) {
                CmpIcon(
                    icon = ui.icon,
                    contentDescription = null,
                    tint = ui.tint,
                    modifier = Modifier.size(CmpSize.iconM),
                )
            } else {
                CmpCircularProgressIndicator(
                    modifier = Modifier.size(CmpSpacing.space20),
                    strokeWidth = SpinnerStroke,
                    color = ui.tint,
                )
            }
        }
        CmpText(
            text = ui.text,
            color = if (ui.ink) colors.foregroundOnDarkPrimaryDefault else colors.foregroundOnDarkSecondaryDefault,
            style = CmpTextStyle.Paragraph2,
            modifier = Modifier.weight(1f, fill = false).semantics { liveRegion = LiveRegionMode.Polite },
        )
        if (retry) {
            CmpButton(
                text = stringResource(Strings.string.peripherals_system_btn_retry),
                onClick = onRetry,
                type = CmpButtonType.Secondary,
                size = CmpButtonSize.S,
                icon = CmpIcons.Refresh,
                modifier = Modifier.semantics { contentDescription = retryLabel },
            )
        }
    }
}

/** Ячейка сетки «подпись над значением»: текстом ([value]) или своим содержимым ([content]). */
private class DetailCell(
    val label: String,
    val value: String? = null,
    val mono: Boolean = false,
    val content: (@Composable () -> Unit)? = null,
)

/** Сетка в 2 колонки поровну; длинное значение переносится в своей ячейке. Кандидат в кит (`CmpInfoGrid`). */
@Composable
private fun InfoGrid(cells: List<DetailCell>) {
    CmpColumn(verticalArrangement = Arrangement.spacedBy(CmpSpacing.space12)) {
        cells.chunked(2).forEach { pair ->
            CmpRow(horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space16)) {
                pair.forEach { cell -> GridCell(cell, Modifier.weight(1f)) }
                if (pair.size == 1) CmpBox(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun GridCell(cell: DetailCell, modifier: Modifier) {
    val phrase = cell.value?.let { "${cell.label}: $it" }
    CmpColumn(
        modifier = modifier.semantics(mergeDescendants = true) { if (phrase != null) contentDescription = phrase },
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space4),
    ) {
        CmpText(
            text = cell.label,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            style = CmpTextStyle.Paragraph3,
        )
        cell.content?.invoke() ?: CmpText(
            text = cell.value.orEmpty(),
            style = if (cell.mono) CmpTextStyle.Mono2 else CmpTextStyle.Headline3,
        )
    }
}

/**
 * Модель, серийный, тип, номер, адрес, сигнал, питание, показатели типа. Живое — из опроса; из ответа по адресу —
 * только то, чего в опросе нет (решение владельца). Без связи — только тип, номер и адрес.
 */
@Composable
private fun detailCells(model: DetailsModel): List<DetailCell> {
    val device = model.device
    val info = model.info?.takeIf { it.online }
    val cells = mutableListOf<DetailCell>()
    info?.model?.let { cells += DetailCell(stringResource(Strings.string.peripherals_details_label_model), it) }
    info?.serial?.let { cells += DetailCell(stringResource(Strings.string.peripherals_details_label_serial), it) }
    cells +=
        DetailCell(stringResource(Strings.string.peripherals_details_label_type), stringResource(device.type.ui.name))
    cells += DetailCell(stringResource(Strings.string.peripherals_details_label_number), device.number.toString())
    cells += DetailCell(
        stringResource(Strings.string.peripherals_details_label_address),
        macAddressText(device.address),
        mono = true,
    )
    if (model.offline) return cells
    device.signalDbm?.let { dbm ->
        cells += DetailCell(stringResource(Strings.string.peripherals_details_label_signal)) { SignalBars(dbm = dbm) }
    }
    powerCell(device, device.voltage ?: info?.voltage)?.let { cells += it }
    val metrics = device.metrics()
    metrics.forEach { cells += DetailCell(it.label?.let { label -> stringResource(label) }.orEmpty(), it.value) }
    device.flags().forEach { cells += DetailCell(stringResource(Strings.string.peripherals_details_label_event), it) }
    if (info != null) cells += snapshotCells(info, metrics.mapNotNull { it.label }.toSet())
    return cells
}

@Composable
private fun powerCell(device: SystemPeripheral, voltage: Float?): DetailCell? {
    voltage ?: return null
    val percent = batteryPercent(device.type, voltage)?.takeIf { device.type in BatteryTypes }
    return if (percent != null) {
        DetailCell(stringResource(Strings.string.peripherals_details_label_battery)) {
            BatteryIndicator(voltage = voltage, percent = percent, low = device.batteryLow(), showPercent = true)
        }
    } else {
        DetailCell(
            stringResource(Strings.string.peripherals_details_label_voltage),
            stringResource(Strings.string.peripherals_battery_format_voltage, voltage.formatDecimal(1)),
        )
    }
}

// Батарейка — у носимых; у остальных (реле, датчики) в макете — «Напряжение».
private val BatteryTypes =
    setOf(PeripheralType.TAG, PeripheralType.KEYFOB, PeripheralType.WATCH, PeripheralType.BRACELET)

private val TemperatureLabels = setOf(
    Strings.string.peripherals_details_label_temperature,
    Strings.string.peripherals_details_label_engine_temperature,
)

@Composable
private fun snapshotCells(info: PeripheralInfo, live: Set<StringResource>): List<DetailCell> = buildList {
    if (live.none { it in TemperatureLabels }) {
        info.temperature?.let {
            add(DetailCell(stringResource(Strings.string.peripherals_details_label_temperature), celsius(it)))
        }
    }
    if (Strings.string.peripherals_details_label_triggers !in live) {
        info.triggerCount?.let {
            add(DetailCell(stringResource(Strings.string.peripherals_details_label_triggers), it.toString()))
        }
    }
    if (Strings.string.peripherals_details_label_fuel !in live) {
        val liters = info.fuelLiters
        val percent = info.fuelPercent
        if (liters != null && percent != null) {
            add(
                DetailCell(
                    stringResource(Strings.string.peripherals_details_label_fuel),
                    stringResource(Strings.string.peripherals_details_format_fuel, liters, percent),
                ),
            )
        }
    }
    if (Strings.string.peripherals_details_label_pir !in live) {
        info.pirIndex?.let {
            add(DetailCell(stringResource(Strings.string.peripherals_details_label_pir), it.toString()))
        }
    }
}

/** «Поморгать» (метки, датчики двери) и «Обновить» в ряд с переносом; датчики шин — без действий. */
@Composable
internal fun DeviceDetailsActions(model: DetailsModel, blinking: Boolean, actions: DetailsActions) {
    val device = model.device
    if (!device.type.canEnterFirmwareMode) return
    val offline = model.offline
    val canBlink = device.type.canBlink
    CmpColumn(
        modifier = Modifier.padding(top = CmpSpacing.space4),
        verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
    ) {
        CmpFlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
            verticalArrangement = Arrangement.spacedBy(CmpSpacing.space8),
        ) {
            if (canBlink) {
                CmpButton(
                    text = stringResource(
                        if (blinking) {
                            Strings.string.peripherals_details_btn_blinking
                        } else {
                            Strings.string.peripherals_details_btn_blink
                        },
                    ),
                    onClick = actions.onBlink,
                    enabled = !offline && !blinking,
                    type = CmpButtonType.Secondary,
                    icon = CmpIcons.Flare,
                    fullWidth = true,
                    modifier = Modifier.weight(1f).widthIn(min = ActionMinWidth).testTag(SYSTEM_BLINK_TAG),
                )
            }
            CmpButton(
                text = stringResource(Strings.string.peripherals_details_btn_update),
                onClick = actions.onUpdate,
                enabled = !offline,
                icon = CmpIcons.SystemUpdate,
                fullWidth = true,
                modifier = Modifier.weight(1f).widthIn(min = ActionMinWidth).testTag(SYSTEM_UPDATE_TAG),
                type = if (model.status?.suggestsUpdate == true) CmpButtonType.Accent else CmpButtonType.Secondary,
            )
        }
        val hint = if (offline) {
            stringResource(Strings.string.peripherals_details_hint_unavailable)
        } else {
            listOfNotNull(
                stringResource(Strings.string.peripherals_details_hint_blink).takeIf { canBlink },
                stringResource(Strings.string.peripherals_details_hint_update),
            ).joinToString(" ")
        }
        CmpText(
            text = hint,
            color = CmpTheme.colors.foregroundOnDarkSecondaryDefault,
            style = CmpTextStyle.Paragraph3,
        )
    }
}
