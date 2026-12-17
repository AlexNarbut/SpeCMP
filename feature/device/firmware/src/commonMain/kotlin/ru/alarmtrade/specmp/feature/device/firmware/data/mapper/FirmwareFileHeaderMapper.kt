package ru.alarmtrade.specmp.feature.device.firmware.data.mapper

import ru.alarmtrade.devices.domain.alarmDevice.firmware.BleFirmwareFile
import ru.alarmtrade.devices.domain.alarmDevice.firmware.FirmwareFileInfo
import ru.alarmtrade.devices.domain.alarmDevice.firmware.FirmwareFileType
import ru.alarmtrade.specmp.feature.device.firmware.domain.model.FirmwareFileHeader

// SDK отдаёт поля заголовка как есть: с пробелами-заполнителями, нулями и `VER` перед версией. В PLD имя — 12 байт,
// за ними байты CAN, которые SDK включает в 16-байтное имя.
private const val PLD_NAME_SIZE = 12
private const val VERSION_PREFIX = "VER"

internal fun FirmwareFileInfo.toHeader(): FirmwareFileHeader = FirmwareFileHeader(
    firmwareName = headerText(if (type == FirmwareFileType.PLD) firmwareName.take(PLD_NAME_SIZE) else firmwareName),
    version = headerVersion(version),
)

internal fun BleFirmwareFile.toHeader(): FirmwareFileHeader =
    FirmwareFileHeader(firmwareName = headerText(firmwareName), version = headerVersion(version))

private fun headerVersion(raw: String): String? =
    headerText(raw)?.removePrefix(VERSION_PREFIX)?.trim()?.takeIf { it.isNotEmpty() }

private fun headerText(raw: String): String? = raw.takeWhile { it in ' '..'~' }.trim().ifEmpty { null }
